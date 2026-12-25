package com.ximilib.presentation.view;

import com.ximilib.application.dto.BorrowTicketDto;
import com.ximilib.application.dto.CompensationResultDto;
import com.ximilib.application.dto.PatronDto;
import com.ximilib.application.dto.ReturnResultDto;
import com.ximilib.application.service.AuthenticationService;
import com.ximilib.application.service.CirculationService;
import com.ximilib.domain.event.BookStockChangedEvent;
import com.ximilib.domain.event.DomainEventPublisher;
import com.ximilib.domain.repository.CirculationRepository.BorrowDetailInfo;
import com.ximilib.presentation.component.VietQrModalPanel;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiText;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.util.UiModalHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReturnAndCompensationView extends BaseViewPanel {

    private final CirculationService circulationService;
    private final AuthenticationService authService;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private JTextField txtBorrower;
    private JLabel lblSelectedBorrower;
    private PatronDto selectedPatron;

    private JComboBox<String> cmbBorrowedBooks;
    private final List<BorrowTicketDto> currentActiveLoans = new ArrayList<>();
    private final DefaultListModel<CopyLoanOption> copyListModel = new DefaultListModel<>();
    private final java.util.Set<String> selectedCopyBarcodes = new java.util.LinkedHashSet<>();
    private final java.util.Map<String, String> copyConditions = new java.util.LinkedHashMap<>();
    private JPanel perBookConditionPanel;
    private JList<CopyLoanOption> copyCheckList;
    private JTextField txtBarcode;

    private JRadioButton radNormal;
    private JRadioButton radDamaged;
    private JRadioButton radLost;

    private JLabel lblBookTitle;
    private JLabel lblCopyBarcode;
    private JLabel lblTicketId;
    private JLabel lblDueDate;
    private JLabel lblOverdueStatus;

    private JPanel financeCard;
    private JLabel lblFineDetail;
    private JLabel lblTotalAmount;
    private JLabel lblCleanReturnNotice;
    private JLabel lblInlineError;
    private JLabel step1Badge;
    private JLabel step2Badge;
    private JLabel step3Badge;
    private CardLayout wizardCardLayout;
    private JPanel wizardStepsPanel;
    private int currentStep = 1;
    private JButton btnBack;
    private JButton btnNext;
    private JButton btnExecute;
    private boolean isUpdatingBorrowerField = false;

    private BorrowDetailInfo currentDetail;
    private BigDecimal currentTotalFee = BigDecimal.ZERO;
    private JPanel mainSplit;
    private JPanel leftWorkflowCard;
    private JPanel rightDetailsCard;
    private final DefaultListModel<PatronDto> borrowerListModel = new DefaultListModel<>();
    private final List<PatronDto> allLoadedBorrowers = new ArrayList<>();
    private final java.util.Map<String, Integer> activeLoanCounts = new java.util.HashMap<>();
    private JList<PatronDto> borrowerList;
    private Timer borrowerSuggestTimer;

    public ReturnAndCompensationView() {
        this(AppContainer.getInstance().getCirculationService(), AppContainer.getInstance().getAuthenticationService());
    }

    public ReturnAndCompensationView(CirculationService service) {
        this(service, AppContainer.getInstance().getAuthenticationService());
    }

    public ReturnAndCompensationView(CirculationService service, AuthenticationService authService) {
        this.circulationService = service != null ? service : AppContainer.getInstance().getCirculationService();
        this.authService = authService != null ? authService : AppContainer.getInstance().getAuthenticationService();

        setLayout(new BorderLayout(0, 16));
        initUI();
        DomainEventPublisher.subscribe(BookStockChangedEvent.class, ev -> SwingUtilities.invokeLater(() -> {
            loadBorrowerListAsync("");
            if (selectedPatron != null) loadPatronLoans(selectedPatron);
        }));
    }

    private void initUI() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel(UiText.TITLE_RETURN_VIEW);
        lblTitle.setFont(UITheme.FONT_TITLE_LARGE);
        lblTitle.setForeground(UITheme.TEXT_MAIN);

        JLabel lblSub = new JLabel(UiText.SUB_RETURN_VIEW);
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);

        headerPanel.add(lblTitle);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(lblSub);
        add(headerPanel, BorderLayout.NORTH);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 12));
        centerWrap.setOpaque(false);

        JPanel stepperCard = createBaseCard();
        stepperCard.setLayout(new GridLayout(1, 3, 12, 0));
        stepperCard.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        stepperCard.add(createStepHeader(1, "Bạn đọc"));
        stepperCard.add(createStepHeader(2, "Chọn sách"));
        stepperCard.add(createStepHeader(3, "Tình trạng"));
        centerWrap.add(stepperCard, BorderLayout.NORTH);

        mainSplit = new JPanel(new BorderLayout(18, 0));
        mainSplit.setOpaque(false);

        leftWorkflowCard = createLeftWorkflowCard();
        rightDetailsCard = createRightDetailsCard();
        mainSplit.add(leftWorkflowCard, BorderLayout.CENTER);
        rightDetailsCard.setVisible(false);

        centerWrap.add(mainSplit, BorderLayout.CENTER);
        add(centerWrap, BorderLayout.CENTER);
        goToStep(1);
        loadBorrowerListAsync("");
    }

    private JPanel createLeftWorkflowCard() {
        JPanel card = createBaseCard();
        card.setLayout(new BorderLayout(0, 12));

        JLabel lblCardTitle = new JLabel(UiText.TITLE_RECEIVE_RETURN);
        lblCardTitle.setFont(UITheme.FONT_TITLE);
        lblCardTitle.setForeground(UITheme.TEXT_MAIN);
        card.add(lblCardTitle, BorderLayout.NORTH);

        wizardCardLayout = new CardLayout();
        wizardStepsPanel = new JPanel(wizardCardLayout);
        wizardStepsPanel.setOpaque(false);

        JPanel step1 = new JPanel();
        step1.setOpaque(false);
        step1.setLayout(new BoxLayout(step1, BoxLayout.Y_AXIS));
        JLabel lblS1 = new JLabel("Bước 1: Chọn bạn đọc cần trả sách");
        lblS1.setFont(UITheme.FONT_BOLD);
        lblS1.setForeground(UITheme.TEXT_MAIN);
        lblS1.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(lblS1);
        step1.add(Box.createVerticalStrut(10));

        JPanel borrowerInputBox = new JPanel(new BorderLayout(8, 0));
        borrowerInputBox.setOpaque(false);
        borrowerInputBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        borrowerInputBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtBorrower = new JTextField();
        txtBorrower.setFont(UITheme.FONT_REGULAR);
        txtBorrower.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        txtBorrower.putClientProperty("JTextField.placeholderText", UiText.PH_SEARCH_BORROWER);

        txtBorrower.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { triggerBorrowerFilter(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { triggerBorrowerFilter(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) { triggerBorrowerFilter(); }
        });

        JButton btnSearchBorrower = UITheme.createPillButton(UiText.BTN_SEARCH_SHORT, UITheme.PRIMARY, Color.WHITE);
        btnSearchBorrower.setToolTipText("Tìm bạn đọc");
        btnSearchBorrower.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSearchBorrower.setPreferredSize(new Dimension(80, 36));
        btnSearchBorrower.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSearchBorrower.addActionListener(e -> searchBorrowerDirect());

        borrowerInputBox.add(txtBorrower, BorderLayout.CENTER);
        borrowerInputBox.add(btnSearchBorrower, BorderLayout.EAST);
        step1.add(borrowerInputBox);
        step1.add(Box.createVerticalStrut(10));

        lblSelectedBorrower = new JLabel(UiText.LBL_PATRON_UNSELECTED);
        lblSelectedBorrower.setFont(UITheme.FONT_SMALL);
        lblSelectedBorrower.setForeground(UITheme.TEXT_MUTED);
        lblSelectedBorrower.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(lblSelectedBorrower);
        step1.add(Box.createVerticalStrut(10));

        JLabel lblListTitle = new JLabel("Danh sách bạn đọc (nhấn để chọn):");
        lblListTitle.setFont(UITheme.FONT_SMALL.deriveFont(Font.BOLD));
        lblListTitle.setForeground(UITheme.TEXT_MUTED);
        lblListTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        step1.add(lblListTitle);
        step1.add(Box.createVerticalStrut(6));

        borrowerList = new JList<>(borrowerListModel);
        borrowerList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        borrowerList.setFixedCellHeight(42);
        borrowerList.setBackground(UITheme.CARD_BG);
        borrowerList.setCursor(new Cursor(Cursor.HAND_CURSOR));
        borrowerList.setCellRenderer((list, p, index, isSelected, cellHasFocus) -> {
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
            int cnt = getActiveLoanCount(p);
            JLabel right = new JLabel(cnt + " đang mượn");
            right.setFont(UITheme.FONT_BADGE);
            right.setForeground(cnt > 0 ? UITheme.PRIMARY : UITheme.TEXT_MUTED);
            row.add(left, BorderLayout.CENTER);
            row.add(right, BorderLayout.EAST);
            return row;
        });
        borrowerList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                PatronDto p = borrowerList.getSelectedValue();
                if (p != null) {
                    isUpdatingBorrowerField = true;
                    try {
                        txtBorrower.setText(p.getFullName());
                    } finally {
                        isUpdatingBorrowerField = false;
                    }
                    loadPatronLoans(p);
                }
            }
        });
        JScrollPane borrowerScroll = new JScrollPane(borrowerList);
        borrowerScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        borrowerScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        borrowerScroll.setPreferredSize(new Dimension(0, 240));
        borrowerScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        borrowerScroll.getVerticalScrollBar().setUnitIncrement(14);
        step1.add(borrowerScroll);

        JPanel step2 = new JPanel();
        step2.setOpaque(false);
        step2.setLayout(new BoxLayout(step2, BoxLayout.Y_AXIS));
        JLabel lblS2 = new JLabel("Bước 2: Chọn sách từ danh sách hoặc nhập tên / mã sách");
        lblS2.setFont(UITheme.FONT_BOLD);
        lblS2.setForeground(UITheme.TEXT_MAIN);
        lblS2.setAlignmentX(Component.LEFT_ALIGNMENT);
        step2.add(lblS2);
        step2.add(Box.createVerticalStrut(10));

        cmbBorrowedBooks = new JComboBox<>(new String[]{UiText.PH_SELECT_BOOK_COMBO});
        cmbBorrowedBooks.setFont(UITheme.FONT_REGULAR);
        cmbBorrowedBooks.setBackground(Color.WHITE);
        cmbBorrowedBooks.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cmbBorrowedBooks.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbBorrowedBooks.addActionListener(e -> onSelectBookFromCombo());
        step2.add(cmbBorrowedBooks);
        step2.add(Box.createVerticalStrut(10));

        JPanel scanRow = new JPanel(new BorderLayout(8, 0));
        scanRow.setOpaque(false);
        scanRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        scanRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtBarcode = new JTextField();
        txtBarcode.setFont(UITheme.FONT_REGULAR);
        txtBarcode.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        txtBarcode.putClientProperty("JTextField.placeholderText", UiText.PH_SCAN_BARCODE_DIRECT);
        txtBarcode.addActionListener(e -> checkDirectBarcode());

        JButton btnCheckBarcode = UITheme.createPillButton(UiText.BTN_CHECK, UITheme.TINT, UITheme.ON_TINT);
        btnCheckBarcode.setToolTipText("Kiểm tra mã");
        btnCheckBarcode.setFont(UITheme.FONT_SMALL);
        btnCheckBarcode.setPreferredSize(new Dimension(96, 36));
        btnCheckBarcode.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCheckBarcode.addActionListener(e -> checkDirectBarcode());

        scanRow.add(txtBarcode, BorderLayout.CENTER);
        scanRow.add(btnCheckBarcode, BorderLayout.EAST);
        step2.add(scanRow);
        step2.add(Box.createVerticalStrut(10));

        JLabel lblCopyListTitle = new JLabel("Sách bạn đọc đang mượn (nhấn để chọn 1 hoặc nhiều cuốn):");
        lblCopyListTitle.setFont(UITheme.FONT_SMALL.deriveFont(Font.BOLD));
        lblCopyListTitle.setForeground(UITheme.TEXT_MUTED);
        lblCopyListTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        step2.add(lblCopyListTitle);
        step2.add(Box.createVerticalStrut(6));

        copyCheckList = new JList<>(copyListModel);
        copyCheckList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        copyCheckList.setFixedCellHeight(42);
        copyCheckList.setBackground(UITheme.CARD_BG);
        copyCheckList.setCursor(new Cursor(Cursor.HAND_CURSOR));
        copyCheckList.setCellRenderer((list, opt, index, isSelected, cellHasFocus) -> {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
            ));
            boolean checked = selectedCopyBarcodes.contains(opt.copyBarcode);
            row.setBackground(checked ? UITheme.TINT : UITheme.getStripedRowBg(false, index));
            JCheckBox chk = new JCheckBox();
            chk.setSelected(checked);
            chk.setOpaque(false);
            JLabel lbl = new JLabel(opt.copyBarcode + "  •  " + opt.bookTitle + "  (" + opt.ticketId + ")");
            lbl.setFont(UITheme.FONT_REGULAR);
            lbl.setForeground(UITheme.TEXT_MAIN);
            row.add(chk, BorderLayout.WEST);
            row.add(lbl, BorderLayout.CENTER);
            return row;
        });
        copyCheckList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int idx = copyCheckList.locationToIndex(e.getPoint());
                if (idx >= 0 && idx < copyListModel.size()) {
                    CopyLoanOption opt = copyListModel.get(idx);
                    if (selectedCopyBarcodes.contains(opt.copyBarcode)) {
                        selectedCopyBarcodes.remove(opt.copyBarcode);
                    } else {
                        selectedCopyBarcodes.add(opt.copyBarcode);
                    }
                    copyCheckList.repaint();
                    if (!selectedCopyBarcodes.isEmpty()) {
                        String first = selectedCopyBarcodes.iterator().next();
                        loadCopyDetail(first);
                    } else {
                        clearDetail();
                    }
                }
            }
        });
        JScrollPane copyScroll = new JScrollPane(copyCheckList);
        copyScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        copyScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        copyScroll.setPreferredSize(new Dimension(0, 220));
        copyScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        copyScroll.getVerticalScrollBar().setUnitIncrement(14);
        step2.add(copyScroll);

        JPanel step3 = new JPanel();
        step3.setOpaque(false);
        step3.setLayout(new BoxLayout(step3, BoxLayout.Y_AXIS));
        JLabel lblS3 = new JLabel("Bước 3: Đánh giá tình trạng sách hoàn trả");
        lblS3.setFont(UITheme.FONT_BOLD);
        lblS3.setForeground(UITheme.TEXT_MAIN);
        lblS3.setAlignmentX(Component.LEFT_ALIGNMENT);
        step3.add(lblS3);
        step3.add(Box.createVerticalStrut(10));

        perBookConditionPanel = new JPanel();
        perBookConditionPanel.setLayout(new BoxLayout(perBookConditionPanel, BoxLayout.Y_AXIS));
        perBookConditionPanel.setBackground(UITheme.CARD_BG);
        JScrollPane condScroll = new JScrollPane(perBookConditionPanel);
        condScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        condScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER, 1));
        condScroll.setPreferredSize(new Dimension(0, 220));
        condScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        condScroll.getVerticalScrollBar().setUnitIncrement(14);
        step3.add(condScroll);

        radNormal = new JRadioButton(UiText.COND_NORMAL, true);
        radDamaged = new JRadioButton(UiText.COND_DAMAGED);
        radLost = new JRadioButton(UiText.COND_LOST);
        ButtonGroup bg = new ButtonGroup();
        bg.add(radNormal);
        bg.add(radDamaged);
        bg.add(radLost);

        wizardStepsPanel.add(step1, "STEP1");
        wizardStepsPanel.add(step2, "STEP2");
        wizardStepsPanel.add(step3, "STEP3");
        card.add(wizardStepsPanel, BorderLayout.CENTER);

        JPanel navWrap = new JPanel(new BorderLayout(8, 0));
        navWrap.setOpaque(false);
        navWrap.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
            BorderFactory.createEmptyBorder(10, 0, 0, 0)
        ));

        btnBack = UITheme.createPillButton("← Quay lại", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnBack.setToolTipText("Quay lại");
        btnBack.setFont(UITheme.FONT_SMALL);
        btnBack.setPreferredSize(new Dimension(108, 38));
        btnBack.addActionListener(e -> goToStep(Math.max(1, currentStep - 1)));

        btnNext = UITheme.createPillButton("Tiếp tục →", UITheme.PRIMARY, Color.WHITE);
        btnNext.setToolTipText("Tiếp tục");
        btnNext.setFont(UITheme.FONT_BOLD);
        btnNext.setPreferredSize(new Dimension(126, 38));
        btnNext.addActionListener(e -> handleNextStep());

        navWrap.add(btnBack, BorderLayout.WEST);
        navWrap.add(btnNext, BorderLayout.EAST);
        card.add(navWrap, BorderLayout.SOUTH);

        goToStep(1);
        return card;
    }

    private JPanel createRightDetailsCard() {
        JPanel card = createBaseCard();
        card.setLayout(new BorderLayout(0, 14));

        JPanel centerBox = new JPanel();
        centerBox.setOpaque(false);
        centerBox.setLayout(new BoxLayout(centerBox, BoxLayout.Y_AXIS));

        JLabel lblCardTitle = new JLabel(UiText.TITLE_LOAN_INFO);
        lblCardTitle.setFont(UITheme.FONT_TITLE);
        lblCardTitle.setForeground(UITheme.TEXT_MAIN);
        lblCardTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerBox.add(lblCardTitle);
        centerBox.add(Box.createVerticalStrut(12));

        JPanel infoBox = new JPanel(new GridLayout(5, 1, 0, 4));
        infoBox.setBackground(UITheme.BG_LIGHT);
        infoBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        infoBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        lblBookTitle = new JLabel(UiText.LBL_BOOK_UNSELECTED);
        lblCopyBarcode = new JLabel(UiText.LBL_COPY_EMPTY);
        lblTicketId = new JLabel(UiText.LBL_TICKET_EMPTY);
        lblDueDate = new JLabel(UiText.LBL_DUE_EMPTY);
        lblOverdueStatus = new JLabel(UiText.LBL_STATUS_EMPTY);

        infoBox.add(lblBookTitle);
        infoBox.add(lblCopyBarcode);
        infoBox.add(lblTicketId);
        infoBox.add(lblDueDate);
        infoBox.add(lblOverdueStatus);
        centerBox.add(infoBox);
        centerBox.add(Box.createVerticalStrut(16));

        JLabel lblFinanceTitle = new JLabel(UiText.TITLE_FINANCE_DUTY);
        lblFinanceTitle.setFont(UITheme.FONT_TITLE);
        lblFinanceTitle.setForeground(UITheme.TEXT_MAIN);
        lblFinanceTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerBox.add(lblFinanceTitle);
        centerBox.add(Box.createVerticalStrut(10));

        lblCleanReturnNotice = new JLabel(UiText.NOTICE_CLEAN_RETURN);
        lblCleanReturnNotice.setIcon(IconFactory.createCheckIcon(UITheme.SUCCESS_GREEN, 16));
        lblCleanReturnNotice.setIconTextGap(8);
        lblCleanReturnNotice.setFont(UITheme.FONT_REGULAR);
        lblCleanReturnNotice.setForeground(UITheme.SUCCESS_TEXT);
        lblCleanReturnNotice.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblCleanReturnNotice.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.SUCCESS_GREEN, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        lblCleanReturnNotice.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        centerBox.add(lblCleanReturnNotice);

        financeCard = new JPanel(new GridLayout(2, 1, 0, 4));
        financeCard.setBackground(UITheme.BG_LIGHT);
        financeCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        financeCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        financeCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.DANGER_TEXT, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        lblFineDetail = new JLabel(UiText.LBL_FINE_DETAIL_INIT);
        lblFineDetail.setFont(UITheme.FONT_SMALL);
        lblFineDetail.setForeground(UITheme.TEXT_MUTED);

        lblTotalAmount = new JLabel(UiText.LBL_TOTAL_AMOUNT_INIT);
        lblTotalAmount.setFont(UITheme.FONT_TITLE);
        lblTotalAmount.setForeground(UITheme.DANGER_TEXT);

        financeCard.add(lblFineDetail);
        financeCard.add(lblTotalAmount);
        financeCard.setVisible(false);
        centerBox.add(financeCard);
        centerBox.add(Box.createVerticalGlue());

        card.add(centerBox, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new BorderLayout(0, 6));
        bottomBar.setOpaque(false);
        bottomBar.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        lblInlineError = UITheme.createInlineErrorLabel();
        bottomBar.add(lblInlineError, BorderLayout.NORTH);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnGroup.setOpaque(false);

        JButton btnReset = UITheme.createPillButton("", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnReset.setIcon(IconFactory.createRefreshIcon(UITheme.TEXT_MAIN, 16));
        btnReset.setToolTipText("Làm mới");
        btnReset.setPreferredSize(new Dimension(42, 42));
        btnReset.setMargin(new Insets(0, 0, 0, 0));
        btnReset.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnReset.addActionListener(e -> resetForm());

        btnExecute = UITheme.createPillButton(UiText.BTN_CONFIRM_UPPER, UITheme.PRIMARY, Color.WHITE);
        btnExecute.setToolTipText("Xác nhận trả sách");
        btnExecute.setFont(UITheme.FONT_BOLD);
        btnExecute.setPreferredSize(new Dimension(220, 42));
        btnExecute.setEnabled(false);
        btnExecute.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnExecute.addActionListener(e -> executeReturnOrLoss());

        btnGroup.add(btnReset);
        btnGroup.add(btnExecute);
        bottomBar.add(btnGroup, BorderLayout.SOUTH);
        card.add(bottomBar, BorderLayout.SOUTH);

        return card;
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
        updateStepBadge(step3Badge, currentStep == 3 ? (currentDetail != null ? 2 : 1) : 0);
        if (btnNext != null) {
            if (currentStep == 1) btnNext.setEnabled(selectedPatron != null);
            else if (currentStep == 2) btnNext.setEnabled(currentDetail != null);
            else btnNext.setEnabled(false);
        }
    }

    private void goToStep(int step) {
        currentStep = step;
        if (wizardCardLayout != null && wizardStepsPanel != null) {
            wizardCardLayout.show(wizardStepsPanel, "STEP" + step);
        }
        if (btnBack != null) btnBack.setVisible(step > 1);
        if (btnNext != null) btnNext.setVisible(step < 3);
        if (mainSplit != null && leftWorkflowCard != null && rightDetailsCard != null) {
            mainSplit.removeAll();
            if (step == 3) {
                rebuildPerBookConditionPanel();
                recalculateFine();
                leftWorkflowCard.setPreferredSize(new Dimension(440, 0));
                mainSplit.add(leftWorkflowCard, BorderLayout.WEST);
                rightDetailsCard.setVisible(true);
                mainSplit.add(rightDetailsCard, BorderLayout.CENTER);
            } else {
                leftWorkflowCard.setPreferredSize(null);
                mainSplit.add(leftWorkflowCard, BorderLayout.CENTER);
                rightDetailsCard.setVisible(false);
            }
            mainSplit.revalidate();
            mainSplit.repaint();
        }
        UITheme.setFieldError(null, lblInlineError, null);
        updateSequenceMap();
    }

    private void handleNextStep() {
        if (currentStep == 1) {
            if (selectedPatron == null) {
                UITheme.setFieldError(txtBorrower, lblInlineError, "Vui lòng chọn bạn đọc trước khi tiếp tục.");
                return;
            }
            goToStep(2);
            if (txtBarcode != null) txtBarcode.requestFocusInWindow();
        } else if (currentStep == 2) {
            if (currentDetail == null) {
                UITheme.setFieldError(txtBarcode, lblInlineError, UiText.ERR_SELECT_BOOK_PROMPT);
                return;
            }
            goToStep(3);
        }
    }

    public void loadCopyByBarcode(String barcode) {
        if (barcode == null || barcode.isBlank()) return;
        txtBarcode.setText(barcode.trim());
        loadCopyDetail(barcode.trim());
        if (currentDetail != null) goToStep(3);
    }

    private void triggerBorrowerFilter() {
        if (isUpdatingBorrowerField) return;
        if (borrowerSuggestTimer != null && borrowerSuggestTimer.isRunning()) {
            borrowerSuggestTimer.stop();
        }
        borrowerSuggestTimer = new Timer(200, ev -> applyBorrowerFilter());
        borrowerSuggestTimer.setRepeats(false);
        borrowerSuggestTimer.start();
    }

    private int getActiveLoanCount(PatronDto p) {
        if (p == null) return 0;
        Integer byCard = (p.getCardNumber() != null) ? activeLoanCounts.get(p.getCardNumber()) : null;
        if (byCard != null) return byCard;
        Integer byId = (p.getUserId() != null) ? activeLoanCounts.get(p.getUserId()) : null;
        return byId != null ? byId : 0;
    }

    private void loadBorrowerListAsync(String query) {
        new SwingWorker<List<PatronDto>, Void>() {
            private final java.util.Map<String, Integer> counts = new java.util.HashMap<>();
            @Override
            protected List<PatronDto> doInBackground() {
                try {
                    List<BorrowTicketDto> loans = circulationService.getAllLoans("", 1);
                    if (loans != null) {
                        for (BorrowTicketDto t : loans) {
                            if (t.getStatus() == 1 || t.getStatus() == 3 || t.getStatus() == 4) {
                                int copyCount = 0;
                                String rawBc = t.getCopyBarcode() != null ? t.getCopyBarcode() : "";
                                if (!rawBc.isBlank()) {
                                    for (String s : rawBc.split(";")) {
                                        if (!s.trim().isEmpty()) copyCount++;
                                    }
                                }
                                if (copyCount == 0) copyCount = 1;
                                if (t.getCardNumber() != null && !t.getCardNumber().isBlank()) {
                                    counts.put(t.getCardNumber(), counts.getOrDefault(t.getCardNumber(), 0) + copyCount);
                                } else if (t.getUserId() != null && !t.getUserId().isBlank()) {
                                    counts.put(t.getUserId(), counts.getOrDefault(t.getUserId(), 0) + copyCount);
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
                return authService.searchPatrons(query);
            }
            @Override
            protected void done() {
                try {
                    List<PatronDto> patrons = get();
                    activeLoanCounts.clear();
                    activeLoanCounts.putAll(counts);
                    allLoadedBorrowers.clear();
                    if (patrons != null) {
                        allLoadedBorrowers.addAll(patrons);
                        allLoadedBorrowers.sort((a, b) -> {
                            int cDiff = Integer.compare(getActiveLoanCount(b), getActiveLoanCount(a));
                            if (cDiff != 0) return cDiff;
                            String na = a.getFullName() != null ? a.getFullName() : "";
                            String nb = b.getFullName() != null ? b.getFullName() : "";
                            return na.compareToIgnoreCase(nb);
                        });
                    }
                    applyBorrowerFilter();
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void applyBorrowerFilter() {
        String kw = (txtBorrower != null) ? txtBorrower.getText().trim().toLowerCase() : "";
        borrowerListModel.clear();
        for (PatronDto p : allLoadedBorrowers) {
            String name = p.getFullName() != null ? p.getFullName().toLowerCase() : "";
            String cardNo = p.getCardNumber() != null ? p.getCardNumber().toLowerCase() : "";
            String email = p.getEmail() != null ? p.getEmail().toLowerCase() : "";
            if (kw.isEmpty() || name.contains(kw) || cardNo.contains(kw) || email.contains(kw)) {
                borrowerListModel.addElement(p);
            }
        }
    }

    private void searchBorrowerDirect() {
        String query = txtBorrower.getText().trim();
        if (query.isEmpty()) return;
        UITheme.setFieldError(txtBorrower, lblInlineError, null);
        try {
            List<PatronDto> patrons = authService.searchPatrons(query);
            if (patrons != null && !patrons.isEmpty()) {
                loadPatronLoans(patrons.get(0));
            } else {
                UITheme.setFieldError(txtBorrower, lblInlineError, UiText.ERR_BORROWER_NOT_FOUND + query);
            }
        } catch (Exception ex) {
            UITheme.setFieldError(txtBorrower, lblInlineError, "Lỗi tìm bạn đọc: " + ex.getMessage());
        }
    }

    private void loadPatronLoans(PatronDto patron) {
        selectedPatron = patron;
        lblSelectedBorrower.setText("Bạn đọc: " + patron.getFullName() + " (" + patron.getCardNumber() + ")");
        lblSelectedBorrower.setForeground(UITheme.PRIMARY);
        updateSequenceMap();

        SwingWorker<List<BorrowTicketDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<BorrowTicketDto> doInBackground() {
                return circulationService.getAllLoans(patron.getCardNumber(), 1);
            }
            @Override
            protected void done() {
                try {
                    List<BorrowTicketDto> loans = get();
                    currentActiveLoans.clear();
                    copyListModel.clear();
                    selectedCopyBarcodes.clear();
                    cmbBorrowedBooks.removeAllItems();
                    if (loans != null && !loans.isEmpty()) {
                        for (BorrowTicketDto ticket : loans) {
                            if (ticket.getStatus() == 1 || ticket.getStatus() == 3 || ticket.getStatus() == 4) {
                                currentActiveLoans.add(ticket);
                                String rawBarcodes = ticket.getCopyBarcode() != null ? ticket.getCopyBarcode() : "";
                                String rawTitles = ticket.getBookTitle() != null ? ticket.getBookTitle() : "";
                                String[] bcs = rawBarcodes.split(";");
                                String[] titles = rawTitles.split(";");
                                for (int i = 0; i < bcs.length; i++) {
                                    String bc = bcs[i].trim();
                                    if (!bc.isEmpty()) {
                                        String t = (i < titles.length) ? titles[i].trim() : rawTitles.trim();
                                        CopyLoanOption opt = new CopyLoanOption(bc, t, ticket.getTicketId());
                                        copyListModel.addElement(opt);
                                        cmbBorrowedBooks.addItem(bc + " - " + t);
                                    }
                                }
                            }
                        }
                    }
                    if (copyListModel.isEmpty()) {
                        cmbBorrowedBooks.addItem(UiText.ERR_NO_ACTIVE_LOANS);
                        clearDetail();
                    } else {
                        CopyLoanOption first = copyListModel.get(0);
                        selectedCopyBarcodes.add(first.copyBarcode);
                        copyCheckList.repaint();
                        loadCopyDetail(first.copyBarcode);
                    }
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(ReturnAndCompensationView.this, "Lỗi tải phiếu mượn: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void onSelectBookFromCombo() {
        int idx = cmbBorrowedBooks.getSelectedIndex();
        if (idx < 0 || idx >= copyListModel.size()) return;
        CopyLoanOption opt = copyListModel.get(idx);
        if (opt != null && !opt.copyBarcode.isEmpty()) {
            selectedCopyBarcodes.add(opt.copyBarcode);
            if (copyCheckList != null) copyCheckList.repaint();
            loadCopyDetail(opt.copyBarcode);
        }
    }

    private static class CopyLoanOption {
        final String copyBarcode;
        final String bookTitle;
        final String ticketId;
        CopyLoanOption(String copyBarcode, String bookTitle, String ticketId) {
            this.copyBarcode = copyBarcode;
            this.bookTitle = bookTitle;
            this.ticketId = ticketId;
        }
    }

    private void checkDirectBarcode() {
        String barcode = txtBarcode.getText().trim();
        if (barcode.isEmpty()) return;
        loadCopyDetail(barcode);
    }

    private void loadCopyDetail(String barcode) {
        UITheme.setFieldError(txtBarcode, lblInlineError, null);
        try {
            BorrowDetailInfo detail = circulationService.findActiveLoanByCopy(barcode);
            if (detail == null) {
                clearDetail();
                UITheme.setFieldError(txtBarcode, lblInlineError, UiText.ERR_LOAN_NOT_FOUND);
                return;
            }

            currentDetail = detail;
            lblBookTitle.setText("Đầu sách: " + detail.bookTitle());
            lblCopyBarcode.setText("Mã cuốn: " + detail.copyId());
            lblTicketId.setText("Mã phiếu: " + detail.ticketId() + " (Mã ĐG: " + detail.userId() + ")");
            lblDueDate.setText("Hạn hoàn trả: " + (detail.dueDate() != null ? detail.dueDate().format(dateFormatter) : "-"));

            recalculateFine();
            updateSequenceMap();
        } catch (Exception ex) {
            UITheme.setFieldError(txtBarcode, lblInlineError, "Lỗi tra cứu mã cuốn: " + ex.getMessage());
        }
    }

    private void rebuildPerBookConditionPanel() {
        if (perBookConditionPanel == null) return;
        perBookConditionPanel.removeAll();
        List<String> batch = new ArrayList<>();
        if (!selectedCopyBarcodes.isEmpty()) batch.addAll(selectedCopyBarcodes);
        else if (currentDetail != null) batch.add(currentDetail.copyId());

        for (int i = 0; i < batch.size(); i++) {
            String bc = batch.get(i);
            String title = bc;
            for (int j = 0; j < copyListModel.size(); j++) {
                CopyLoanOption opt = copyListModel.get(j);
                if (bc.equals(opt.copyBarcode)) {
                    title = opt.bookTitle;
                    break;
                }
            }
            copyConditions.putIfAbsent(bc, "NORMAL");
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(UITheme.getStripedRowBg(false, i));
            row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

            JLabel lbl = new JLabel("<html><b>" + bc + "</b><br>" + title + "</html>");
            lbl.setFont(UITheme.FONT_SMALL);
            lbl.setForeground(UITheme.TEXT_MAIN);

            JComboBox<String> cmbCond = new JComboBox<>(new String[]{"Bình thường", "Hư hại nhẹ", "Mất sách"});
            cmbCond.setFont(UITheme.FONT_SMALL);
            cmbCond.setPreferredSize(new Dimension(126, 30));
            String cur = copyConditions.get(bc);
            cmbCond.setSelectedIndex("LOST".equals(cur) ? 2 : ("DAMAGED".equals(cur) ? 1 : 0));
            cmbCond.addActionListener(e -> {
                int sel = cmbCond.getSelectedIndex();
                copyConditions.put(bc, sel == 2 ? "LOST" : (sel == 1 ? "DAMAGED" : "NORMAL"));
                recalculateFine();
            });

            row.add(lbl, BorderLayout.CENTER);
            row.add(cmbCond, BorderLayout.EAST);
            perBookConditionPanel.add(row);
        }
        perBookConditionPanel.revalidate();
        perBookConditionPanel.repaint();
    }

    private void recalculateFine() {
        List<String> batch = new ArrayList<>();
        if (!selectedCopyBarcodes.isEmpty()) batch.addAll(selectedCopyBarcodes);
        else if (currentDetail != null) batch.add(currentDetail.copyId());

        if (batch.isEmpty()) {
            financeCard.setVisible(false);
            lblCleanReturnNotice.setVisible(true);
            lblCleanReturnNotice.setText(UiText.NOTICE_SCAN_PROMPT);
            currentTotalFee = BigDecimal.ZERO;
            return;
        }

        BigDecimal sumOverdue = BigDecimal.ZERO;
        BigDecimal sumDamage = BigDecimal.ZERO;
        BigDecimal sumLoss = BigDecimal.ZERO;
        int maxOverdueDays = 0;
        int cntNormal = 0;
        int cntDamaged = 0;
        int cntLost = 0;

        try {
            for (String bc : batch) {
                String cond = copyConditions.getOrDefault(bc, "NORMAL");
                boolean isLost = "LOST".equals(cond);
                boolean isDamaged = "DAMAGED".equals(cond);
                if (isLost) cntLost++;
                else if (isDamaged) cntDamaged++;
                else cntNormal++;

                CompensationResultDto calc = circulationService.calculateCompensation(bc, isLost, isDamaged);
                if (calc.getOverdueDays() > maxOverdueDays) maxOverdueDays = calc.getOverdueDays();
                if (calc.getOverdueFine() != null) sumOverdue = sumOverdue.add(calc.getOverdueFine());
                if (calc.getTechFee() != null) sumDamage = sumDamage.add(calc.getTechFee());
                if (calc.getBookLossAmount() != null) sumLoss = sumLoss.add(calc.getBookLossAmount());
            }
        } catch (Exception ex) {
            UITheme.setFieldError(null, lblInlineError, "Lỗi tính phí phạt: " + ex.getMessage());
            return;
        }

        currentTotalFee = sumOverdue.add(sumDamage).add(sumLoss);
        if (batch.size() > 1) {
            lblBookTitle.setText("Tổng hợp trả: " + batch.size() + " cuốn sách");
            lblCopyBarcode.setText("Mã cuốn: " + String.join(", ", batch));
            lblTicketId.setText("Hiện trạng: " + cntNormal + " tốt • " + cntDamaged + " hư hại • " + cntLost + " mất");
        }

        if (maxOverdueDays > 0) {
            lblOverdueStatus.setText("<html><font color='#dc2626'><b>" + UiText.OVERDUE_PREFIX + maxOverdueDays + UiText.OVERDUE_SUFFIX + "</b></font></html>");
        } else {
            lblOverdueStatus.setText("<html><font color='#16a34a'>" + UiText.STATUS_IN_LOAN_TERM + "</font></html>");
        }

        if (currentTotalFee.compareTo(BigDecimal.ZERO) > 0) {
            financeCard.setVisible(true);
            lblCleanReturnNotice.setVisible(false);
            lblFineDetail.setText(UiText.FINE_OVERDUE_PREFIX + currencyFormat.format(sumOverdue)
                + UiText.FINE_FEE_PREFIX + currencyFormat.format(sumDamage)
                + (sumLoss.compareTo(BigDecimal.ZERO) > 0 ? UiText.FINE_LOSS_PREFIX + currencyFormat.format(sumLoss) : ""));
            lblTotalAmount.setText(UiText.TOTAL_PAY_PREFIX + currencyFormat.format(currentTotalFee));
            btnExecute.setText("THU PHẠT & XÁC NHẬN");
        } else {
            financeCard.setVisible(false);
            lblCleanReturnNotice.setVisible(true);
            lblCleanReturnNotice.setText(UiText.NOTICE_CLEAN_OK);
            btnExecute.setText("XÁC NHẬN TRẢ SÁCH");
        }
        btnExecute.setEnabled(true);
        financeCard.revalidate();
        financeCard.repaint();
    }

    private void executeReturnOrLoss() {
        List<String> batch = new ArrayList<>();
        if (!selectedCopyBarcodes.isEmpty()) batch.addAll(selectedCopyBarcodes);
        else if (currentDetail != null) batch.add(currentDetail.copyId());

        if (batch.isEmpty()) {
            UITheme.setFieldError(null, lblInlineError, UiText.ERR_SELECT_BOOK_PROMPT);
            return;
        }

        try {
            BigDecimal sumFine = BigDecimal.ZERO;
            List<String> fineIds = new ArrayList<>();
            for (String bc : batch) {
                String cond = copyConditions.getOrDefault(bc, "NORMAL");
                if ("LOST".equals(cond)) {
                    CompensationResultDto loss = circulationService.reportLoss(bc);
                    if (loss.getTotalAmount() != null && loss.getTotalAmount().compareTo(BigDecimal.ZERO) > 0) {
                        sumFine = sumFine.add(loss.getTotalAmount());
                        if (loss.getFineTicketId() != null) fineIds.add(loss.getFineTicketId());
                    }
                } else {
                    String condLabel = "DAMAGED".equals(cond) ? UiText.COND_LABEL_DAMAGED : UiText.COND_LABEL_NORMAL;
                    ReturnResultDto ret = circulationService.returnBook(bc, condLabel);
                    if (ret.getTotalFine() != null && ret.getTotalFine().compareTo(BigDecimal.ZERO) > 0) {
                        sumFine = sumFine.add(ret.getTotalFine());
                        if (ret.getFineId() != null) fineIds.add(ret.getFineId());
                    }
                }
            }

            if (sumFine.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal finalSum = sumFine;
                String qrRef = fineIds.isEmpty() ? ("P-" + batch.get(0)) : fineIds.get(0);
                VietQrModalPanel.show(this, qrRef, finalSum, true, () -> {
                    try {
                        for (String fid : fineIds) circulationService.payFine(fid, UiText.METHOD_VIETQR);
                        UiModalHelper.showToastSuccess(this, "Đã xử lý " + batch.size() + " cuốn & thu " + currencyFormat.format(finalSum));
                        resetForm();
                    } catch (Exception ex) {
                        UiModalHelper.showToastError(this, "Lỗi cập nhật thanh toán phạt: " + ex.getMessage());
                    }
                });
            } else {
                UiModalHelper.showToastSuccess(this, "Đã hoàn trả thành công " + batch.size() + " cuốn sách!");
                resetForm();
            }
        } catch (Exception ex) {
            UITheme.setFieldError(null, lblInlineError, "Lỗi xử lý trả sách: " + ex.getMessage());
        }
    }

    private void processLostReturn(String barcode) {
        try {
            CompensationResultDto loss = circulationService.reportLoss(barcode);
            if (loss.getTotalAmount() != null && loss.getTotalAmount().compareTo(BigDecimal.ZERO) > 0) {
                VietQrModalPanel.show(this, loss.getFineTicketId(), loss.getTotalAmount(), true, () -> {
                    try {
                        circulationService.payFine(loss.getFineTicketId(), UiText.METHOD_VIETQR);
                        UiModalHelper.showToastSuccess(this, UiText.MSG_COMPENSATION_PAID + currencyFormat.format(loss.getTotalAmount()));
                        resetForm();
                    } catch (Exception ex) {
                        UiModalHelper.showToastError(this, "Lỗi cập nhật thanh toán bồi thường: " + ex.getMessage());
                    }
                });
            } else {
                UiModalHelper.showToastSuccess(this, UiText.MSG_LOSS_RECORDED);
                resetForm();
            }
        } catch (Exception ex) {
            UITheme.setFieldError(null, lblInlineError, "Lỗi báo mất sách: " + ex.getMessage());
        }
    }

    private void clearDetail() {
        currentDetail = null;
        lblBookTitle.setText(UiText.LBL_BOOK_UNSELECTED);
        lblCopyBarcode.setText(UiText.LBL_COPY_EMPTY);
        lblTicketId.setText(UiText.LBL_TICKET_EMPTY);
        lblDueDate.setText(UiText.LBL_DUE_EMPTY);
        lblOverdueStatus.setText(UiText.LBL_STATUS_EMPTY);
        financeCard.setVisible(false);
        lblCleanReturnNotice.setVisible(true);
        lblCleanReturnNotice.setText(UiText.NOTICE_SCAN_PROMPT);
        currentTotalFee = BigDecimal.ZERO;
        if (btnExecute != null) {
            btnExecute.setEnabled(false);
            btnExecute.setText(UiText.BTN_CONFIRM_UPPER);
        }
        updateSequenceMap();
    }

    private void resetForm() {
        selectedPatron = null;
        clearDetail();
        UITheme.setFieldError(txtBorrower, lblInlineError, null);
        UITheme.setFieldError(txtBarcode, null, null);
        txtBorrower.setText("");
        txtBarcode.setText("");
        lblSelectedBorrower.setText(UiText.LBL_PATRON_UNSELECTED);
        lblSelectedBorrower.setForeground(UITheme.TEXT_MUTED);
        currentActiveLoans.clear();
        copyListModel.clear();
        selectedCopyBarcodes.clear();
        copyConditions.clear();
        cmbBorrowedBooks.removeAllItems();
        cmbBorrowedBooks.addItem(UiText.PH_SELECT_BOOK_COMBO);
        radNormal.setSelected(true);
        goToStep(1);
    }
}
