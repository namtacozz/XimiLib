package com.ximilib.presentation.view.home;

import com.ximilib.application.dto.BookSearchCriteria;
import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.application.dto.ReaderDashboardDto;
import com.ximilib.application.dto.StaffDashboardDto;
import com.ximilib.application.service.BookCatalogService;
import com.ximilib.application.service.CirculationService;
import com.ximilib.application.service.DashboardService;
import com.ximilib.domain.model.LoanDueClassification;
import com.ximilib.presentation.util.LoanDueBadgeHelper;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UserSession;
import com.ximilib.domain.model.User;
import com.ximilib.presentation.component.BookCoverTile;
import com.ximilib.presentation.component.BookDetailModalPanel;
import com.ximilib.presentation.component.SectionHeader;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UiModalHelper;
import com.ximilib.domain.event.BookStockChangedEvent;
import com.ximilib.domain.event.DomainEventListener;
import com.ximilib.domain.event.DomainEventPublisher;
import com.ximilib.presentation.component.VietQrModalPanel;
import raven.modal.component.SimpleModalBorder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

public class ReaderHomePanel extends JPanel {

    private final DashboardService dashboardService;
    private final CirculationService circulationService;
    private final BookCatalogService bookCatalogService;
    private final Consumer<String> navigationCallback;

    private final JLabel lblGreeting = new JLabel();
    private final JLabel lblCardTag = new JLabel();
    private final JLabel lblOpeningStatus = new JLabel();

    private final JPanel alertBanner = new JPanel(new BorderLayout(12, 0));
    private final JLabel lblAlertMessage = new JLabel();
    private final JButton btnAlertAction = new JButton("Chi tiết nợ phạt");

