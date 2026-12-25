package com.ximilib.application.service.impl;

import com.ximilib.application.dto.BorrowTicketDto;
import com.ximilib.application.dto.CompensationResultDto;
import com.ximilib.application.dto.ReturnResultDto;
import com.ximilib.application.service.CirculationService;
import com.ximilib.domain.event.BookStockChangedEvent;
import com.ximilib.domain.event.DomainEventPublisher;
import com.ximilib.domain.model.LibraryPolicy;
import com.ximilib.domain.model.LoanTicketStatus;
import com.ximilib.domain.model.LoanType;
import com.ximilib.domain.repository.CirculationRepository;
import com.ximilib.domain.repository.CirculationRepository.*;
import com.ximilib.domain.service.FineCalculationService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class CirculationServiceImpl implements CirculationService {

    private final CirculationRepository circulationRepository;
    private final FineCalculationService fineCalculationService;
    private final com.ximilib.application.port.TransactionCoordinator transactionCoordinator;

    public CirculationServiceImpl(CirculationRepository repository) {
        this(repository, new FineCalculationService(), null);
    }

    public CirculationServiceImpl(CirculationRepository repository, FineCalculationService fineCalculationService) {
        this(repository, fineCalculationService, null);
    }

    public CirculationServiceImpl(CirculationRepository repository, FineCalculationService fineCalculationService,
                                  com.ximilib.application.port.TransactionCoordinator transactionCoordinator) {
        this.circulationRepository = Objects.requireNonNull(repository, "circulationRepository không được null");
        this.fineCalculationService = (fineCalculationService != null) ? fineCalculationService : new FineCalculationService();
        this.transactionCoordinator = transactionCoordinator;
    }


    private CirculationRepository getRepo() {
        return circulationRepository;
    }

    @Override
    public BorrowTicketDto createLoan(String readerIdentifier, List<String> copyBarcodes, LoanType loanType, String notes) {
        if (readerIdentifier == null || readerIdentifier.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập, email hoặc quẹt thẻ bạn đọc.");
        }
        if (copyBarcodes == null || copyBarcodes.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn hoặc quét mã vạch ít nhất một cuốn sách để mượn.");
        }

        CirculationRepository repo = getRepo();

        UserCardInfo card = repo.findCardByIdentifier(readerIdentifier)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin bạn đọc hoặc thẻ thư viện tương ứng."));

        if (!card.cardActive()) {
            throw new IllegalStateException("Thẻ thư viện của bạn đọc đang bị khóa. Vui lòng liên hệ thủ thư.");
        }
        if (card.cardExpired()) {
            throw new IllegalStateException("Thẻ thư viện của bạn đã hết hạn sử dụng. Vui lòng liên hệ thủ thư để gia hạn");
        }

        if (repo.hasOverdueLoans(card.userId())) {
            throw new IllegalStateException("Bạn có sách quá hạn chưa hoàn trả. Vui lòng trả sách trước khi mượn tiếp");
        }

        if (repo.hasUnpaidFines(card.userId())) {
            throw new IllegalStateException("Bạn đọc đang có khoản phạt chưa thanh toán. Vui lòng thanh toán trước khi mượn sách (Quy tắc BR-07).");
        }

        if (loanType == LoanType.VE_NHA) {
            int activeHomeLoans = repo.countActiveHomeLoans(card.userId());
            if (activeHomeLoans + copyBarcodes.size() > LibraryPolicy.getMaxBooksBorrow()) {
                throw new IllegalStateException("Bạn đã đạt giới hạn mượn tối đa " + LibraryPolicy.getMaxBooksBorrow() + " cuốn sách mang về");
            }
        }

        LocalDateTime borrowDate = LocalDateTime.now();
        LocalDateTime dueDate;
        if (loanType == LoanType.VE_NHA) {
            dueDate = borrowDate.plusDays(LibraryPolicy.getLoanDaysHome()).with(LocalTime.of(23, 59, 59));
        } else {
            dueDate = borrowDate.with(LocalTime.of(17, 0, 0));
        }

        String ticketId = repo.generateNextTicketId();
        if (transactionCoordinator != null) {
            transactionCoordinator.executeVoid(tx -> {
                repo.createBorrowTicket(tx, ticketId, card.userId(), card.cardNumber(), loanType, borrowDate, dueDate, copyBarcodes, notes);
            });
        } else {
            repo.createBorrowTicket(ticketId, card.userId(), card.cardNumber(), loanType, borrowDate, dueDate, copyBarcodes, notes);
        }

        DomainEventPublisher.publish(new BookStockChangedEvent("LOAN", "LOAN_CREATED"));

        boolean isOnlineOrder = (notes != null && (notes.toLowerCase().contains("online") || notes.toLowerCase().contains("app") || notes.toLowerCase().contains("đặt mượn")));
        int initialStatus = isOnlineOrder ? 0 : 1;

        return new BorrowTicketDto(
            ticketId, card.userId(), card.fullName(), card.cardNumber(), loanType,
            borrowDate, dueDate, null, initialStatus, "Mượn " + copyBarcodes.size() + " cuốn",
            String.join("; ", copyBarcodes), notes
        );
    }

    @Override
    public ReturnResultDto returnBook(String copyBarcode, String returnCondition) {
        if (copyBarcode == null || copyBarcode.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng quét hoặc nhập mã vạch cuốn sách cần trả.");
        }

        CirculationRepository repo = getRepo();
        BorrowDetailInfo detail = repo.findActiveLoanByCopy(copyBarcode.trim())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn đang hoạt động cho cuốn sách: " + copyBarcode));

        LocalDateTime now = LocalDateTime.now();
        boolean isDamaged = returnCondition != null && (returnCondition.toLowerCase().contains("hỏng") || returnCondition.toLowerCase().contains("rách"));

        FineCalculationService.CompensationBreakdown breakdown = fineCalculationService.calculateCompensation(
            detail.coverPrice(), detail.dueDate(), now, false, isDamaged
        );

        int overdueDays = breakdown.getOverdueDays();
        BigDecimal overdueFine = breakdown.getOverdueFine();
        BigDecimal damageFine = breakdown.getTechFee();
        BigDecimal totalFine = breakdown.getTotalAmount();

        final String[] createdFineId = { null };
        if (transactionCoordinator != null) {
            transactionCoordinator.executeVoid(tx -> {
                if (totalFine.compareTo(BigDecimal.ZERO) > 0) {
                    String fineId = repo.generateNextFineId();
                    createdFineId[0] = fineId;
                    String reason = overdueDays > 0 ? ("Trễ hạn " + overdueDays + " ngày") : "";
                    if (damageFine.compareTo(BigDecimal.ZERO) > 0) {
                        reason += (reason.isEmpty() ? "" : ", ") + "Hư hại nhẹ (" + returnCondition + ")";
                    }
                    repo.createFine(tx, fineId, detail.userId(), detail.detailId(), reason, totalFine, "Phạt tại quầy khi trả sách");
                }
                repo.returnCopy(tx, detail.detailId(), detail.ticketId(), detail.copyId(), now, returnCondition, totalFine);
                repo.closeTicketIfAllReturned(tx, detail.ticketId());
            });
        } else {
            if (totalFine.compareTo(BigDecimal.ZERO) > 0) {
                String fineId = repo.generateNextFineId();
                createdFineId[0] = fineId;
                String reason = overdueDays > 0 ? ("Trễ hạn " + overdueDays + " ngày") : "";
                if (damageFine.compareTo(BigDecimal.ZERO) > 0) {
                    reason += (reason.isEmpty() ? "" : ", ") + "Hư hại nhẹ (" + returnCondition + ")";
                }
                repo.createFine(fineId, detail.userId(), detail.detailId(), reason, totalFine, "Phạt tại quầy khi trả sách");
            }
            repo.returnCopy(detail.detailId(), detail.ticketId(), detail.copyId(), now, returnCondition, totalFine);
            repo.closeTicketIfAllReturned(detail.ticketId());
        }

        DomainEventPublisher.publish(new BookStockChangedEvent("RETURN", "BOOK_RETURNED"));

        return new ReturnResultDto(detail.ticketId(), copyBarcode, overdueDays, overdueFine, damageFine, totalFine, true, createdFineId[0]);
    }

    @Override
    public CompensationResultDto reportLoss(String copyBarcode) {
        if (copyBarcode == null || copyBarcode.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng quét mã cuốn sách bị báo mất.");
        }

        CirculationRepository repo = getRepo();
        BorrowDetailInfo detail = repo.findActiveLoanByCopy(copyBarcode.trim())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin mượn của cuốn sách: " + copyBarcode));

        LocalDateTime now = LocalDateTime.now();
        FineCalculationService.CompensationBreakdown breakdown = fineCalculationService.calculateCompensation(
            detail.coverPrice(), detail.dueDate(), now, true, false
        );

        String existingFineId = repo.findUnpaidFineByDetailId(detail.detailId()).orElse(null);
        String fineId = (existingFineId != null) ? existingFineId : repo.generateNextFineId();
        if (existingFineId == null) {
            if (transactionCoordinator != null) {
                transactionCoordinator.executeVoid(tx -> {
                    repo.updateTicketStatus(tx, detail.ticketId(), LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode());
                    repo.markCopyLost(tx, detail.copyId());
                    repo.createFine(tx, fineId, detail.userId(), detail.detailId(), "Bồi thường mất sách: " + detail.bookTitle(),
                        breakdown.getTotalAmount(), "200% giá bìa + 20.000đ phí + phạt quá hạn");
                });
            } else {
                repo.updateTicketStatus(detail.ticketId(), LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode());
                repo.markCopyLost(detail.copyId());
                repo.createFine(fineId, detail.userId(), detail.detailId(), "Bồi thường mất sách: " + detail.bookTitle(),
                    breakdown.getTotalAmount(), "200% giá bìa + 20.000đ phí + phạt quá hạn");
            }
        } else {
            String lossReason = "Bồi thường mất sách: " + detail.bookTitle();
            String lossNotes = "200% giá bìa + 20.000đ phí + phạt quá hạn";
            if (transactionCoordinator != null) {
                transactionCoordinator.executeVoid(tx -> {
                    repo.updateTicketStatus(tx, detail.ticketId(), LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode());
                    repo.markCopyLost(tx, detail.copyId());
                    repo.updateFine(tx, existingFineId, lossReason, breakdown.getTotalAmount(), lossNotes);
                });
            } else {
                repo.updateTicketStatus(detail.ticketId(), LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode());
                repo.markCopyLost(detail.copyId());
                repo.updateFine(existingFineId, lossReason, breakdown.getTotalAmount(), lossNotes);
            }
        }

        DomainEventPublisher.publish(new BookStockChangedEvent("LOSS", "BOOK_LOST"));

        return new CompensationResultDto(
            fineId, detail.ticketId(), detail.bookTitle(), breakdown.getCoverPrice(),
            breakdown.getBookLossAmount(), breakdown.getTechFee(), breakdown.getOverdueDays(),
            breakdown.getOverdueFine(), breakdown.getTotalAmount()
        );
    }

    @Override
    public CompensationResultDto calculateCompensation(String copyBarcode, boolean isLost, boolean isDamaged) {
        if (copyBarcode == null || copyBarcode.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng quét hoặc nhập mã vạch cuốn sách.");
        }

        CirculationRepository repo = getRepo();
        BorrowDetailInfo detail = repo.findActiveLoanByCopy(copyBarcode.trim())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn đang hoạt động cho cuốn sách: " + copyBarcode));

        FineCalculationService.CompensationBreakdown breakdown = fineCalculationService.calculateCompensation(
            detail.coverPrice(), detail.dueDate(), LocalDateTime.now(), isLost, isDamaged
        );

        String fineTicketId = repo.findUnpaidFineByDetailId(detail.detailId()).orElse(null);

        return new CompensationResultDto(
            fineTicketId,
            detail.ticketId(),
            detail.bookTitle(),
            breakdown.getCoverPrice(),
            breakdown.getBookLossAmount(),
            breakdown.getTechFee(),
            breakdown.getOverdueDays(),
            breakdown.getOverdueFine(),
            breakdown.getTotalAmount()
        );
    }

    @Override
    public String findUnpaidFineByTicketId(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) return null;
        return getRepo().findUnpaidFineByTicketId(ticketId.trim()).orElse(null);
    }

    @Override
    public BigDecimal getUnpaidFineAmount(String fineTicketId) {
        if (fineTicketId == null || fineTicketId.isBlank()) return null;
        return getRepo().findUnpaidFineAmount(fineTicketId.trim()).orElse(null);
    }

    @Override
    public void payFine(String fineTicketId, String paymentMethod) {
        if (fineTicketId == null || fineTicketId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã phiếu phạt không hợp lệ.");
        }

        if (transactionCoordinator != null) {
            transactionCoordinator.executeVoid(tx -> {
                getRepo().payFineAndCloseLoss(tx, fineTicketId.trim(), paymentMethod);
            });
        } else {
            getRepo().payFineAndCloseLoss(fineTicketId.trim(), paymentMethod);
        }
        DomainEventPublisher.publish(new BookStockChangedEvent("FINE", "FINE_PAID"));
    }

    @Override
    public void renewLoan(String borrowTicketId, String reason) {
        if (borrowTicketId == null || borrowTicketId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã phiếu mượn không hợp lệ.");
        }

        CirculationRepository repo = getRepo();

        if (repo.isTicketRenewed(borrowTicketId.trim())) {
            throw new IllegalStateException("Mỗi phiếu mượn chỉ được gia hạn tối đa 1 lần (Quy tắc BR-03).");
        }

        List<BorrowTicketDto> tickets = getRepo().findTickets(borrowTicketId.trim(), null);
        if (tickets.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy phiếu mượn: " + borrowTicketId);
        }

        BorrowTicketDto ticket = tickets.get(0);
        if (ticket.getStatus() != LoanTicketStatus.DANG_MUON.getCode()) {
            throw new IllegalStateException("Phiếu mượn không ở trạng thái đang mượn hợp lệ để gia hạn.");
        }

        if (ticket.getLoanType() == LoanType.TAI_CHO) {
            throw new IllegalStateException("Phiếu mượn đọc tại chỗ không được phép gia hạn.");
        }

        if (ticket.getDueDate() == null) {
            throw new IllegalStateException("Phiếu mượn chưa có hạn trả hợp lệ, không thể gia hạn.");
        }

        if (LocalDateTime.now().isAfter(ticket.getDueDate())) {
            throw new IllegalStateException("Phiếu mượn đã quá hạn, không thể gia hạn trực tuyến. Vui lòng mang sách đến quầy thủ thư.");
        }

        if (repo.hasUnpaidFines(ticket.getUserId())) {
            throw new IllegalStateException("Bạn đọc đang có khoản phạt chưa thanh toán, không thể gia hạn (Quy tắc BR-07).");
        }

        if (repo.hasActiveReservationForTicket(ticket.getTicketId())) {
            throw new IllegalStateException("Đầu sách này hiện đang có bạn đọc khác đặt trước, không thể gia hạn (Quy tắc BR-03).");
        }

        LocalDateTime newDueDate = ticket.getDueDate().plusDays(LibraryPolicy.getRenewDays());
        if (transactionCoordinator != null) {
            transactionCoordinator.executeVoid(tx -> {
                repo.extendDueDate(tx, borrowTicketId.trim(), newDueDate, reason);
            });
        } else {
            repo.extendDueDate(borrowTicketId.trim(), newDueDate, reason);
        }
    }

    @Override
    public void reserveBook(String userId, String bookId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã bạn đọc không hợp lệ.");
        }
        if (bookId == null || bookId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã đầu sách không hợp lệ.");
        }
        String uid = userId.trim();
        String bid = bookId.trim();
        CirculationRepository repo = getRepo();
        if (repo.hasOverdueLoans(uid)) {
            throw new IllegalStateException("Bạn có sách quá hạn chưa hoàn trả. Vui lòng trả sách trước khi đặt trước.");
        }
        if (repo.hasUnpaidFines(uid)) {
            throw new IllegalStateException("Bạn đọc đang có khoản phạt chưa thanh toán. Vui lòng thanh toán trước khi đặt trước (Quy tắc BR-07).");
        }
        if (repo.hasActiveReservation(uid, bid)) {
            throw new IllegalStateException("Bạn đã đặt trước đầu sách này và đang trong hàng chờ.");
        }
        String resId = "DC-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        repo.createReservation(resId, uid, bid);
    }

    @Override
    public BorrowTicketDto deliverPendingLoan(String ticketId) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã phiếu mượn không hợp lệ.");
        }
        CirculationRepository repo = getRepo();
        List<BorrowTicketDto> tickets = getRepo().findTickets(ticketId.trim(), null);
        if (tickets == null || tickets.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy phiếu mượn có mã: " + ticketId);
        }
        BorrowTicketDto ticket = tickets.get(0);
        if (ticket.getStatus() != 0) {
            throw new IllegalStateException("Phiếu mượn không ở trạng thái Chờ nhận sách (24h)!");
        }

        LocalDateTime borrowDate = LocalDateTime.now();
        LocalDateTime dueDate;
        if (ticket.getLoanType() == LoanType.VE_NHA) {
            dueDate = borrowDate.plusDays(LibraryPolicy.getLoanDaysHome()).with(LocalTime.of(23, 59, 59));
        } else {
            dueDate = borrowDate.with(LocalTime.of(17, 0, 0));
        }

        repo.activatePendingLoan(ticketId, borrowDate, dueDate);
        DomainEventPublisher.publish(new BookStockChangedEvent("LOAN", "LOAN_DELIVERED"));

        ticket.setStatus(1);
        ticket.setBorrowDate(borrowDate);
        ticket.setDueDate(dueDate);
        return ticket;
    }

    @Override
    public List<BorrowTicketDto> getReaderLoans(String userId) {
        return getRepo().findTicketsByReader(userId);
    }

    @Override
    public List<BorrowTicketDto> getAllLoans(String keyword, Integer status) {
        return getRepo().findTickets(keyword, status);
    }

    @Override
    public UserCardInfo getCardInfo(String identifier) {
        return getRepo().findCardByIdentifier(identifier).orElse(null);
    }

    @Override
    public BookCopyInfo getCopyInfo(String barcode) {
        return getRepo().findCopyByBarcode(barcode).orElse(null);
    }

    @Override
    public List<BookCopyInfo> getAvailableCopies(String bookId) {
        return getRepo().findAvailableCopies(bookId);
    }

    @Override
    public CirculationRepository.BorrowDetailInfo findActiveLoanByCopy(String copyBarcode) {
        return getRepo().findActiveLoanByCopy(copyBarcode).orElse(null);
    }
}
