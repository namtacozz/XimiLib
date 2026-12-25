package com.ximilib.presentation.view;

import com.ximilib.application.dto.BookSearchCriteria;
import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.application.dto.BorrowTicketDto;
import com.ximilib.application.dto.PagedResult;
import com.ximilib.application.dto.PatronDto;
import com.ximilib.application.service.BookCatalogService;
import com.ximilib.application.service.CirculationService;
import com.ximilib.domain.model.LoanType;
import com.ximilib.domain.repository.CirculationRepository.BookCopyInfo;
import com.ximilib.domain.repository.CirculationRepository.UserCardInfo;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiText;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.util.UiModalHelper;

import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class CirculationDeskView extends BaseViewPanel {

    private final CirculationService circulationService;
    private final BookCatalogService bookCatalogService;

    private JTextField txtReaderCard;
    private JPanel pnlReaderCard;
    private JLabel lblReaderName;
    private JLabel lblReaderSub;
    private JLabel lblReaderBadge;
    private UserCardInfo currentCard;

    private JToggleButton btnMangVe;
    private JToggleButton btnTaiCho;
    private JLabel lblLoanHint;

    private JTextField txtBarcode;
    private JLabel lblBarcodeNote;
    private JLabel lblCartCounter;
    private JLabel lblInlineError;
    private JLabel step1Badge;
    private JLabel step2Badge;
    private JLabel step3Badge;
    private CardLayout wizardCardLayout;
    private JPanel wizardStepsPanel;
    private int currentStep = 1;
    private JButton btnBack;
    private JButton btnNext;
    private JPanel mainSplit;
    private JPanel leftFormCard;
    private JPanel rightCartCard;
    private final DefaultListModel<PatronDto> readerListModel = new DefaultListModel<>();
    private final List<PatronDto> allLoadedReaders = new ArrayList<>();
    private JList<PatronDto> readerCardList;
    private boolean isUpdatingReaderField = false;
    private Timer readerSuggestTimer;
    private Timer barcodeSuggestTimer;

    private JLabel lblDueDateSummary;
    private JLabel lblReaderSummary;

    private String activePendingTicketId;
    private JButton btnConfirm;
    private JLabel lblCartCountBadge;
    private JButton btnRemoveSelected;
    private JButton btnClearAll;
    private CardLayout rightCardLayout;
    private JPanel rightCenterPanel;
    private JTable cartTable;
    private DefaultTableModel cartTableModel;
    private final List<String> cartBarcodes = new ArrayList<>();

    public CirculationDeskView() {
        this(AppContainer.getInstance().getCirculationService(), AppContainer.getInstance().getBookCatalogService());
    }

    public CirculationDeskView(CirculationService service) {
        this(service, AppContainer.getInstance().getBookCatalogService());
    }

    public CirculationDeskView(CirculationService service, BookCatalogService catalogService) {
        this.circulationService = service != null ? service : AppContainer.getInstance().getCirculationService();
        this.bookCatalogService = catalogService != null ? catalogService : AppContainer.getInstance().getBookCatalogService();

        setLayout(new BorderLayout(0, 16));
        initUI();
    }

    private void initUI() {

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("Bàn lưu hành sách");
        lblTitle.setFont(UITheme.FONT_TITLE_LARGE);
        lblTitle.setForeground(UITheme.TEXT_MAIN);

        JLabel lblSub = new JLabel("Xử lý lập phiếu mượn sách tại quầy cho độc giả • Tự động tính hạn trả theo quy định");
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(lblSub);
        headerPanel.add(titleBox, BorderLayout.WEST);

        add(headerPanel, BorderLayout.NORTH);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 12));
        centerWrap.setOpaque(false);

        JPanel stepperCard = createBaseCard();
        stepperCard.setLayout(new GridLayout(1, 3, 12, 0));
        stepperCard.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        stepperCard.add(createStepHeader(1, "Thẻ bạn đọc"));
        stepperCard.add(createStepHeader(2, "Hình thức"));
        stepperCard.add(createStepHeader(3, "Chọn sách"));
        centerWrap.add(stepperCard, BorderLayout.NORTH);

        mainSplit = new JPanel(new BorderLayout(18, 0));
        mainSplit.setOpaque(false);

        leftFormCard = createLeftFormCard();
        rightCartCard = createRightTableCard();
        mainSplit.add(leftFormCard, BorderLayout.CENTER);
        rightCartCard.setVisible(false);

        centerWrap.add(mainSplit, BorderLayout.CENTER);
        centerWrap.add(createWizardBottomBar(), BorderLayout.SOUTH);
        add(centerWrap, BorderLayout.CENTER);
        goToStep(1);
        loadReaderCardListAsync("");
    }

    private JPanel createWizardBottomBar() {
        JPanel barCard = createBaseCard();
        barCard.setLayout(new BorderLayout(0, 6));
        barCard.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        lblInlineError = UITheme.createInlineErrorLabel();
        barCard.add(lblInlineError, BorderLayout.NORTH);

        JPanel navRow = new JPanel(new BorderLayout(8, 0));
        navRow.setOpaque(false);

        btnBack = UITheme.createPillButton("← Quay lại", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnBack.setToolTipText("Quay lại");
        btnBack.setFont(UITheme.FONT_SMALL);
        btnBack.setPreferredSize(new Dimension(112, 38));
        btnBack.addActionListener(e -> goToStep(Math.max(1, currentStep - 1)));

        JButton btnReset = UITheme.createPillButton("", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnReset.setIcon(createRefreshIcon(16, UITheme.TEXT_MAIN));
        btnReset.setToolTipText("Làm mới");
        btnReset.setPreferredSize(new Dimension(38, 38));
        btnReset.setMargin(new Insets(0, 0, 0, 0));
        btnReset.addActionListener(e -> resetForm());

        btnNext = UITheme.createPillButton("Tiếp tục →", UITheme.PRIMARY, Color.WHITE);
        btnNext.setToolTipText("Tiếp tục");
        btnNext.setFont(UITheme.FONT_BOLD);
        btnNext.setPreferredSize(new Dimension(132, 38));
        btnNext.addActionListener(e -> handleNextStep());

        btnConfirm = UITheme.createPillButton("XÁC NHẬN", UITheme.PRIMARY, Color.WHITE);
        btnConfirm.setIcon(createCheckIcon(14, Color.WHITE));
        btnConfirm.setToolTipText("Xác nhận cho mượn");
        btnConfirm.setFont(UITheme.FONT_BOLD);
        btnConfirm.setPreferredSize(new Dimension(150, 38));
        btnConfirm.addActionListener(e -> handleConfirmLoan());

        JPanel rightNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightNav.setOpaque(false);
        rightNav.add(btnReset);
        rightNav.add(btnNext);
        rightNav.add(btnConfirm);

        navRow.add(btnBack, BorderLayout.WEST);
        navRow.add(rightNav, BorderLayout.EAST);
        barCard.add(navRow, BorderLayout.CENTER);
        return barCard;
    }

    private JPanel createLeftFormCard() {
        JPanel card = createBaseCard();
        card.setLayout(new BorderLayout(0, 12));

        JLabel lblCardTitle = new JLabel("Thông Tin Phiếu Mượn");
        lblCardTitle.setFont(UITheme.FONT_TITLE);
        lblCardTitle.setForeground(UITheme.TEXT_MAIN);
        card.add(lblCardTitle, BorderLayout.NORTH);

        wizardCardLayout = new CardLayout();
        wizardStepsPanel = new JPanel(wizardCardLayout);
        wizardStepsPanel.setOpaque(false);

        JPanel step1 = new JPanel();
        step1.setOpaque(false);
        step1.setLayout(new BoxLayout(step1, BoxLayout.Y_AXIS));
        JLabel lblS1 = new JLabel("Bước 1: Nhập hoặc quét thẻ thư viện bạn đọc");
        lblS1.setFont(UITheme.FONT_BOLD);
        lblS1.setForeground(UITheme.TEXT_MAIN);
        lblS1.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(lblS1);
        step1.add(Box.createVerticalStrut(10));

        JPanel readerInputBox = new JPanel(new BorderLayout(8, 0));
        readerInputBox.setOpaque(false);
        readerInputBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        readerInputBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtReaderCard = new JTextField();
        txtReaderCard.setFont(UITheme.FONT_REGULAR);
        txtReaderCard.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        txtReaderCard.putClientProperty("JTextField.placeholderText", UiText.PH_SEARCH_READER);
        txtReaderCard.addActionListener(e -> checkReaderCard());

        txtReaderCard.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { triggerReaderFilter(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { triggerReaderFilter(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) { triggerReaderFilter(); }
        });

        JButton btnCheckReader = UITheme.createPillButton(" " + UiText.BTN_CHECK, UITheme.PRIMARY, Color.WHITE);
        btnCheckReader.setIcon(createSearchIcon(13, Color.WHITE));
        btnCheckReader.setToolTipText("Kiểm tra thẻ");
        btnCheckReader.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCheckReader.setPreferredSize(new Dimension(112, 36));
        btnCheckReader.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCheckReader.addActionListener(e -> checkReaderCard());

        readerInputBox.add(txtReaderCard, BorderLayout.CENTER);
        readerInputBox.add(btnCheckReader, BorderLayout.EAST);
        step1.add(readerInputBox);
        step1.add(Box.createVerticalStrut(10));

        pnlReaderCard = createReaderStatusCard();
        pnlReaderCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(pnlReaderCard);
        step1.add(Box.createVerticalStrut(10));

        JLabel lblListTitle = new JLabel("Danh sách thẻ bạn đọc khả dụng (nhấn để chọn):");
        lblListTitle.setFont(UITheme.FONT_SMALL.deriveFont(Font.BOLD));
        lblListTitle.setForeground(UITheme.TEXT_MUTED);
        lblListTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(lblListTitle);
        step1.add(Box.createVerticalStrut(6));

        readerCardList = new JList<>(readerListModel);
        readerCardList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        readerCardList.setFixedCellHeight(42);
        readerCardList.setBackground(UITheme.CARD_BG);
        readerCardList.setCursor(new Cursor(Cursor.HAND_CURSOR));
        readerCardList.setCellRenderer((list, p, index, isSelected, cellHasFocus) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
            ));
            row.setBackground(isSelected ? UITheme.TINT : UITheme.getStripedRowBg(false, index));
            String name = p.getFullName() != null ? p.getFullName() : "";
            String cardNo = p.getCardNumber() != null ? p.getCardNumber() : "Chưa cấp thẻ";
            JLabel left = new JLabel(name + "  •  " + cardNo);
            left.setFont(UITheme.FONT_REGULAR);
            left.setForeground(UITheme.TEXT_MAIN);
            boolean locked = "KHOA".equalsIgnoreCase(p.getCardStatus()) || "0".equals(p.getCardStatus());
            boolean expired = p.getExpiryDate() != null && p.getExpiryDate().isBefore(LocalDate.now());
            boolean noCard = p.getCardNumber() == null || p.getCardNumber().isBlank();
            JLabel badge = new JLabel(noCard ? "Chưa cấp" : (locked ? "Bị khóa" : (expired ? "Hết hạn" : "Hợp lệ")));
            badge.setFont(UITheme.FONT_BADGE);
            badge.setForeground(noCard || locked || expired ? UITheme.DANGER_TEXT : UITheme.SUCCESS_TEXT);
            row.add(left, BorderLayout.CENTER);
            row.add(badge, BorderLayout.EAST);
            return row;
        });
        readerCardList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                PatronDto p = readerCardList.getSelectedValue();
                if (p != null && p.getCardNumber() != null && !p.getCardNumber().isBlank()) {
                    isUpdatingReaderField = true;
                    try {
                        txtReaderCard.setText(p.getCardNumber());
                    } finally {
                        isUpdatingReaderField = false;
                    }
                    checkReaderCard();
                }
            }
        });
        JScrollPane readerListScroll = new JScrollPane(readerCardList);
        readerListScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        readerListScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        readerListScroll.setPreferredSize(new Dimension(0, 220));
        readerListScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        readerListScroll.getVerticalScrollBar().setUnitIncrement(14);
        step1.add(readerListScroll);

        JPanel step2 = new JPanel();
        step2.setOpaque(false);
        step2.setLayout(new BoxLayout(step2, BoxLayout.Y_AXIS));
        JLabel lblS2 = new JLabel("Bước 2: Chọn hình thức mượn sách");
        lblS2.setFont(UITheme.FONT_BOLD);
        lblS2.setForeground(UITheme.TEXT_MAIN);
        lblS2.setAlignmentX(Component.LEFT_ALIGNMENT);
        step2.add(lblS2);
        step2.add(Box.createVerticalStrut(10));

        btnMangVe = new JToggleButton(UiText.TOGGLE_HOME_LOAN);
        btnTaiCho = new JToggleButton(UiText.TOGGLE_ONSITE_LOAN);
        btnMangVe.setToolTipText("Mượn về nhà");
        btnTaiCho.setToolTipText("Đọc tại chỗ");
        btnMangVe.setFont(UITheme.FONT_SMALL);
        btnTaiCho.setFont(UITheme.FONT_SMALL);
        btnMangVe.setFocusPainted(false);
        btnTaiCho.setFocusPainted(false);
        btnMangVe.setMargin(new Insets(4, 4, 4, 4));
        btnTaiCho.setMargin(new Insets(4, 4, 4, 4));
        btnMangVe.putClientProperty("JComponent.roundRect", true);
        btnTaiCho.putClientProperty("JComponent.roundRect", true);
        btnMangVe.setSelected(true);

        ButtonGroup grp = new ButtonGroup();
        grp.add(btnMangVe);
        grp.add(btnTaiCho);

        btnMangVe.addActionListener(e -> updateLoanTypeToggleUI());
        btnTaiCho.addActionListener(e -> updateLoanTypeToggleUI());

        JPanel loanTypeRow = new JPanel(new GridLayout(1, 2, 8, 0));
        loanTypeRow.setOpaque(false);
        loanTypeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        loanTypeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loanTypeRow.setPreferredSize(new Dimension(320, 46));
        loanTypeRow.add(btnMangVe);
        loanTypeRow.add(btnTaiCho);
        step2.add(loanTypeRow);
        step2.add(Box.createVerticalStrut(10));

        lblLoanHint = new JLabel();
        lblLoanHint.setFont(UITheme.FONT_SMALL);
        lblLoanHint.setForeground(UITheme.TEXT_MUTED);
        lblLoanHint.setIconTextGap(6);
        lblLoanHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        updateLoanTypeToggleUI();
        step2.add(lblLoanHint);
        step2.add(Box.createVerticalStrut(14));

        JPanel summaryInfoBox = new JPanel(new GridLayout(3, 1, 0, 4));
        summaryInfoBox.setOpaque(false);
        summaryInfoBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER, 1),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        summaryInfoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        summaryInfoBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblRow1 = new JLabel("• Ngày lập phiếu: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        lblRow1.setFont(UITheme.FONT_SMALL);
        lblRow1.setForeground(UITheme.TEXT_MUTED);

        lblDueDateSummary = new JLabel("• Hạn hoàn trả: " + LocalDate.now().plusDays(14).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        lblDueDateSummary.setFont(UITheme.FONT_SMALL);
        lblDueDateSummary.setForeground(UITheme.TEXT_MUTED);

        lblReaderSummary = new JLabel("• Bạn đọc: Chưa xác thực thẻ");
        lblReaderSummary.setFont(UITheme.FONT_SMALL);
        lblReaderSummary.setForeground(UITheme.TEXT_MUTED);

        summaryInfoBox.add(lblRow1);
        summaryInfoBox.add(lblDueDateSummary);
        summaryInfoBox.add(lblReaderSummary);
        step2.add(summaryInfoBox);
        step2.add(Box.createVerticalGlue());

        JPanel step3 = new JPanel();
        step3.setOpaque(false);
        step3.setLayout(new BoxLayout(step3, BoxLayout.Y_AXIS));
        JLabel lblS3 = new JLabel("Bước 3: Nhập tên hoặc mã sách & xác nhận");
        lblS3.setFont(UITheme.FONT_BOLD);
        lblS3.setForeground(UITheme.TEXT_MAIN);
        lblS3.setAlignmentX(Component.LEFT_ALIGNMENT);
        step3.add(lblS3);
        step3.add(Box.createVerticalStrut(10));

        JPanel barcodeInputBox = new JPanel(new BorderLayout(8, 0));
        barcodeInputBox.setOpaque(false);
        barcodeInputBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        barcodeInputBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtBarcode = new JTextField();
        txtBarcode.setFont(UITheme.FONT_REGULAR);
        txtBarcode.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        txtBarcode.putClientProperty("JTextField.placeholderText", UiText.PH_SEARCH_BOOK_COPY);
        txtBarcode.addActionListener(e -> addBarcodeToCart());

        JPopupMenu barcodePopup = new JPopupMenu();
        barcodePopup.setFocusable(false);
        txtBarcode.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { triggerBarcodeSuggest(barcodePopup); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { triggerBarcodeSuggest(barcodePopup); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { triggerBarcodeSuggest(barcodePopup); }
        });
        txtBarcode.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                Timer t = new Timer(200, ev -> barcodePopup.setVisible(false));
                t.setRepeats(false);
                t.start();
            }
        });

        JButton btnAddBook = UITheme.createPillButton(" Thêm", UITheme.TINT, UITheme.ON_TINT);
        btnAddBook.setIcon(createPlusIcon(14, UITheme.ON_TINT));
        btnAddBook.setToolTipText("Thêm sách");
        btnAddBook.setFont(UITheme.FONT_SMALL);
        btnAddBook.setPreferredSize(new Dimension(90, 36));
        btnAddBook.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAddBook.addActionListener(e -> addBarcodeToCart());

        barcodeInputBox.add(txtBarcode, BorderLayout.CENTER);
        barcodeInputBox.add(btnAddBook, BorderLayout.EAST);
        step3.add(barcodeInputBox);
        step3.add(Box.createVerticalStrut(8));

        lblBarcodeNote = new JLabel("<html>Nhập tên hoặc mã sách rồi nhấn Thêm (hoặc Enter).</html>");
        lblBarcodeNote.setIcon(createInfoIcon(14, UITheme.TEXT_MUTED));
        lblBarcodeNote.setIconTextGap(6);
        lblBarcodeNote.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblBarcodeNote.setForeground(UITheme.TEXT_MUTED);
        lblBarcodeNote.setAlignmentX(Component.LEFT_ALIGNMENT);
        step3.add(lblBarcodeNote);
        step3.add(Box.createVerticalStrut(14));

        JPanel counterRow = new JPanel(new BorderLayout());
        counterRow.setOpaque(false);
        counterRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        counterRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel lblCounterTitle = new JLabel("Số lượng sách đã chọn:");
        lblCounterTitle.setFont(UITheme.FONT_SMALL);
        lblCounterTitle.setForeground(UITheme.TEXT_MUTED);
        lblCartCounter = new JLabel("0 / 3 cuốn");
        lblCartCounter.setFont(UITheme.FONT_BOLD);
        lblCartCounter.setForeground(UITheme.PRIMARY);
        counterRow.add(lblCounterTitle, BorderLayout.WEST);
        counterRow.add(lblCartCounter, BorderLayout.EAST);
        step3.add(counterRow);
        step3.add(Box.createVerticalGlue());

        wizardStepsPanel.add(step1, "STEP1");
        wizardStepsPanel.add(step2, "STEP2");
        wizardStepsPanel.add(step3, "STEP3");
        card.add(wizardStepsPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createReaderStatusCard() {
        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = (currentCard != null && currentCard.cardActive() && !currentCard.cardExpired())
                        ? UITheme.SUCCESS_BG : (currentCard != null ? UITheme.DANGER_BG : UITheme.BG_LIGHT);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                Color border = (currentCard != null && currentCard.cardActive() && !currentCard.cardExpired())
                        ? UITheme.SUCCESS_GREEN : (currentCard != null ? UITheme.DANGER_TEXT : UITheme.BORDER);
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JPanel avatarIcon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());

                if (currentCard != null && currentCard.fullName() != null && !currentCard.fullName().isBlank()) {
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
                    String initial = String.valueOf(currentCard.fullName().charAt(0)).toUpperCase();
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initial, (getWidth() - fm.stringWidth(initial)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                } else {

                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    g2.drawOval(cx - 5, cy - 9, 10, 10);
                    g2.drawArc(cx - 9, cy + 3, 18, 14, 0, 180);
                }
                g2.dispose();
            }
        };
        avatarIcon.setPreferredSize(new Dimension(36, 36));
        avatarIcon.setMaximumSize(new Dimension(36, 36));
        avatarIcon.setOpaque(false);

        JPanel infoText = new JPanel();
        infoText.setOpaque(false);
        infoText.setLayout(new BoxLayout(infoText, BoxLayout.Y_AXIS));

        lblReaderName = new JLabel("Chưa kiểm tra thẻ bạn đọc");
        lblReaderName.setFont(UITheme.FONT_BOLD);
        lblReaderName.setForeground(UITheme.TEXT_MAIN);

        lblReaderSub = new JLabel("Nhập mã thẻ rồi bấm Kiểm tra (Enter)");
        lblReaderSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblReaderSub.setForeground(UITheme.TEXT_MUTED);

        infoText.add(lblReaderName);
        infoText.add(Box.createVerticalStrut(2));
        infoText.add(lblReaderSub);

        lblReaderBadge = new JLabel(" CHỜ ");
        lblReaderBadge.setFont(UITheme.FONT_BADGE);
        lblReaderBadge.setOpaque(true);
        lblReaderBadge.setBackground(UITheme.TINT);
        lblReaderBadge.setForeground(UITheme.ON_TINT);
        lblReaderBadge.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

        card.add(avatarIcon, BorderLayout.WEST);
        card.add(infoText, BorderLayout.CENTER);
        card.add(lblReaderBadge, BorderLayout.EAST);

        return card;
    }

    private void updateLoanTypeToggleUI() {
        if (btnMangVe != null && btnTaiCho != null) {
            if (btnMangVe.isSelected()) {
                btnMangVe.setBackground(UITheme.PRIMARY);
                btnMangVe.setForeground(Color.WHITE);
                btnMangVe.setIcon(com.ximilib.presentation.util.IconFactory.createBookIcon(Color.WHITE, 14));
                btnTaiCho.setBackground(UITheme.CARD_BG);
                btnTaiCho.setForeground(UITheme.TEXT_MAIN);
                btnTaiCho.setIcon(createClockIcon(14, UITheme.TEXT_MUTED));
            } else {
                btnTaiCho.setBackground(UITheme.PRIMARY);
                btnTaiCho.setForeground(Color.WHITE);
                btnTaiCho.setIcon(createClockIcon(14, Color.WHITE));
                btnMangVe.setBackground(UITheme.CARD_BG);
                btnMangVe.setForeground(UITheme.TEXT_MAIN);
                btnMangVe.setIcon(com.ximilib.presentation.util.IconFactory.createBookIcon(UITheme.TEXT_MUTED, 14));
            }
        }
        updateLoanHint();
    }

    private void updateLoanHint() {
        boolean isMangVe = (btnMangVe == null || btnMangVe.isSelected());
        if (isMangVe) {
            String due = LocalDate.now().plusDays(14).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            lblLoanHint.setIcon(createCalendarIcon(16, UITheme.PRIMARY));
            lblLoanHint.setText(UiText.HINT_LOAN_HOME_PREFIX + due + UiText.HINT_LOAN_HOME_SUFFIX);
            if (lblDueDateSummary != null) lblDueDateSummary.setText(UiText.SUMMARY_DUE_PREFIX + due);
        } else {
            lblLoanHint.setIcon(createClockIcon(16, UITheme.PRIMARY));
            lblLoanHint.setText(UiText.HINT_LOAN_ONSITE);
            if (lblDueDateSummary != null) lblDueDateSummary.setText(UiText.SUMMARY_DUE_ONSITE);
        }
    }

    private void triggerReaderFilter() {
        if (isUpdatingReaderField) return;
        if (readerSuggestTimer != null && readerSuggestTimer.isRunning()) {
            readerSuggestTimer.stop();
        }
        readerSuggestTimer = new Timer(200, ev -> applyReaderFilter());
        readerSuggestTimer.setRepeats(false);
        readerSuggestTimer.start();
    }

    private void loadReaderCardListAsync(String query) {
        new SwingWorker<List<PatronDto>, Void>() {
            @Override
            protected List<PatronDto> doInBackground() {
                return AppContainer.getInstance().getAuthenticationService().searchPatrons(query);
            }
            @Override
            protected void done() {
                try {
                    List<PatronDto> patrons = get();
                    allLoadedReaders.clear();
                    if (patrons != null) {
                        for (PatronDto p : patrons) {
                            boolean locked = "KHOA".equalsIgnoreCase(p.getCardStatus()) || "0".equals(p.getCardStatus());
                            boolean expired = p.getExpiryDate() != null && p.getExpiryDate().isBefore(LocalDate.now());
                            boolean noCard = p.getCardNumber() == null || p.getCardNumber().isBlank();
                            if (!locked && !expired && !noCard) allLoadedReaders.add(p);
                        }
                        for (PatronDto p : patrons) {
                            if (!allLoadedReaders.contains(p)) allLoadedReaders.add(p);
                        }
                    }
                    applyReaderFilter();
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void applyReaderFilter() {
        String kw = (txtReaderCard != null) ? txtReaderCard.getText().trim().toLowerCase() : "";
        readerListModel.clear();
        for (PatronDto p : allLoadedReaders) {
            String name = p.getFullName() != null ? p.getFullName().toLowerCase() : "";
            String cardNo = p.getCardNumber() != null ? p.getCardNumber().toLowerCase() : "";
            String email = p.getEmail() != null ? p.getEmail().toLowerCase() : "";
            if (kw.isEmpty() || name.contains(kw) || cardNo.contains(kw) || email.contains(kw)) {
                readerListModel.addElement(p);
            }
        }
    }

    private JPanel createRightTableCard() {
        JPanel card = createBaseCard();
        card.setLayout(new BorderLayout(0, 14));

        JPanel topHeader = new JPanel();
        topHeader.setLayout(new BoxLayout(topHeader, BoxLayout.X_AXIS));
        topHeader.setOpaque(false);

        JLabel lblCartTitle = new JLabel("Sách Chuẩn Bị Mượn");
        lblCartTitle.setFont(UITheme.FONT_TITLE);
        lblCartTitle.setForeground(UITheme.TEXT_MAIN);
        lblCartTitle.setAlignmentY(Component.CENTER_ALIGNMENT);

        lblCartCountBadge = new JLabel(" 0 cuốn ");
        lblCartCountBadge.setFont(UITheme.FONT_BADGE);
        lblCartCountBadge.setOpaque(true);
        lblCartCountBadge.setBackground(UITheme.TINT);
        lblCartCountBadge.setForeground(UITheme.ON_TINT);
        lblCartCountBadge.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        lblCartCountBadge.setAlignmentY(Component.CENTER_ALIGNMENT);

        btnRemoveSelected = UITheme.createPillButton("Xóa cuốn", UITheme.DANGER_BG, UITheme.DANGER_TEXT);
        btnRemoveSelected.setIcon(createTrashIcon(14, UITheme.DANGER_TEXT));
        btnRemoveSelected.setToolTipText("Xóa sách đã chọn");
        btnRemoveSelected.setFont(UITheme.FONT_SMALL);
        btnRemoveSelected.setVisible(false);
        btnRemoveSelected.setEnabled(false);
        btnRemoveSelected.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRemoveSelected.setAlignmentY(Component.CENTER_ALIGNMENT);
        btnRemoveSelected.addActionListener(e -> removeSelectedBook());

        btnClearAll = UITheme.createPillButton("Xóa tất cả", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnClearAll.setIcon(createRefreshIcon(14, UITheme.TEXT_MAIN));
        btnClearAll.setToolTipText("Xóa tất cả");
        btnClearAll.setFont(UITheme.FONT_SMALL);
        btnClearAll.setVisible(false);
        btnClearAll.setEnabled(false);
        btnClearAll.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClearAll.setAlignmentY(Component.CENTER_ALIGNMENT);
        btnClearAll.addActionListener(e -> clearCart());

        topHeader.add(lblCartTitle);
        topHeader.add(Box.createHorizontalStrut(8));
        topHeader.add(lblCartCountBadge);
        topHeader.add(Box.createHorizontalGlue());
        topHeader.add(btnRemoveSelected);
        topHeader.add(Box.createHorizontalStrut(6));
        topHeader.add(btnClearAll);

        card.add(topHeader, BorderLayout.NORTH);

        rightCardLayout = new CardLayout();
        rightCenterPanel = new JPanel(rightCardLayout);
        rightCenterPanel.setOpaque(false);

        JPanel emptyPanel = createEmptyStatePanel();

        String[] cols = {"STT", "Mã cuốn sách", "Tên đầu sách", "Vị trí kệ sách", "Tình trạng"};
        cartTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        cartTable = new JTable(cartTableModel);
        cartTable.setRowHeight(40);
        cartTable.setShowHorizontalLines(true);
        cartTable.setShowVerticalLines(false);
        cartTable.setGridColor(UITheme.BORDER);
        cartTable.setFont(UITheme.FONT_REGULAR);
        cartTable.setSelectionBackground(UITheme.TINT);
        cartTable.setSelectionForeground(UITheme.TEXT_MAIN);
        cartTable.getTableHeader().setFont(UITheme.FONT_BOLD);
        cartTable.getTableHeader().setBackground(UITheme.PRIMARY_TINT);
        cartTable.getTableHeader().setForeground(UITheme.ON_TINT);
        cartTable.getTableHeader().setPreferredSize(new Dimension(0, 36));

        cartTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        cartTable.getColumnModel().getColumn(0).setMaxWidth(60);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        cartTable.getColumnModel().getColumn(1).setMaxWidth(150);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(260);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        cartTable.getColumnModel().getColumn(4).setPreferredWidth(110);

        DefaultTableCellRenderer stripedCenter = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                c.setBackground(UITheme.getStripedRowBg(isSelected, row));
                setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        };
        cartTable.getColumnModel().getColumn(0).setCellRenderer(stripedCenter);
        cartTable.getColumnModel().getColumn(1).setCellRenderer(stripedCenter);
        cartTable.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                c.setBackground(UITheme.getStripedRowBg(isSelected, row));
                return c;
            }
        });
        cartTable.getColumnModel().getColumn(3).setCellRenderer(stripedCenter);

        cartTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                lbl.setBackground(UITheme.getStripedRowBg(isSelected, row));
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(UITheme.FONT_SMALL);
                lbl.setForeground(UITheme.SUCCESS_TEXT);
                String valStr = (value != null) ? value.toString() : "● Khả dụng";
                lbl.setText(valStr.startsWith("●") ? valStr : "● " + valStr);
                return lbl;
            }
        });

        cartTable.getSelectionModel().addListSelectionListener(e -> {
            boolean hasSelection = cartTable.getSelectedRow() >= 0;
            btnRemoveSelected.setEnabled(hasSelection);
        });

        cartTable.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    removeSelectedBook();
                }
            }
        });

        JScrollPane scrollTable = new JScrollPane(cartTable);
        scrollTable.setBorder(BorderFactory.createMatteBorder(1, 1, 1, 1, UITheme.BORDER));
        scrollTable.getViewport().setBackground(Color.WHITE);

        rightCenterPanel.add(emptyPanel, "EMPTY");
        rightCenterPanel.add(scrollTable, "TABLE");
        rightCardLayout.show(rightCenterPanel, "EMPTY");

        card.add(rightCenterPanel, BorderLayout.CENTER);

        JPanel bottomFooter = new JPanel(new BorderLayout());
        bottomFooter.setOpaque(false);
        bottomFooter.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
            BorderFactory.createEmptyBorder(8, 2, 0, 2)
        ));

        JLabel lblRule = new JLabel("Lưu ý: Độc giả mượn về nhà tối đa 3 cuốn sách và không có khoản phạt chưa hoàn tất.");
        lblRule.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblRule.setForeground(UITheme.TEXT_MUTED);
        bottomFooter.add(lblRule, BorderLayout.WEST);

        card.add(bottomFooter, BorderLayout.SOUTH);

        return card;
    }

    private JPanel createEmptyStatePanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.BG_LIGHT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UITheme.BORDER);
                g2.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{4, 4}, 0));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));

        JPanel iconVector = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.TINT);
                g2.fillOval(getWidth() / 2 - 28, getHeight() / 2 - 28, 56, 56);

                g2.setColor(UITheme.PRIMARY);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;

                g2.drawLine(cx, cy - 8, cx, cy + 10);

                java.awt.geom.Path2D leftPage = new java.awt.geom.Path2D.Double();
                leftPage.moveTo(cx, cy - 8);
                leftPage.quadTo(cx - 8, cy - 12, cx - 18, cy - 9);
                leftPage.lineTo(cx - 18, cy + 9);
                leftPage.quadTo(cx - 8, cy + 6, cx, cy + 10);
                g2.draw(leftPage);

                java.awt.geom.Path2D rightPage = new java.awt.geom.Path2D.Double();
                rightPage.moveTo(cx, cy - 8);
                rightPage.quadTo(cx + 8, cy - 12, cx + 18, cy - 9);
                rightPage.lineTo(cx + 18, cy + 9);
                rightPage.quadTo(cx + 8, cy + 6, cx, cy + 10);
                g2.draw(rightPage);

                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cx + 4, cy - 3, cx + 14, cy - 4);
                g2.drawLine(cx + 4, cy + 1, cx + 14, cy);
                g2.drawLine(cx + 4, cy + 5, cx + 12, cy + 4);

                g2.drawLine(cx - 14, cy - 4, cx - 4, cy - 3);
                g2.drawLine(cx - 14, cy, cx - 4, cy + 1);
                g2.drawLine(cx - 12, cy + 4, cx - 4, cy + 5);

                g2.dispose();
            }
        };
        iconVector.setPreferredSize(new Dimension(64, 64));
        iconVector.setMaximumSize(new Dimension(64, 64));
        iconVector.setOpaque(false);
        iconVector.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEmptyTitle = new JLabel("Chưa có cuốn sách nào trong danh sách mượn");
        lblEmptyTitle.setFont(UITheme.FONT_TITLE);
        lblEmptyTitle.setForeground(UITheme.TEXT_MAIN);
        lblEmptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEmptySub = new JLabel("Nhập tên hoặc mã sách ở Bước 3 bên trái rồi nhấn Enter để thêm vào phiếu");
        lblEmptySub.setFont(UITheme.FONT_SMALL);
        lblEmptySub.setForeground(UITheme.TEXT_MUTED);
        lblEmptySub.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(Box.createVerticalGlue());
        panel.add(iconVector);
        panel.add(Box.createVerticalStrut(12));
        panel.add(lblEmptyTitle);
        panel.add(Box.createVerticalStrut(6));
        panel.add(lblEmptySub);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private JPanel createBaseCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(UITheme.BORDER);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        return card;
    }

    private JPanel createStepHeader(int step, String title) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JLabel badge = createStepBadge(step);
        if (step == 1) step1Badge = badge;
        else if (step == 2) step2Badge = badge;
        else if (step == 3) step3Badge = badge;

        JLabel text = new JLabel(title);
        text.setFont(new Font("Segoe UI", Font.BOLD, 11));
        text.setForeground(UITheme.PRIMARY);

        p.setCursor(new Cursor(Cursor.HAND_CURSOR));
        p.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (step < currentStep) goToStep(step);
            }
        });
        p.add(badge);
        p.add(text);
        return p;
    }

    private void updateSequenceMap() {
        updateStepBadge(step1Badge, currentStep > 1 ? 2 : 1);
        updateStepBadge(step2Badge, currentStep > 2 ? 2 : (currentStep == 2 ? 1 : 0));
        updateStepBadge(step3Badge, currentStep == 3 ? (!cartBarcodes.isEmpty() ? 2 : 1) : 0);
        if (btnNext != null) {
            boolean readerOk = (currentCard != null && currentCard.cardActive() && !currentCard.cardExpired());
            btnNext.setEnabled(currentStep != 1 || readerOk);
        }
    }

    private void goToStep(int step) {
        currentStep = step;
        if (wizardCardLayout != null && wizardStepsPanel != null) {
            wizardCardLayout.show(wizardStepsPanel, "STEP" + step);
        }
        if (btnBack != null) btnBack.setVisible(step > 1);
        if (btnNext != null) btnNext.setVisible(step < 3);
        if (btnConfirm != null) btnConfirm.setVisible(step == 3);
        if (mainSplit != null && leftFormCard != null && rightCartCard != null) {
            mainSplit.removeAll();
            if (step == 3) {
                leftFormCard.setPreferredSize(new Dimension(396, 0));
                mainSplit.add(leftFormCard, BorderLayout.WEST);
                rightCartCard.setVisible(true);
                mainSplit.add(rightCartCard, BorderLayout.CENTER);
            } else {
                leftFormCard.setPreferredSize(null);
                mainSplit.add(leftFormCard, BorderLayout.CENTER);
                rightCartCard.setVisible(false);
            }
            mainSplit.revalidate();
            mainSplit.repaint();
        }
        UITheme.setFieldError(null, lblInlineError, null);
        updateSequenceMap();
    }

    private void handleNextStep() {
        if (currentStep == 1) {
            if (currentCard == null) {
                UITheme.setFieldError(txtReaderCard, lblInlineError, "Vui lòng kiểm tra thẻ bạn đọc trước khi tiếp tục.");
                txtReaderCard.requestFocusInWindow();
                return;
            }
            if (!currentCard.cardActive()) {
                UITheme.setFieldError(txtReaderCard, lblInlineError, "Thẻ bạn đọc đang bị khóa.");
                return;
            }
            if (currentCard.cardExpired()) {
                UITheme.setFieldError(txtReaderCard, lblInlineError, "Thẻ bạn đọc đã hết hạn.");
                return;
            }
            goToStep(2);
        } else if (currentStep == 2) {
            goToStep(3);
            if (txtBarcode != null) txtBarcode.requestFocusInWindow();
        }
    }

    private void triggerBarcodeSuggest(JPopupMenu popup) {
        if (barcodeSuggestTimer != null && barcodeSuggestTimer.isRunning()) {
            barcodeSuggestTimer.stop();
        }
        barcodeSuggestTimer = new Timer(250, ev -> executeBarcodeSuggest(popup));
        barcodeSuggestTimer.setRepeats(false);
        barcodeSuggestTimer.start();
    }

    private void executeBarcodeSuggest(JPopupMenu popup) {
        String query = txtBarcode.getText().trim();
        if (query.length() < 2 || bookCatalogService == null) {
            popup.setVisible(false);
            return;
        }
        SwingWorker<PagedResult<BookSummaryDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected PagedResult<BookSummaryDto> doInBackground() {
                return bookCatalogService.searchBooks(
                    new BookSearchCriteria(query, null, BookSearchCriteria.AvailabilityFilter.AVAILABLE_ONLY),
                    1,
                    8
                );
            }

            @Override
            protected void done() {
                try {
                    PagedResult<BookSummaryDto> res = get();
                    popup.removeAll();
                    if (res != null && res.getItems() != null && !res.getItems().isEmpty() && txtBarcode.isFocusOwner()) {
                        for (BookSummaryDto b : res.getItems()) {
                            JMenuItem item = new JMenuItem(b.getTitle() + " (" + b.getAvailableCopies() + " khả dụng)");
                            item.setFont(UITheme.FONT_REGULAR);
                            item.addMouseListener(new java.awt.event.MouseAdapter() {
                                @Override
                                public void mousePressed(java.awt.event.MouseEvent e) {
                                    txtBarcode.setText(b.getTitle());
                                    popup.setVisible(false);
                                    addBarcodeToCart();
                                }
                            });
                            popup.add(item);
                        }
                        popup.show(txtBarcode, 0, txtBarcode.getHeight());
                    } else {
                        popup.setVisible(false);
                    }
                } catch (Exception ignored) {}
            }
        };
        worker.execute();
    }

    private Icon createCalendarIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(x + 1, y + 2, size - 3, size - 4, 3, 3);
                g2.drawLine(x + 1, y + 6, x + size - 2, y + 6);
                g2.drawLine(x + 4, y, x + 4, y + 3);
                g2.drawLine(x + size - 5, y, x + size - 5, y + 3);
                g2.fillRect(x + 4, y + 8, 2, 2);
                g2.fillRect(x + 8, y + 8, 2, 2);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createClockIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 1, y + 1, size - 2, size - 2);
                int cx = x + size / 2;
                int cy = y + size / 2;
                g2.drawLine(cx, cy, cx, cy - 4);
                g2.drawLine(cx, cy, cx + 4, cy);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createInfoIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawOval(x + 1, y + 1, size - 2, size - 2);
                g2.fillOval(x + size / 2 - 1, y + 3, 2, 2);
                g2.drawLine(x + size / 2, y + 6, x + size / 2, y + size - 4);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createSearchIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 1, y + 1, size - 6, size - 6);
                g2.drawLine(x + size - 5, y + size - 5, x + size - 1, y + size - 1);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createPlusIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int midX = x + size / 2;
                int midY = y + size / 2;
                g2.drawLine(midX, y + 3, midX, y + size - 3);
                g2.drawLine(x + 3, midY, x + size - 3, midY);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createCheckIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 2, y + size / 2, x + size / 2 - 1, y + size - 4);
                g2.drawLine(x + size / 2 - 1, y + size - 4, x + size - 2, y + 3);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createRefreshIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                g2.drawArc(x + 3, y + 3, 10, 10, 40, 290);

                java.awt.geom.Path2D arrow = new java.awt.geom.Path2D.Double();
                arrow.moveTo(x + 13, y + 2);
                arrow.lineTo(x + 13, y + 5);
                arrow.lineTo(x + 10, y + 5);
                g2.draw(arrow);

                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private Icon createTrashIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 2, y + 4, x + size - 2, y + 4);
                g2.drawLine(x + size / 2 - 2, y + 2, x + size / 2 + 2, y + 2);
                g2.drawRoundRect(x + 3, y + 4, size - 6, size - 6, 2, 2);
                g2.drawLine(x + size / 2 - 2, y + 6, x + size / 2 - 2, y + size - 4);
                g2.drawLine(x + size / 2 + 2, y + 6, x + size / 2 + 2, y + size - 4);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private void checkReaderCard() {
        String idOrCard = txtReaderCard.getText().trim();
        if (idOrCard.isEmpty()) {
            UiModalHelper.showToastWarning(this, "Vui lòng nhập mã thẻ hoặc số CCCD của bạn đọc!");
            return;
        }

        UserCardInfo info = circulationService.getCardInfo(idOrCard);
        if (info == null) {
            currentCard = null;
            lblReaderName.setText("Không tìm thấy bạn đọc này!");
            lblReaderName.setForeground(UITheme.DANGER_TEXT);
            lblReaderSub.setText("Kiểm tra lại mã thẻ '" + idOrCard + "' trong hệ thống.");
            lblReaderBadge.setIcon(null);
            lblReaderBadge.setText(" KHÔNG TÌM THẤY ");
            lblReaderBadge.setBackground(UITheme.DANGER_BG);
            lblReaderBadge.setForeground(UITheme.DANGER_TEXT);
            lblReaderSummary.setText("• Bạn đọc: Không tìm thấy");
            pnlReaderCard.repaint();
            UiModalHelper.showToastError(this, "Không tìm thấy bạn đọc với mã: " + idOrCard);
            return;
        }

        currentCard = info;
        lblReaderName.setText(info.fullName());
        lblReaderName.setForeground(UITheme.TEXT_MAIN);
        lblReaderSub.setText("Số thẻ: " + info.cardNumber());
        lblReaderSummary.setText("• Bạn đọc: " + info.fullName() + " (" + info.cardNumber() + ")");

        if (!info.cardActive()) {
            lblReaderBadge.setIcon(null);
            lblReaderBadge.setText(" ĐANG KHÓA ");
            lblReaderBadge.setBackground(UITheme.DANGER_BG);
            lblReaderBadge.setForeground(UITheme.DANGER_TEXT);
            UiModalHelper.showToastWarning(this, "Thẻ của bạn đọc " + info.fullName() + " đang bị khóa!");
        } else if (info.cardExpired()) {
            lblReaderBadge.setIcon(null);
            lblReaderBadge.setText(" HẾT HẠN ");
            lblReaderBadge.setBackground(UITheme.WARNING_BG);
            lblReaderBadge.setForeground(UITheme.WARNING_TEXT);
            UiModalHelper.showToastWarning(this, "Thẻ thư viện của bạn đọc đã hết hạn sử dụng!");
        } else {
            lblReaderBadge.setIcon(createCheckIcon(12, UITheme.SUCCESS_TEXT));
            lblReaderBadge.setIconTextGap(4);
            lblReaderBadge.setText("HỢP LỆ ");
            lblReaderBadge.setBackground(UITheme.SUCCESS_BG);
            lblReaderBadge.setForeground(UITheme.SUCCESS_TEXT);
            UITheme.setFieldError(txtReaderCard, lblInlineError, null);
            UiModalHelper.showToastSuccess(this, "Xác nhận thẻ bạn đọc: " + info.fullName());
            txtBarcode.requestFocusInWindow();
        }
        pnlReaderCard.repaint();
        updateSequenceMap();
    }

    private void addBarcodeToCart() {
        String input = txtBarcode.getText().trim();
        if (input.isEmpty()) return;

        boolean isMangVe = (btnMangVe == null || btnMangVe.isSelected());
        if (isMangVe && cartBarcodes.size() >= 3) {
            UiModalHelper.showToastWarning(this, UiText.MSG_MAX_3_HOME_BOOKS);
            txtBarcode.setText("");
            return;
        }

        BookCopyInfo copy = circulationService.getCopyInfo(input);
        if (copy == null && bookCatalogService != null) {
            PagedResult<BookSummaryDto> result = bookCatalogService.searchBooks(
                new BookSearchCriteria(input, null, BookSearchCriteria.AvailabilityFilter.AVAILABLE_ONLY),
                1,
                5
            );
            if (result != null && result.getItems() != null) {
                for (BookSummaryDto b : result.getItems()) {
                    if (b.getAvailableCopies() > 0) {
                        List<BookCopyInfo> copies = circulationService.getAvailableCopies(b.getBookId());
                        if (copies != null) {
                            for (BookCopyInfo cp : copies) {
                                if (!cartBarcodes.contains(cp.copyId()) && "KHA_DUNG".equalsIgnoreCase(cp.status())) {
                                    copy = cp;
                                    break;
                                }
                            }
                        }
                    }
                    if (copy != null) break;
                }
            }
        }

        if (copy == null) {
            UiModalHelper.showToastError(this, UiText.ERR_COPY_OR_TITLE_NOT_FOUND + input);
            return;
        }

        if (cartBarcodes.contains(copy.copyId())) {
            UiModalHelper.showToastWarning(this, "Cuốn sách '" + copy.copyId() + "' (" + copy.bookTitle() + ") đã có trong danh sách mượn!");
            txtBarcode.setText("");
            return;
        }

        if (!"KHA_DUNG".equalsIgnoreCase(copy.status())) {
            UiModalHelper.showToastWarning(this, "Cuốn sách đang ở trạng thái: " + copy.status() + ", không thể cho mượn!");
            return;
        }

        cartBarcodes.add(copy.copyId());
        int stt = cartBarcodes.size();
        cartTableModel.addRow(new Object[]{
            stt,
            copy.copyId(),
            copy.bookTitle(),
            (copy.shelfLocation() != null ? copy.shelfLocation() : "Chưa xếp kệ"),
            copy.status()
        });
        txtBarcode.setText("");

        updateCartViewState();
        UiModalHelper.showToastSuccess(this, "Đã thêm: " + copy.bookTitle());
        txtBarcode.requestFocusInWindow();
    }

    private void removeSelectedBook() {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= cartBarcodes.size()) return;

        cartBarcodes.remove(row);
        cartTableModel.removeRow(row);

        for (int i = 0; i < cartTableModel.getRowCount(); i++) {
            cartTableModel.setValueAt(i + 1, i, 0);
        }

        updateCartViewState();
    }

    private void clearCart() {
        if (cartBarcodes.isEmpty()) return;
        cartBarcodes.clear();
        cartTableModel.setRowCount(0);
        updateCartViewState();
    }

    private void updateCartViewState() {
        int count = cartBarcodes.size();
        lblCartCountBadge.setText(" " + count + " cuốn ");
        lblCartCounter.setText(count + " / 3 cuốn");

        boolean hasItems = count > 0;
        btnRemoveSelected.setVisible(hasItems);
        btnClearAll.setVisible(hasItems);
        btnRemoveSelected.setEnabled(hasItems && cartTable.getSelectedRow() >= 0);
        btnClearAll.setEnabled(hasItems);

        if (hasItems) {
            rightCardLayout.show(rightCenterPanel, "TABLE");
            UITheme.setFieldError(txtBarcode, lblInlineError, null);
        } else {
            rightCardLayout.show(rightCenterPanel, "EMPTY");
        }
        updateSequenceMap();
    }

    public void loadPendingOnlineTicket(String ticketId) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            return;
        }
        SwingWorker<BorrowTicketDto, Void> worker = new SwingWorker<>() {
            @Override
            protected BorrowTicketDto doInBackground() {
                List<BorrowTicketDto> list = circulationService.getAllLoans(ticketId.trim(), null);
                if (list != null && !list.isEmpty()) {
                    return list.get(0);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    BorrowTicketDto ticket = get();
                    if (ticket == null) {
                        UiModalHelper.showToastError(CirculationDeskView.this, "Không tìm thấy phiếu mượn: " + ticketId);
                        return;
                    }
                    populatePendingTicketData(ticket);
                } catch (Exception ex) {
                    UiModalHelper.showToastError(CirculationDeskView.this, "Lỗi nạp phiếu mượn: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void populatePendingTicketData(BorrowTicketDto ticket) {
        resetForm();
        activePendingTicketId = ticket.getTicketId();
        if (ticket.getCardNumber() != null && !ticket.getCardNumber().isBlank()) {
            txtReaderCard.setText(ticket.getCardNumber());
        } else if (ticket.getUserId() != null) {
            txtReaderCard.setText(ticket.getUserId());
        }
        checkReaderCard();

        if (ticket.getLoanType() == LoanType.VE_NHA) {
            if (btnMangVe != null) btnMangVe.setSelected(true);
            if (btnTaiCho != null) btnTaiCho.setSelected(false);
        } else {
            if (btnTaiCho != null) btnTaiCho.setSelected(true);
            if (btnMangVe != null) btnMangVe.setSelected(false);
        }
        updateLoanTypeToggleUI();

        String copyBarcodes = ticket.getCopyBarcode();
        if (copyBarcodes != null && !copyBarcodes.isBlank()) {
            String[] barcodes = copyBarcodes.split("[;,]");
            for (String rawBc : barcodes) {
                String bc = rawBc.trim();
                if (!bc.isEmpty()) {
                    BookCopyInfo copy = circulationService.getCopyInfo(bc);
                    if (copy != null) {
                        cartBarcodes.add(copy.copyId());
                        int stt = cartBarcodes.size();
                        cartTableModel.addRow(new Object[]{
                            stt,
                            copy.copyId(),
                            copy.bookTitle(),
                            (copy.shelfLocation() != null ? copy.shelfLocation() : "Chưa xếp kệ"),
                            "● Đã đặt trước"
                        });
                    }
                }
            }
        }

        updateCartViewState();
        if (btnConfirm != null) {
            btnConfirm.setText("GIAO SÁCH");
        }
        goToStep(3);
        UiModalHelper.showToastInfo(this, "Đã nạp phiếu chờ nhận: " + ticket.getTicketId());
    }

    private void resetForm() {
        activePendingTicketId = null;
        if (btnConfirm != null) {
            btnConfirm.setEnabled(true);
            btnConfirm.setText("XÁC NHẬN");
        }
        UITheme.setFieldError(txtReaderCard, lblInlineError, null);
        UITheme.setFieldError(txtBarcode, null, null);
        currentCard = null;
        txtReaderCard.setText("");
        txtBarcode.setText("");
        lblReaderName.setText("Chưa kiểm tra thẻ bạn đọc");
        lblReaderName.setForeground(UITheme.TEXT_MAIN);
        lblReaderSub.setText("Nhập mã thẻ rồi bấm Kiểm tra (Enter)");
        lblReaderBadge.setIcon(null);
        lblReaderBadge.setText(" CHỜ ");
        lblReaderBadge.setBackground(UITheme.TINT);
        lblReaderBadge.setForeground(UITheme.ON_TINT);
        lblReaderSummary.setText("• Bạn đọc: Chưa xác thực thẻ");
        pnlReaderCard.repaint();

        clearCart();
        goToStep(1);
    }

    private void handleConfirmLoan() {
        UITheme.setFieldError(txtReaderCard, lblInlineError, null);
        UITheme.setFieldError(txtBarcode, null, null);
        if (currentCard == null) {
            UITheme.setFieldError(txtReaderCard, lblInlineError, "Vui lòng kiểm tra thẻ bạn đọc trước khi cho mượn.");
            txtReaderCard.requestFocusInWindow();
            return;
        }

        if (!currentCard.cardActive()) {
            UITheme.setFieldError(txtReaderCard, lblInlineError, "Thẻ bạn đọc đang bị khóa, không thể lập phiếu mượn.");
            return;
        }

        if (currentCard.cardExpired()) {
            UITheme.setFieldError(txtReaderCard, lblInlineError, "Thẻ bạn đọc đã hết hạn, vui lòng gia hạn thẻ trước.");
            return;
        }

        if (cartBarcodes.isEmpty()) {
            UITheme.setFieldError(txtBarcode, lblInlineError, "Vui lòng thêm ít nhất 1 cuốn sách vào danh sách mượn.");
            txtBarcode.requestFocusInWindow();
            return;
        }

        showConfirmLoanModal();
    }

    private void showConfirmLoanModal() {
        LoanType lt = (btnMangVe != null && btnMangVe.isSelected()) ? LoanType.VE_NHA : LoanType.TAI_CHO;
        String loanTypeText = (lt == LoanType.VE_NHA) ? "Mượn mang về nhà (14 ngày)" : "Đọc tại chỗ (trong ngày)";
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String borrowDate = LocalDate.now().format(dtf);
        String dueDate = (lt == LoanType.VE_NHA) ? LocalDate.now().plusDays(14).format(dtf) : (borrowDate + " (17:00)");

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setPreferredSize(new Dimension(520, 355));
        body.setOpaque(false);

        JPanel info = new JPanel(new GridLayout(4, 2, 8, 6));
        info.setOpaque(false);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        info.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        info.add(new JLabel("Bạn đọc:"));
        JLabel vName = new JLabel(currentCard.fullName());
        vName.setFont(UITheme.FONT_BOLD);
        info.add(vName);
        info.add(new JLabel("Mã thẻ:"));
        JLabel vCard = new JLabel(currentCard.cardNumber());
        vCard.setFont(UITheme.FONT_BOLD);
        vCard.setForeground(UITheme.PRIMARY);
        info.add(vCard);
        info.add(new JLabel("Hình thức mượn:"));
        info.add(new JLabel(loanTypeText));
        info.add(new JLabel("Ngày lập / Hạn trả:"));
        info.add(new JLabel(borrowDate + "  →  " + dueDate));
        body.add(info);
        body.add(Box.createVerticalStrut(12));

        JLabel lblBooks = new JLabel("Danh sách sách (" + cartTableModel.getRowCount() + " cuốn):");
        lblBooks.setFont(UITheme.FONT_BOLD);
        lblBooks.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblBooks);
        body.add(Box.createVerticalStrut(6));

        DefaultTableModel summaryModel = new DefaultTableModel(new String[]{"STT", "Mã cuốn", "Tên đầu sách", "Vị trí kệ"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (int r = 0; r < cartTableModel.getRowCount(); r++) {
            summaryModel.addRow(new Object[]{
                cartTableModel.getValueAt(r, 0),
                cartTableModel.getValueAt(r, 1),
                cartTableModel.getValueAt(r, 2),
                cartTableModel.getValueAt(r, 3)
            });
        }
        JTable summaryTable = new JTable(summaryModel);
        summaryTable.setRowHeight(30);
        summaryTable.setFont(UITheme.FONT_SMALL);
        summaryTable.getTableHeader().setBackground(UITheme.TINT);
        summaryTable.getTableHeader().setFont(UITheme.FONT_BADGE);
        summaryTable.getColumnModel().getColumn(0).setPreferredWidth(42);
        summaryTable.getColumnModel().getColumn(1).setPreferredWidth(95);
        summaryTable.getColumnModel().getColumn(2).setPreferredWidth(230);
        summaryTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        JScrollPane sp = new JScrollPane(summaryTable);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        sp.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        body.add(sp);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setPreferredSize(new Dimension(520, 46));
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JButton btnCancelModal = UITheme.createPillButton("Hủy", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnCancelModal.setFont(UITheme.FONT_SMALL);
        btnCancelModal.setPreferredSize(new Dimension(96, 36));
        btnCancelModal.addActionListener(e -> UiModalHelper.closeModal("CONFIRM_LOAN_MODAL"));

        final String pendingId = activePendingTicketId;
        String okLabel = (pendingId != null && !pendingId.isBlank()) ? "Giao sách" : "Xác nhận";
        JButton btnOkModal = UITheme.createPillButton(okLabel, UITheme.PRIMARY, Color.WHITE);
        btnOkModal.setFont(UITheme.FONT_BOLD);
        btnOkModal.setPreferredSize(new Dimension(126, 36));
        btnOkModal.addActionListener(e -> {
            UiModalHelper.closeModal("CONFIRM_LOAN_MODAL");
            if (pendingId != null && !pendingId.isBlank()) {
                deliverPendingTicketAsync(pendingId);
            } else {
                createNewLoanTicketAsync();
            }
        });

        footer.add(btnCancelModal);
        footer.add(btnOkModal);
        body.add(Box.createVerticalStrut(12));
        body.add(footer);
        body.add(Box.createVerticalStrut(4));

        String modalTitle = (pendingId != null && !pendingId.isBlank())
            ? ("Xác Nhận Giao Sách • Phiếu " + pendingId)
            : "Xác Nhận Thông Tin Phiếu Mượn";

        UiModalHelper.showCustomModal(
            this,
            "CONFIRM_LOAN_MODAL",
            modalTitle,
            body,
            raven.modal.component.SimpleModalBorder.DEFAULT_OPTION,
            (controller, action) -> {
                if (action == raven.modal.component.SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private String toStaffErrorMessage(String raw) {
        if (raw == null || raw.isBlank()) return "Đã xảy ra lỗi khi lập phiếu.";
        return raw.replace("Bạn đã đạt", "Độc giả đã đạt")
            .replace("Bạn đang", "Độc giả đang")
            .replace("bạn đang", "độc giả đang");
    }

    private void deliverPendingTicketAsync(String pendingId) {
        btnConfirm.setEnabled(false);
        btnConfirm.setText(" Đang xử lý...");
        SwingWorker<BorrowTicketDto, Void> worker = new SwingWorker<>() {
            @Override
            protected BorrowTicketDto doInBackground() {
                return circulationService.deliverPendingLoan(pendingId);
            }

            @Override
            protected void done() {
                btnConfirm.setEnabled(true);
                try {
                    BorrowTicketDto ticket = get();
                    SwingUtilities.invokeLater(() -> {
                        UiModalHelper.showToastSuccess(CirculationDeskView.this, "Giao sách thành công! Đã kích hoạt phiếu: " + ticket.getTicketId());
                        resetForm();
                    });
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    SwingUtilities.invokeLater(() -> {
                        btnConfirm.setText("GIAO SÁCH");
                        UITheme.setFieldError(null, lblInlineError, toStaffErrorMessage(cause.getMessage()));
                    });
                }
            }
        };
        worker.execute();
    }

    private void createNewLoanTicketAsync() {
        LoanType lt = (btnMangVe != null && btnMangVe.isSelected()) ? LoanType.VE_NHA : LoanType.TAI_CHO;
        btnConfirm.setEnabled(false);
        btnConfirm.setText(" Đang xử lý...");

        SwingWorker<BorrowTicketDto, Void> worker = new SwingWorker<>() {
            @Override
            protected BorrowTicketDto doInBackground() {
                return circulationService.createLoan(currentCard.cardNumber(), cartBarcodes, lt, "Mượn tại bàn lưu hành");
            }

            @Override
            protected void done() {
                btnConfirm.setEnabled(true);
                try {
                    BorrowTicketDto ticket = get();
                    SwingUtilities.invokeLater(() -> {
                        UiModalHelper.showToastSuccess(CirculationDeskView.this, "Lập phiếu mượn thành công! Mã phiếu: " + ticket.getTicketId());
                        resetForm();
                    });
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    SwingUtilities.invokeLater(() -> {
                        btnConfirm.setText("XÁC NHẬN");
                        UITheme.setFieldError(null, lblInlineError, toStaffErrorMessage(cause.getMessage()));
                    });
                }
            }
        };
        worker.execute();
    }
}