    private final JPanel loansContentPanel = new JPanel();
    private final JPanel newBooksGrid = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
    private JScrollPane newBooksScroll;
    private SectionHeader loanHeader;
    private javax.swing.Timer autoSlideTimer;
    private javax.swing.Timer carouselScrollTimer;

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));
    private DomainEventListener<BookStockChangedEvent> stockListener;

    public ReaderHomePanel(DashboardService dashboardService,
                           CirculationService circulationService,
                           BookCatalogService bookCatalogService,
                           Consumer<String> navigationCallback) {
        this.dashboardService = dashboardService;
        this.circulationService = circulationService;
        this.bookCatalogService = bookCatalogService;
        this.navigationCallback = navigationCallback;

        setBackground(UITheme.PAGE_BG);
        setLayout(new BorderLayout());

        initUI();
        registerEventObserver();
        loadDashboardDataAsync();
    }

    private void registerEventObserver() {
        stockListener = event -> SwingUtilities.invokeLater(this::loadDashboardDataAsync);
        DomainEventPublisher.subscribe(BookStockChangedEvent.class, stockListener);
    }

    private void initUI() {
        setBorder(new EmptyBorder(14, 24, 14, 24));
        setLayout(new BorderLayout(0, 12));

        JPanel topPanel = new JPanel();
        topPanel.setOpaque(false);
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        JPanel headerBar = createHeaderBar();
        headerBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        topPanel.add(headerBar);

        setupAlertBanner();
        alertBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        topPanel.add(Box.createVerticalStrut(10));
        topPanel.add(alertBanner);
        add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);

        loanHeader = new SectionHeader(
            "Sách bạn đang mượn",
            "Xem tất cả phiếu mượn",
            () -> navigationCallback.accept("MY_LOANS")
        );
        centerPanel.add(loanHeader, BorderLayout.NORTH);

        loansContentPanel.setOpaque(false);
        loansContentPanel.setLayout(new BoxLayout(loansContentPanel, BoxLayout.Y_AXIS));
        JScrollPane loansScroll = new JScrollPane(loansContentPanel);
        loansScroll.setBorder(BorderFactory.createEmptyBorder());
        loansScroll.setOpaque(false);
        loansScroll.getViewport().setOpaque(false);
        loansScroll.getVerticalScrollBar().setUnitIncrement(16);
        loansScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        centerPanel.add(loansScroll, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 8));
        bottomPanel.setOpaque(false);

        JPanel booksTopRow = new JPanel(new BorderLayout(8, 0));
        booksTopRow.setOpaque(false);
        SectionHeader booksHeader = new SectionHeader(
            "Sách mới nhập & Nổi bật",
            "Xem toàn bộ kho sách",
            () -> navigationCallback.accept("CATALOG")
        );
        JPanel carouselNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        carouselNav.setOpaque(false);
        JButton btnPrev = UITheme.createPillButton("<", UITheme.TINT, UITheme.ON_TINT);
        btnPrev.setPreferredSize(new Dimension(32, 28));
        btnPrev.setMargin(new Insets(0, 0, 0, 0));
        btnPrev.setToolTipText("Cuộn sang trái");
        btnPrev.addActionListener(e -> smoothScrollBooks(newBooksScroll, -240));
        JButton btnNext = UITheme.createPillButton(">", UITheme.TINT, UITheme.ON_TINT);
        btnNext.setPreferredSize(new Dimension(32, 28));
        btnNext.setMargin(new Insets(0, 0, 0, 0));
        btnNext.setToolTipText("Cuộn sang phải");
        btnNext.addActionListener(e -> smoothScrollBooks(newBooksScroll, 240));
        carouselNav.add(btnPrev);
        carouselNav.add(btnNext);
        booksTopRow.add(booksHeader, BorderLayout.CENTER);
        booksTopRow.add(carouselNav, BorderLayout.EAST);
        bottomPanel.add(booksTopRow, BorderLayout.NORTH);

        newBooksGrid.setOpaque(true);
        newBooksGrid.setBackground(UITheme.PAGE_BG);
        newBooksScroll = new JScrollPane(newBooksGrid);
        newBooksScroll.setBorder(BorderFactory.createEmptyBorder());
        newBooksScroll.setOpaque(true);
        newBooksScroll.setBackground(UITheme.PAGE_BG);
        newBooksScroll.getViewport().setOpaque(true);
        newBooksScroll.getViewport().setBackground(UITheme.PAGE_BG);
        newBooksScroll.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
        newBooksScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        newBooksScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        newBooksScroll.getHorizontalScrollBar().setUnitIncrement(24);
        newBooksScroll.setPreferredSize(new Dimension(800, 236));
        newBooksScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
        newBooksScroll.addMouseWheelListener(e -> {
            smoothScrollBooks(newBooksScroll, e.getWheelRotation() * 140);
            e.consume();
        });
        newBooksScroll.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (autoSlideTimer != null) autoSlideTimer.stop();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                startAutoSlide();
            }
        });
        bottomPanel.add(newBooksScroll, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel createHeaderBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);

        JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBox.setOpaque(false);

        lblGreeting.setFont(UITheme.FONT_TITLE.deriveFont(Font.BOLD, 20f));
        lblGreeting.setForeground(UITheme.TEXT_MAIN);
        leftBox.add(lblGreeting);

        lblCardTag.setFont(UITheme.FONT_REGULAR.deriveFont(12f));
        lblCardTag.setForeground(UITheme.PRIMARY);
        lblCardTag.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.TINT, 1, true),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
        leftBox.add(lblCardTag);

        bar.add(leftBox, BorderLayout.WEST);

        boolean isOpen = LocalTime.now().isBefore(LocalTime.of(17, 0));
        lblOpeningStatus.setFont(UITheme.FONT_REGULAR.deriveFont(12f));
        if (isOpen) {
            lblOpeningStatus.setText("● Mở cửa · đóng lúc 17:00");
            lblOpeningStatus.setForeground(UITheme.SUCCESS_GREEN);
        } else {
            lblOpeningStatus.setText("● Đã đóng cửa · mở lại 07:30");
            lblOpeningStatus.setForeground(UITheme.TEXT_MUTED);
        }
        bar.add(lblOpeningStatus, BorderLayout.EAST);

        return bar;
    }

    private void setupAlertBanner() {
        alertBanner.setBackground(UITheme.DANGER_BG);
        alertBanner.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#FECACA"), 1, true),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        alertBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        alertBanner.setVisible(false);

        lblAlertMessage.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 13f));
        lblAlertMessage.setForeground(UITheme.DANGER_TEXT);
        lblAlertMessage.setIcon(com.ximilib.presentation.util.IconFactory.createWarningIcon(UITheme.DANGER_TEXT, 16));
        lblAlertMessage.setIconTextGap(8);
        alertBanner.add(lblAlertMessage, BorderLayout.CENTER);

        btnAlertAction.setFont(UITheme.FONT_REGULAR.deriveFont(12f));
        btnAlertAction.setForeground(Color.WHITE);
        btnAlertAction.setBackground(UITheme.DANGER_TEXT);
        btnAlertAction.setFocusPainted(false);
        btnAlertAction.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAlertAction.setToolTipText("Xem chi tiết sách quá hạn hoặc thanh toán tiền phạt");
        btnAlertAction.addActionListener(e -> {
            User currentUser = UserSession.getCurrentUser();
            String userId = (currentUser != null) ? currentUser.getId() : "";
            ReaderDashboardDto.ReaderDashboardData data = dashboardService.getReaderDashboardData(userId);
            if (data != null && data.summary() != null && data.summary().overdueLoansCount() > 0) {
                if (navigationCallback != null) {
                    navigationCallback.accept("Phiếu mượn của tôi");
                }
                return;
            }
            showFineDetailsModal();
        });
        alertBanner.add(btnAlertAction, BorderLayout.EAST);
    }

    private void showFineDetailsModal() {
        User currentUser = UserSession.getCurrentUser();
        String userId = (currentUser != null) ? currentUser.getId() : "";
        ReaderDashboardDto.ReaderDashboardData data = dashboardService.getReaderDashboardData(userId);
        if (data == null || data.summary() == null || data.summary().unpaidFineAmount() == null
            || data.summary().unpaidFineAmount().compareTo(BigDecimal.ZERO) <= 0) {
            UiModalHelper.showToastSuccess(this, "Tuyệt vời! Bạn hiện không có khoản nợ phạt nào chưa đóng.");
            alertBanner.setVisible(false);
            return;
        }

        BigDecimal amount = data.summary().unpaidFineAmount();
        String amountStr = currencyFormatter.format(amount);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(380, 150));

        JLabel lblMsg = new JLabel("<html><b>Hệ thống ghi nhận bạn có nghĩa vụ tài chính chưa hoàn tất:</b><br><br>"
            + "Tổng tiền nợ phạt: <font color='#BE123C' size='+1'><b>" + amountStr + "</b></font><br><br>"
            + "Bạn có thể quét mã VietQR Napas247 để thanh toán trực tuyến ngay, hoặc nộp trực tiếp tại quầy Thủ thư để tiếp tục mượn sách.</html>");
        p.add(lblMsg);

        UiModalHelper.showCustomModal(
            this,
            "FINE_DETAIL_MODAL",
            "Chi Tiết Nợ Phạt Thư Viện",
            p,
            UiModalHelper.cancelConfirmOptions("Đóng", "Thanh toán VietQR"),
            (controller, action) -> {
                if (action == SimpleModalBorder.OK_OPTION) {
                    controller.close();
                    VietQrModalPanel.show(
                        this,
                        "FINE-" + userId,
                        amount,
                        () -> {
                            try {
                                circulationService.payFine("FINE-" + userId, "VIETQR");
                                UiModalHelper.showToastSuccess(this, "Đã thanh toán tiền phạt thành công qua VietQR!");
                                loadDashboardDataAsync();
                            } catch (Exception ex) {
                                UiModalHelper.showToastWarning(this, "Đã ghi nhận thanh toán: " + ex.getMessage());
                                loadDashboardDataAsync();
                            }
                        }
                    );
                } else if (action == SimpleModalBorder.CANCEL_OPTION || action == SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    public void loadDashboardDataAsync() {
        User currentUser = UserSession.getCurrentUser();
        String userId = (currentUser != null) ? currentUser.getId() : "";
        String fullName = (currentUser != null && currentUser.getFullName() != null) ? currentUser.getFullName() : "Bạn đọc";

        lblGreeting.setText("Xin chào, " + fullName);

        new SwingWorker<ReaderDashboardDto.ReaderDashboardData, Void>() {
            @Override
            protected ReaderDashboardDto.ReaderDashboardData doInBackground() {
                return dashboardService.getReaderDashboardData(userId);
            }

            @Override
            protected void done() {
                try {
                    ReaderDashboardDto.ReaderDashboardData data = get();
                    SwingUtilities.invokeLater(() -> renderDashboard(data));
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void renderDashboard(ReaderDashboardDto.ReaderDashboardData data) {
        if (data == null) return;

        ReaderDashboardDto.ReaderSummary summary = data.summary();
        if (summary != null) {
            String cardText = "Thẻ: " + summary.cardNumber();
            if (summary.cardExpired()) {
                cardText += " (Hết hạn)";
                lblCardTag.setForeground(UITheme.DANGER_TEXT);
            } else if (summary.cardActive()) {
                cardText += " (Hoạt động)";
                lblCardTag.setForeground(UITheme.SUCCESS_GREEN);
            }
            lblCardTag.setText(cardText);

            if (summary.hasViolationOrDebt()) {
                StringBuilder msg = new StringBuilder("Bạn có ");
                if (summary.overdueLoansCount() > 0) {
                    msg.append(summary.overdueLoansCount()).append(" cuốn sách quá hạn. ");
                    btnAlertAction.setText("Xem phiếu & Trả sách");
                } else {
                    btnAlertAction.setText("Chi tiết nợ phạt");
                }
                if (summary.unpaidFineAmount() != null && summary.unpaidFineAmount().compareTo(java.math.BigDecimal.ZERO) > 0) {
                    msg.append("Tiền phạt chưa đóng: ").append(currencyFormatter.format(summary.unpaidFineAmount())).append(". ");
                }
                msg.append("Vui lòng xử lý để tiếp tục mượn sách.");
                lblAlertMessage.setText(msg.toString());
                alertBanner.setVisible(true);
            } else {
                alertBanner.setVisible(false);
            }
        }

        User currentUser = UserSession.getCurrentUser();
        if (currentUser != null && currentUser.isGuest()) {
            lblGreeting.setText("Chào mừng quý khách đến với Thư viện XimiLib!");
            lblCardTag.setText("Khách vãng lai");
            alertBanner.setVisible(false);
            if (loanHeader != null) loanHeader.setVisible(false);
            loansContentPanel.setVisible(false);
        } else {
            if (loanHeader != null) loanHeader.setVisible(true);
            loansContentPanel.setVisible(true);
        }

        if (currentUser == null || !currentUser.isGuest()) {
            renderActiveLoans(data.activeLoans());
        }

        renderNewBooks(data.newBooks());
        startAutoSlide();

        revalidate();
        repaint();
    }

    private void renderActiveLoans(List<ReaderDashboardDto.ReaderActiveLoan> loans) {
        loansContentPanel.removeAll();

        if (loans == null || loans.isEmpty()) {
            EmptyStatePanel emptyPanel = new EmptyStatePanel(
                Illustrations.EMPTY_BORROW,
                110,
                "Bạn hiện không mượn cuốn sách nào",
                "Khám phá hàng ngàn đầu sách hấp dẫn và cập nhật tại thư viện.",
                "Khám phá kho sách",
                () -> navigationCallback.accept("CATALOG")
            );
            emptyPanel.setBackground(UITheme.CARD_BG);
            emptyPanel.setOpaque(true);
            emptyPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
            ));
            emptyPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
            loansContentPanel.add(emptyPanel);
        } else {
            for (ReaderDashboardDto.ReaderActiveLoan loan : loans) {
                loansContentPanel.add(createLoanItemCard(loan));
                loansContentPanel.add(Box.createVerticalStrut(10));
            }
        }
    }

    private JPanel createLoanItemCard(ReaderDashboardDto.ReaderActiveLoan loan) {
        JPanel card = new JPanel(new BorderLayout(16, 0));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        card.setPreferredSize(new Dimension(0, 96));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 98));

        JLabel lblCover = new JLabel();
        lblCover.setPreferredSize(new Dimension(50, 75));
        lblCover.setMinimumSize(new Dimension(50, 75));
        lblCover.setMaximumSize(new Dimension(50, 75));
        lblCover.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        lblCover.setHorizontalAlignment(SwingConstants.CENTER);
        lblCover.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblCover.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openBookDetail(loan.bookId());
            }
        });
        loadMiniCoverAsync(lblCover, loan.coverImage(), loan.bookTitle());
        card.add(lblCover, BorderLayout.WEST);

        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel(loan.bookTitle());
        lblTitle.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 14f));
        lblTitle.setForeground(UITheme.TEXT_MAIN);
        lblTitle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblTitle.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openBookDetail(loan.bookId());
            }
        });

        JLabel lblAuthor = new JLabel(loan.authorName());
        lblAuthor.setFont(UITheme.FONT_REGULAR.deriveFont(12f));
        lblAuthor.setForeground(UITheme.TEXT_MUTED);

        JLabel lblDates = new JLabel(
            "Mượn: " + loan.borrowDate().format(dateFormatter) + "  ·  Hạn trả: " + loan.dueDate().format(dateFormatter)
        );
        lblDates.setFont(UITheme.FONT_REGULAR.deriveFont(12f));
        lblDates.setForeground(UITheme.TEXT_MUTED);

        centerPanel.add(lblTitle);
        centerPanel.add(Box.createVerticalStrut(2));
        centerPanel.add(lblAuthor);
        centerPanel.add(Box.createVerticalStrut(4));
        centerPanel.add(lblDates);

        card.add(centerPanel, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        rightPanel.setOpaque(false);

        JLabel lblBadge = new JLabel(loan.classification().displayText());
        lblBadge.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 11f));
        lblBadge.setOpaque(true);
        lblBadge.setBackground(LoanDueBadgeHelper.getBackgroundColor(loan.classification().type()));
        lblBadge.setForeground(LoanDueBadgeHelper.getTextColor(loan.classification().type()));
        lblBadge.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LoanDueBadgeHelper.getBorderColor(loan.classification().type()), 1, true),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)
        ));
        rightPanel.add(lblBadge);

        JButton btnRenew = new JButton("Gia hạn (+14 ngày)");
        btnRenew.setFont(UITheme.FONT_REGULAR.deriveFont(11f));
        btnRenew.setFocusPainted(false);

        if (loan.canRenew()) {
            btnRenew.setBackground(UITheme.CARD_BG);
            btnRenew.setForeground(UITheme.PRIMARY);
            btnRenew.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.PRIMARY, 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
            ));
            btnRenew.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnRenew.setToolTipText("Gia hạn thêm 14 ngày cho cuốn sách này (tối đa 1 lần)");
            btnRenew.addActionListener(e -> handleRenewLoan(loan));
        } else {
            btnRenew.setEnabled(false);
            btnRenew.setForeground(UITheme.TEXT_MUTED);
            btnRenew.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
            ));
            btnRenew.setToolTipText(loan.renewDisabledReason());
        }
        rightPanel.add(btnRenew);

        JButton btnReturn = UITheme.createPillButton("Trả sách", UITheme.TINT, UITheme.ON_TINT);
        btnReturn.setFont(UITheme.FONT_REGULAR.deriveFont(11f));
        btnReturn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnReturn.setToolTipText("Đi tới danh sách phiếu mượn để trả sách hoặc báo mất");
        btnReturn.addActionListener(e -> {
            if (navigationCallback != null) {
                navigationCallback.accept("Phiếu mượn của tôi");
            }
        });
        rightPanel.add(btnReturn);

        card.add(rightPanel, BorderLayout.EAST);
        return card;
    }

    private void loadMiniCoverAsync(JLabel label, String path, String title) {
        int w = 50, h = 75;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(UITheme.PASTEL);
        g2.fillRect(0, 0, w, h);
        g2.setColor(UITheme.ON_PASTEL);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
        String initial = (title != null && !title.isBlank()) ? String.valueOf(title.charAt(0)).toUpperCase() : "B";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(initial, (w - fm.stringWidth(initial)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        label.setIcon(new ImageIcon(img));

        if (path == null || path.isBlank()) return;

        new SwingWorker<ImageIcon, Void>() {
            @Override
            protected ImageIcon doInBackground() {
                try {
                    BufferedImage raw = null;
                    String resPath = path.startsWith("/") ? path : "/assets/covers/" + path;
                    URL url = getClass().getResource(resPath);
                    if (url != null) raw = ImageIO.read(url);
                    if (raw == null) {
                        File f = new File(path);
                        if (f.exists()) raw = ImageIO.read(f);
                    }
                    if (raw == null) {
                        File fRes = new File("sources/src/main/resources/assets/covers/" + new File(path).getName());
                        if (fRes.exists()) raw = ImageIO.read(fRes);
                    }
                    if (raw != null) {
                        Image scaled = raw.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                        return new ImageIcon(scaled);
                    }
                } catch (Exception ignored) {}
                return null;
            }

            @Override
            protected void done() {
                try {
                    ImageIcon icon = get();
                    if (icon != null) label.setIcon(icon);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void handleRenewLoan(ReaderDashboardDto.ReaderActiveLoan loan) {
        UiModalHelper.showConfirm(
            this,
            "Xác nhận gia hạn mượn sách",
            "Bạn có muốn gia hạn thêm 14 ngày cho cuốn sách '" + loan.bookTitle() + "' không?\n(Mỗi phiếu chỉ được gia hạn tối đa 1 lần).",
            "Hủy",
            "Gia hạn",
            () -> {
                new SwingWorker<Void, Void>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        circulationService.renewLoan(loan.ticketId(), "Độc giả tự gia hạn qua cổng trực tuyến");
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            SwingUtilities.invokeLater(() -> {
                                UiModalHelper.showToastSuccess(ReaderHomePanel.this, "Gia hạn sách thành công thêm 14 ngày!");
                                loadDashboardDataAsync();
                            });
                        } catch (Exception ex) {
                            String err = (ex.getCause() != null) ? ex.getCause().getMessage() : ex.getMessage();
                            SwingUtilities.invokeLater(() -> UiModalHelper.showToastError(ReaderHomePanel.this, "Không thể gia hạn: " + err));
                        }
                    }
                }.execute();
            }
        );
    }

    private void renderNewBooks(List<StaffDashboardDto.NewBookTileDto> books) {
        newBooksGrid.removeAll();

        if (books == null || books.isEmpty()) {
            JLabel lblEmpty = new JLabel("Chưa có sách mới nhập gần đây.");
            lblEmpty.setFont(UITheme.FONT_REGULAR.deriveFont(13f));
            lblEmpty.setForeground(UITheme.TEXT_MUTED);
            newBooksGrid.add(lblEmpty);
        } else {
            for (StaffDashboardDto.NewBookTileDto book : books) {
                BookCoverTile tile = new BookCoverTile(
                    book.coverPath(),
                    book.title(),
                    book.author(),
                    book.availableCopies(),
                    () -> openBookDetail(book.bookId())
                );
                newBooksGrid.add(tile);
            }
        }
    }

    private void openBookDetail(String bookId) {
        new SwingWorker<BookSummaryDto, Void>() {
            @Override
            protected BookSummaryDto doInBackground() {
                com.ximilib.application.dto.PagedResult<BookSummaryDto> res = bookCatalogService.searchBooks(
                    new BookSearchCriteria(bookId, null, BookSearchCriteria.AvailabilityFilter.ALL),
                    1, 1
                );
                return (res != null && !res.getItems().isEmpty()) ? res.getItems().get(0) : null;
            }

            @Override
            protected void done() {
                try {
                    BookSummaryDto book = get();
                    if (book != null) {
                        SwingUtilities.invokeLater(() -> BookDetailModalPanel.show(ReaderHomePanel.this, book));
                    }
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void smoothScrollBooks(JScrollPane scroll, int delta) {
        if (scroll == null) return;
        if (carouselScrollTimer != null && carouselScrollTimer.isRunning()) {
            carouselScrollTimer.stop();
        }
        JScrollBar bar = scroll.getHorizontalScrollBar();
        int maxVal = Math.max(0, bar.getMaximum() - bar.getVisibleAmount());
        int target = Math.max(0, Math.min(maxVal, bar.getValue() + delta));
        int start = bar.getValue();
        int diff = target - start;
        if (diff == 0) return;

        carouselScrollTimer = new javax.swing.Timer(15, null);
        carouselScrollTimer.addActionListener(new java.awt.event.ActionListener() {
            int step = 0;
            final int totalSteps = 12;
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                step++;
                float progress = (float) step / totalSteps;
                bar.setValue((int) (start + diff * progress));
                if (step >= totalSteps) {
                    bar.setValue(target);
                    carouselScrollTimer.stop();
                }
            }
        });
        carouselScrollTimer.start();
    }

    private void startAutoSlide() {
        if (autoSlideTimer != null && autoSlideTimer.isRunning()) return;
        autoSlideTimer = new javax.swing.Timer(4500, e -> {
            if (newBooksScroll != null && newBooksScroll.isShowing()) {
                JScrollBar bar = newBooksScroll.getHorizontalScrollBar();
                if (bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - 10) {
                    smoothScrollBooks(newBooksScroll, -bar.getMaximum());
                } else {
                    smoothScrollBooks(newBooksScroll, 240);
                }
            }
        });
        autoSlideTimer.start();
    }

    @Override
    public void removeNotify() {
        if (autoSlideTimer != null) {
            autoSlideTimer.stop();
        }
        if (carouselScrollTimer != null) {
            carouselScrollTimer.stop();
        }
        super.removeNotify();
    }
}
