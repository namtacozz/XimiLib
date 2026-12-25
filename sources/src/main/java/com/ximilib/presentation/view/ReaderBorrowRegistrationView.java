package com.ximilib.presentation.view;

import com.ximilib.application.dto.BookSearchCriteria;
import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.application.dto.PagedResult;
import com.ximilib.application.service.BookCatalogService;
import com.ximilib.application.service.CirculationService;
import com.ximilib.domain.model.LibraryPolicy;
import com.ximilib.domain.model.LoanType;
import com.ximilib.domain.repository.CirculationRepository.BookCopyInfo;
import com.ximilib.domain.repository.CirculationRepository.UserCardInfo;
import com.ximilib.domain.model.User;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReaderBorrowRegistrationView extends BaseViewPanel {

    private final CirculationService circulationService;
    private final BookCatalogService bookCatalogService;
    private final User currentUser;
    private final Runnable onSuccessNavigate;

    private JLabel lblCardHolderName;
    private JLabel lblCardNumber;
    private JLabel lblCardStatus;
    private JLabel lblActiveLoansCount;

    private SearchField txtBookSearch;
    private DefaultListModel<BookSummaryDto> bookListModel;
    private JList<BookSummaryDto> bookList;
    private CardLayout listCardLayout;
    private JPanel listCardPanel;

    private JLabel lblCover;
    private JLabel lblBookTitle;
    private JLabel lblBookMeta;
    private JLabel lblBookLocation;
    private JComboBox<String> cmbAvailableCopies;
    private final List<BookCopyInfo> currentCopies = new ArrayList<>();

    private JToggleButton btnVeNha;
    private JToggleButton btnTaiCho;
    private JLabel lblDueDatePreview;
    private JTextField txtNotes;
    private JLabel lblInlineWarning;
    private JButton btnConfirmBorrow;

    private BookSummaryDto selectedBook;
    private UserCardInfo userCard;

    public ReaderBorrowRegistrationView(CirculationService circulationService,
                                        BookCatalogService bookCatalogService,
                                        User currentUser,
                                        Runnable onSuccessNavigate) {
        this.circulationService = circulationService;
        this.bookCatalogService = bookCatalogService;
        this.currentUser = currentUser;
        this.onSuccessNavigate = onSuccessNavigate;

        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(10, 20, 14, 20));

        initUI();
        loadUserCardData();
        searchBooksAsync("");
    }

    private void initUI() {

        add(createCardInfoHeader(), BorderLayout.NORTH);

        JPanel contentGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        contentGrid.setOpaque(false);

        contentGrid.add(createBookSelectionPanel());
        contentGrid.add(createBorrowConfirmationPanel());

        add(contentGrid, BorderLayout.CENTER);
    }

    private JPanel createCardInfoHeader() {
        JPanel panel = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UITheme.CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(8, 16, 8, 16));
        panel.setPreferredSize(new Dimension(0, 52));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        JLabel iconBadge = new JLabel("💳");
        iconBadge.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));

        JPanel infoBox = new JPanel();
        infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));
        infoBox.setOpaque(false);

        lblCardHolderName = new JLabel("Độc giả: " + currentUser.getFullName());
        lblCardHolderName.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 13f));
        lblCardHolderName.setForeground(UITheme.TEXT_MAIN);

        lblCardNumber = new JLabel("Mã thẻ: Đang tải... | Tên đăng nhập: " + currentUser.getUsername());
        lblCardNumber.setFont(UITheme.FONT_REGULAR.deriveFont(11f));
        lblCardNumber.setForeground(UITheme.TEXT_MUTED);

        infoBox.add(lblCardHolderName);
        infoBox.add(lblCardNumber);

        left.add(iconBadge);
        left.add(infoBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 2));
        right.setOpaque(false);

        lblCardStatus = new JLabel("Trạng thái: Đang kiểm tra");
        lblCardStatus.setFont(UITheme.FONT_BADGE);
        lblCardStatus.setOpaque(true);
        lblCardStatus.setBackground(UITheme.TINT);
        lblCardStatus.setForeground(UITheme.PRIMARY);
        lblCardStatus.setBorder(new EmptyBorder(3, 8, 3, 8));

        lblActiveLoansCount = new JLabel("Đang mượn: 0/3 cuốn về nhà");
        lblActiveLoansCount.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 12f));
        lblActiveLoansCount.setForeground(UITheme.TEXT_MAIN);

        right.add(lblCardStatus);
        right.add(lblActiveLoansCount);

        panel.add(left, BorderLayout.WEST);
        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    private JPanel createBookSelectionPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UITheme.CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topBox = new JPanel(new BorderLayout(0, 8));
        topBox.setOpaque(false);

        JLabel lblTitle = new JLabel("1. Tìm & Chọn đầu sách muốn mượn");
        lblTitle.setFont(UITheme.FONT_TITLE);
        lblTitle.setForeground(UITheme.TEXT_MAIN);

        txtBookSearch = new SearchField("Nhập tên sách, tác giả hoặc thể loại...");
        txtBookSearch.setPreferredSize(new Dimension(300, 36));
        bindDebouncedSearch(txtBookSearch, 300, () -> searchBooksAsync(txtBookSearch.getText().trim()));

        topBox.add(lblTitle, BorderLayout.NORTH);
        topBox.add(txtBookSearch, BorderLayout.SOUTH);

        bookListModel = new DefaultListModel<>();
        bookList = new JList<>(bookListModel);
        bookList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookList.setCellRenderer(new BookListRenderer());
        bookList.setBackground(UITheme.CARD_BG);
        bookList.setFixedCellHeight(68);

        bookList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                BookSummaryDto chosen = bookList.getSelectedValue();
                if (chosen != null) {
                    selectBook(chosen);
                }
            }
        });

        JScrollPane scrollList = new JScrollPane(bookList);
        scrollList.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        scrollList.getVerticalScrollBar().setUnitIncrement(14);

        listCardLayout = new CardLayout();
        listCardPanel = new JPanel(listCardLayout);
        listCardPanel.setOpaque(false);
        listCardPanel.add(scrollList, "LIST");
        listCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            110,
            "Không tìm thấy sách phù hợp",
            "Thử nhập tên sách hoặc tác giả khác."
        ), "EMPTY");

        panel.add(topBox, BorderLayout.NORTH);
        panel.add(listCardPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createBorrowConfirmationPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UITheme.CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel lblHeader = new JLabel("2. Thông tin đăng ký & Xác nhận");
        lblHeader.setFont(UITheme.FONT_TITLE);
        lblHeader.setForeground(UITheme.TEXT_MAIN);
        panel.add(lblHeader, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JPanel bookPreviewCard = new JPanel(new BorderLayout(12, 0));
        bookPreviewCard.setOpaque(true);
        bookPreviewCard.setBackground(new Color(248, 250, 252));
        bookPreviewCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookPreviewCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        bookPreviewCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1),
            new EmptyBorder(8, 10, 8, 10)
        ));

        lblCover = new JLabel("Chưa chọn", SwingConstants.CENTER);
        lblCover.setPreferredSize(new Dimension(68, 92));
        lblCover.setMinimumSize(new Dimension(68, 92));
        lblCover.setMaximumSize(new Dimension(68, 92));
        lblCover.setOpaque(true);
        lblCover.setBackground(Color.WHITE);
        lblCover.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));

        JPanel coverContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        coverContainer.setOpaque(false);
        coverContainer.add(lblCover);

        JPanel bookDetails = new JPanel();
        bookDetails.setLayout(new BoxLayout(bookDetails, BoxLayout.Y_AXIS));
        bookDetails.setOpaque(false);

        lblBookTitle = new JLabel("Vui lòng chọn một cuốn sách từ danh sách");
        lblBookTitle.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 12f));
        lblBookTitle.setForeground(UITheme.TEXT_MAIN);

        lblBookMeta = new JLabel("Tác giả: -- | Thể loại: --");
        lblBookMeta.setFont(UITheme.FONT_SMALL);
        lblBookMeta.setForeground(UITheme.TEXT_MUTED);

        lblBookLocation = new JLabel("Vị trí kệ: --");
        lblBookLocation.setFont(UITheme.FONT_SMALL);
        lblBookLocation.setForeground(UITheme.PRIMARY);

        bookDetails.add(lblBookTitle);
        bookDetails.add(Box.createVerticalStrut(3));
        bookDetails.add(lblBookMeta);
        bookDetails.add(Box.createVerticalStrut(4));
        bookDetails.add(lblBookLocation);
        bookDetails.add(Box.createVerticalGlue());

        bookPreviewCard.add(coverContainer, BorderLayout.WEST);
        bookPreviewCard.add(bookDetails, BorderLayout.CENTER);

        body.add(bookPreviewCard);
        body.add(Box.createVerticalStrut(10));

        JLabel lblCopySelect = new JLabel("Chọn cuốn sách vật lý (mã sách khả dụng):");
        lblCopySelect.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 12f));
        lblCopySelect.setForeground(UITheme.TEXT_MAIN);
        lblCopySelect.setAlignmentX(Component.LEFT_ALIGNMENT);

        cmbAvailableCopies = new JComboBox<>();
        cmbAvailableCopies.setFont(UITheme.FONT_REGULAR);
        cmbAvailableCopies.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        cmbAvailableCopies.setPreferredSize(new Dimension(300, 32));
        cmbAvailableCopies.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(lblCopySelect);
        body.add(Box.createVerticalStrut(4));
        body.add(cmbAvailableCopies);
        body.add(Box.createVerticalStrut(8));

        JLabel lblFormTitle = new JLabel("Hình thức mượn sách:");
        lblFormTitle.setFont(UITheme.FONT_REGULAR.deriveFont(Font.BOLD, 12f));
        lblFormTitle.setForeground(UITheme.TEXT_MAIN);
        lblFormTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnVeNha = new JToggleButton("Về nhà (14 ngày)");
        btnTaiCho = new JToggleButton("Tại chỗ (Trong ngày)");
        btnVeNha.setToolTipText("Mượn về nhà");
        btnTaiCho.setToolTipText("Đọc tại chỗ");
        btnVeNha.setFont(UITheme.FONT_BOLD);
        btnTaiCho.setFont(UITheme.FONT_BOLD);
        btnVeNha.setFocusPainted(false);
        btnTaiCho.setFocusPainted(false);
        btnVeNha.setPreferredSize(new Dimension(155, 32));
        btnTaiCho.setPreferredSize(new Dimension(175, 32));
        btnVeNha.putClientProperty("JComponent.roundRect", true);
        btnTaiCho.putClientProperty("JComponent.roundRect", true);
        btnVeNha.setSelected(true);

        ButtonGroup grp = new ButtonGroup();
        grp.add(btnVeNha);
        grp.add(btnTaiCho);

        btnVeNha.addActionListener(e -> updateLoanTypeToggleUI());
        btnTaiCho.addActionListener(e -> updateLoanTypeToggleUI());

        JPanel radioRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        radioRow.setOpaque(false);
        radioRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        radioRow.add(btnVeNha);
        radioRow.add(btnTaiCho);

        body.add(lblFormTitle);
        body.add(Box.createVerticalStrut(3));
        body.add(radioRow);
        body.add(Box.createVerticalStrut(8));

        lblDueDatePreview = new JLabel("Hạn trả dự kiến: --");
        lblDueDatePreview.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDueDatePreview.setForeground(new Color(13, 148, 136));
        lblDueDatePreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblDueDatePreview);
        body.add(Box.createVerticalStrut(8));

        JLabel lblNotes = new JLabel("Ghi chú mượn (Tùy chọn):");
        lblNotes.setFont(UITheme.FONT_SMALL);
        lblNotes.setForeground(UITheme.TEXT_MUTED);
        lblNotes.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtNotes = new JTextField();
        txtNotes.setFont(UITheme.FONT_REGULAR);
        txtNotes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        txtNotes.setPreferredSize(new Dimension(300, 30));
        txtNotes.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtNotes.putClientProperty("JComponent.roundRect", true);
        txtNotes.putClientProperty("JTextField.placeholderText", "VD: Nhận sách vào buổi chiều...");

        body.add(lblNotes);
        body.add(Box.createVerticalStrut(3));
        body.add(txtNotes);
        body.add(Box.createVerticalGlue());

        panel.add(body, BorderLayout.CENTER);

        JPanel bottomWrap = new JPanel(new BorderLayout(0, 6));
        bottomWrap.setOpaque(false);
        bottomWrap.setBorder(new EmptyBorder(8, 0, 0, 0));

        lblInlineWarning = UITheme.createInlineErrorLabel();
        bottomWrap.add(lblInlineWarning, BorderLayout.NORTH);

        btnConfirmBorrow = UITheme.createPillButton("XÁC NHẬN ĐĂNG KÝ MƯỢN", UITheme.PRIMARY, Color.WHITE);
        btnConfirmBorrow.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnConfirmBorrow.setPreferredSize(new Dimension(Integer.MAX_VALUE, 40));
        btnConfirmBorrow.setToolTipText("Đăng ký mượn");
        btnConfirmBorrow.addActionListener(e -> handleConfirmBorrow());

        bottomWrap.add(btnConfirmBorrow, BorderLayout.CENTER);
        panel.add(bottomWrap, BorderLayout.SOUTH);
        updateLoanTypeToggleUI();

        return panel;
    }

    public void selectBook(BookSummaryDto book) {
        if (book == null) return;
        this.selectedBook = book;

        lblBookTitle.setText("<html><b style='font-size:12px; color:#1e293b;'>" + book.getTitle() + "</b></html>");
        lblBookMeta.setText("<html><span style='color:#64748b; font-size:11px;'>Tác giả: <b>" + (book.getAuthor() != null ? book.getAuthor() : "Không rõ") +
            "</b> | Thể loại: <b>" + (book.getCategoryName() != null ? book.getCategoryName() : "Không rõ") + "</b></span></html>");

        loadCoverAsync(lblCover, book.getCoverImage());
        loadAvailableCopiesAsync(book.getBookId());
    }

    private void updateLoanTypeToggleUI() {
        if (btnVeNha.isSelected()) {
            btnVeNha.setBackground(UITheme.PRIMARY);
            btnVeNha.setForeground(Color.WHITE);
            btnVeNha.setIcon(com.ximilib.presentation.util.IconFactory.createBookIcon(Color.WHITE, 14));
            btnTaiCho.setBackground(UITheme.CARD_BG);
            btnTaiCho.setForeground(UITheme.TEXT_MAIN);
            btnTaiCho.setIcon(com.ximilib.presentation.util.IconFactory.createClockIcon(UITheme.TEXT_MUTED, 14));
        } else {
            btnTaiCho.setBackground(UITheme.PRIMARY);
            btnTaiCho.setForeground(Color.WHITE);
            btnTaiCho.setIcon(com.ximilib.presentation.util.IconFactory.createClockIcon(Color.WHITE, 14));
            btnVeNha.setBackground(UITheme.CARD_BG);
            btnVeNha.setForeground(UITheme.TEXT_MAIN);
            btnVeNha.setIcon(com.ximilib.presentation.util.IconFactory.createBookIcon(UITheme.TEXT_MUTED, 14));
        }
        updateDueDatePreview();
    }

    private void updateDueDatePreview() {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        if (btnVeNha.isSelected()) {
            LocalDateTime due = LocalDateTime.now().plusDays(LibraryPolicy.LOAN_DAYS_HOME).with(LocalTime.of(23, 59));
            lblDueDatePreview.setText("Hạn trả dự kiến: " + due.format(dtf) + " (Thời hạn 14 ngày)");
        } else {
            LocalDateTime due = LocalDateTime.now().with(LocalTime.of(17, 0));
            lblDueDatePreview.setText("Hạn trả dự kiến: " + due.format(dtf) + " (Trước 17:00 hôm nay)");
        }
    }

    private void loadUserCardData() {
        SwingWorker<UserCardInfo, Void> worker = new SwingWorker<>() {
            @Override
            protected UserCardInfo doInBackground() {
                return circulationService.getCardInfo(currentUser.getUsername());
            }

            @Override
            protected void done() {
                try {
                    userCard = get();
                    if (userCard != null) {
                        lblCardNumber.setText("Mã thẻ: " + userCard.cardNumber() + " | Tên đăng nhập: " + currentUser.getUsername());
                        if (userCard.cardActive() && !userCard.cardExpired()) {
                            lblCardStatus.setText("Thẻ Hợp Lệ (Hoạt động)");
                            lblCardStatus.setBackground(new Color(220, 252, 231));
                            lblCardStatus.setForeground(new Color(22, 101, 52));
                        } else {
                            lblCardStatus.setText("Thẻ Bị Khóa hoặc Hết Hạn");
                            lblCardStatus.setBackground(new Color(254, 226, 226));
                            lblCardStatus.setForeground(new Color(153, 27, 27));
                        }
                    } else {
                        lblCardNumber.setText("Chưa tìm thấy hồ sơ thẻ thư viện!");
                        lblCardStatus.setText("Chưa Có Thẻ");
                    }

                    java.util.List<com.ximilib.application.dto.BorrowTicketDto> loans = circulationService.getReaderLoans(currentUser.getId());
                    long homeLoans = 0;
                    if (loans != null) {
                        for (com.ximilib.application.dto.BorrowTicketDto l : loans) {
                            if (l.getStatus() == 1 && l.getLoanType() == LoanType.VE_NHA) {
                                homeLoans++;
                            }
                        }
                    }
                    lblActiveLoansCount.setText("Đang mượn: " + homeLoans + "/3 cuốn về nhà");
                    if (userCard == null || !userCard.cardActive() || userCard.cardExpired()) {
                        UITheme.setFieldError(null, lblInlineWarning, "Thẻ thư viện chưa kích hoạt, bị khóa hoặc đã hết hạn.");
                        btnConfirmBorrow.setEnabled(false);
                    } else if (homeLoans >= 3) {
                        UITheme.setFieldError(null, lblInlineWarning, "Bạn đã đạt hạn mức tối đa 3 cuốn mượn về nhà.");
                    } else {
                        UITheme.setFieldError(null, lblInlineWarning, null);
                    }
                } catch (Exception ex) {
                    lblCardStatus.setText("Lỗi kiểm tra thẻ");
                }
            }
        };
        worker.execute();
    }

    private void searchBooksAsync(String keyword) {
        SwingWorker<List<BookSummaryDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<BookSummaryDto> doInBackground() {
                BookSearchCriteria criteria = new BookSearchCriteria(keyword, null, BookSearchCriteria.AvailabilityFilter.AVAILABLE_ONLY);
                PagedResult<BookSummaryDto> res = bookCatalogService.searchBooks(criteria, 1, 30);
                return res.getItems();
            }

            @Override
            protected void done() {
                try {
                    List<BookSummaryDto> list = get();
                    bookListModel.clear();
                    for (BookSummaryDto b : list) {
                        bookListModel.addElement(b);
                    }
                    if (selectedBook == null && !list.isEmpty()) {
                        bookList.setSelectedIndex(0);
                    }
                    if (listCardLayout != null && listCardPanel != null) {
                        listCardLayout.show(listCardPanel, list.isEmpty() ? "EMPTY" : "LIST");
                    }
                } catch (Exception e) {

                }
            }
        };
        worker.execute();
    }

    private boolean isCardEligible() {
        return userCard != null && userCard.cardActive() && !userCard.cardExpired();
    }

    private void loadAvailableCopiesAsync(String bookId) {
        cmbAvailableCopies.removeAllItems();
        cmbAvailableCopies.addItem("Đang tải danh sách cuốn sách...");
        currentCopies.clear();

        SwingWorker<List<BookCopyInfo>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<BookCopyInfo> doInBackground() {
                return circulationService.getAvailableCopies(bookId);
            }

            @Override
            protected void done() {
                try {
                    List<BookCopyInfo> copies = get();
                    cmbAvailableCopies.removeAllItems();
                    currentCopies.clear();

                    if (copies == null || copies.isEmpty()) {
                        cmbAvailableCopies.addItem("Hết sách khả dụng trên kệ!");
                        lblBookLocation.setText("Tình trạng: Hiện không còn cuốn nào sẵn sàng trên kệ");
                        lblBookLocation.setForeground(UITheme.DANGER_TEXT);
                        btnConfirmBorrow.setEnabled(isCardEligible());
                        btnConfirmBorrow.setText("ĐẶT TRƯỚC SÁCH KHI CÓ LẠI (RESERVE)");
                        btnConfirmBorrow.setBackground(new Color(217, 119, 6));
                    } else {
                        currentCopies.addAll(copies);
                        for (BookCopyInfo cp : copies) {
                            cmbAvailableCopies.addItem(cp.copyId());
                        }
                        lblBookLocation.setText("<html>Vị trí kệ: " + copies.get(0).shelfLocation() + " (Còn " + copies.size() + " cuốn sẵn sàng)</html>");
                        lblBookLocation.setForeground(new Color(13, 148, 136));
                        btnConfirmBorrow.setEnabled(isCardEligible());
                        btnConfirmBorrow.setText("XÁC NHẬN ĐĂNG KÝ MƯỢN");
                        btnConfirmBorrow.setBackground(UITheme.PRIMARY);
                    }
                } catch (Exception e) {
                    cmbAvailableCopies.removeAllItems();
                    cmbAvailableCopies.addItem("Lỗi tải bản sao");
                }
            }
        };
        worker.execute();
    }

    private void handleConfirmBorrow() {
        if (selectedBook == null) {
            UiModalHelper.showToastWarning(this, "Vui lòng chọn một cuốn sách từ danh sách!");
            return;
        }

        if (currentCopies.isEmpty()) {
            btnConfirmBorrow.setEnabled(false);
            btnConfirmBorrow.setText("Đang ghi nhận đặt trước...");
            SwingWorker<Void, Void> reserveWorker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() {
                    circulationService.reserveBook(currentUser.getId(), selectedBook.getBookId());
                    return null;
                }
                @Override
                protected void done() {
                    btnConfirmBorrow.setEnabled(true);
                    btnConfirmBorrow.setText("ĐẶT TRƯỚC SÁCH KHI CÓ LẠI");
                    try {
                        get();
                        UiModalHelper.showToastSuccess(ReaderBorrowRegistrationView.this,
                            "Đã đặt trước sách thành công! Thư viện sẽ ưu tiên giữ sách cho bạn ngay khi có sách hoàn trả về kệ.");
                    } catch (Exception ex) {
                        Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                        UiModalHelper.showToastError(ReaderBorrowRegistrationView.this, cause.getMessage());
                    }
                }
            };
            reserveWorker.execute();
            return;
        }

        if (cmbAvailableCopies.getSelectedIndex() < 0) {
            UiModalHelper.showToastWarning(this, "Vui lòng chọn mã cuốn sách hợp lệ!");
            return;
        }

        int selectedIdx = cmbAvailableCopies.getSelectedIndex();
        if (selectedIdx >= currentCopies.size()) {
            UiModalHelper.showToastWarning(this, "Vui lòng chọn mã cuốn sách hợp lệ!");
            return;
        }

        BookCopyInfo copy = currentCopies.get(selectedIdx);
        LoanType loanType = btnVeNha.isSelected() ? LoanType.VE_NHA : LoanType.TAI_CHO;
        String notes = txtNotes.getText().trim();
        if (notes.isEmpty()) {
            notes = "Độc giả đặt mượn online qua App";
        }

        btnConfirmBorrow.setEnabled(false);
        btnConfirmBorrow.setText("Đang ghi nhận...");

        final String copyBarcode = copy.copyId();
        final String noteText = notes;

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                circulationService.createLoan(
                    currentUser.getUsername(),
                    List.of(copyBarcode),
                    loanType,
                    noteText
                );
                return null;
            }

            @Override
            protected void done() {
                btnConfirmBorrow.setEnabled(true);
                btnConfirmBorrow.setText("XÁC NHẬN ĐĂNG KÝ MƯỢN");
                try {
                    get();
                    UiModalHelper.showToastSuccess(
                        ReaderBorrowRegistrationView.this,
                        "Đặt mượn thành công! Vui lòng đến quầy thư viện xuất trình thẻ thư viện trong vòng 24 giờ để nhận sách"
                    );
                    if (onSuccessNavigate != null) {
                        onSuccessNavigate.run();
                    }
                } catch (Exception ex) {
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    UiModalHelper.showToastError(ReaderBorrowRegistrationView.this, msg);
                }
            }
        };
        worker.execute();
    }

    private static final java.util.Map<String, ImageIcon> COVER_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private void loadCoverAsync(JLabel targetLabel, String coverPath) {
        if (coverPath == null || coverPath.trim().isEmpty()) {
            targetLabel.setText("No Image");
            targetLabel.setIcon(null);
            return;
        }

        ImageIcon cached = COVER_CACHE.get(coverPath);
        if (cached != null) {
            targetLabel.setIcon(cached);
            targetLabel.setText("");
            return;
        }

        SwingWorker<ImageIcon, Void> worker = new SwingWorker<>() {
            @Override
            protected ImageIcon doInBackground() {
                try {
                    String fileName = new File(coverPath).getName();
                    String resPath = coverPath.startsWith("/") ? coverPath : "/assets/covers/" + fileName;
                    java.net.URL url = getClass().getResource(resPath);
                    if (url != null) {
                        ImageIcon icon = new ImageIcon(url);
                        Image img = icon.getImage().getScaledInstance(68, 92, Image.SCALE_SMOOTH);
                        ImageIcon scaled = new ImageIcon(img);
                        COVER_CACHE.put(coverPath, scaled);
                        return scaled;
                    }
                    File file = new File("sources/src/main/resources/assets/covers/" + fileName);
                    if (!file.exists()) {
                        file = new File("src/main/resources/assets/covers/" + fileName);
                    }
                    if (file.exists()) {
                        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
                        Image img = icon.getImage().getScaledInstance(68, 92, Image.SCALE_SMOOTH);
                        ImageIcon scaled = new ImageIcon(img);
                        COVER_CACHE.put(coverPath, scaled);
                        return scaled;
                    }
                } catch (Exception ignored) {}
                return null;
            }

            @Override
            protected void done() {
                try {
                    ImageIcon ic = get();
                    if (ic != null) {
                        targetLabel.setIcon(ic);
                        targetLabel.setText("");
                    } else {
                        targetLabel.setText("Bìa sách");
                    }
                } catch (Exception e) {
                    targetLabel.setText("Bìa sách");
                }
            }
        };
        worker.execute();
    }

    private static class BookListRenderer extends JPanel implements ListCellRenderer<BookSummaryDto> {
        private final JLabel lblTitle = new JLabel();
        private final JLabel lblMeta = new JLabel();
        private final JLabel lblBadge = new JLabel();

        public BookListRenderer() {
            setLayout(new BorderLayout(8, 2));
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setOpaque(true);

            lblTitle.setFont(UITheme.FONT_BOLD);
            lblMeta.setFont(UITheme.FONT_SMALL);
            lblMeta.setForeground(UITheme.TEXT_MUTED);

            lblBadge.setFont(UITheme.FONT_BADGE);
            lblBadge.setOpaque(true);
            lblBadge.setBorder(new EmptyBorder(2, 6, 2, 6));

            JPanel center = new JPanel();
            center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
            center.setOpaque(false);
            center.add(lblTitle);
            center.add(Box.createVerticalStrut(3));
            center.add(lblMeta);

            add(center, BorderLayout.CENTER);
            add(lblBadge, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends BookSummaryDto> list,
                                                      BookSummaryDto book, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            if (book == null) return this;

            lblTitle.setText(book.getTitle());
            lblMeta.setText((book.getAuthor() != null ? book.getAuthor() : "Không rõ tác giả") + " • " +
                (book.getCategoryName() != null ? book.getCategoryName() : ""));

            int avail = book.getAvailableCopies();
            if (avail > 0) {
                lblBadge.setText("Còn " + avail + " cuốn");
                lblBadge.setBackground(UITheme.TINT);
                lblBadge.setForeground(UITheme.PRIMARY);
            } else {
                lblBadge.setText("Hết sách");
                lblBadge.setBackground(new Color(241, 245, 249));
                lblBadge.setForeground(UITheme.TEXT_MUTED);
            }

            if (isSelected) {
                setBackground(UITheme.TINT_LIGHT);
                lblTitle.setForeground(UITheme.PRIMARY);
            } else {
                setBackground(Color.WHITE);
                lblTitle.setForeground(UITheme.TEXT_MAIN);
            }

            return this;
        }
    }
}
