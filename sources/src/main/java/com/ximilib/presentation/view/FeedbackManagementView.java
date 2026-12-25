package com.ximilib.presentation.view;

import com.ximilib.application.port.FeedbackPort;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.component.SectionCard;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;
import com.ximilib.presentation.util.UserSession;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class FeedbackManagementView extends BaseViewPanel {

    private final FeedbackPort feedbackPort;
    private final boolean isReader;

    private JTextField txtTitle;
    private JTextArea txtContent;
    private JLabel lblReaderError;
    private JButton btnSubmit;

    private DefaultTableModel tableModel;
    private JTable feedbackTable;
    private SearchField txtStaffSearch;
    private JComboBox<String> cmbStatusFilter;
    private final List<Object[]> allFeedbacks = new ArrayList<>();
    private CardLayout staffCardLayout;
    private JPanel staffTableContainer;

    private JLabel lblDetailTitle;
    private JLabel lblDetailMeta;
    private JTextArea txtDetailContent;
    private JButton btnProcess;
    private Integer selectedFeedbackId;

    public FeedbackManagementView() {
        this(AppContainer.getInstance().getFeedbackPort(),
            UserSession.getCurrentUser() == null || UserSession.getCurrentUser().isReader() || UserSession.getCurrentUser().isGuest());
    }

    public FeedbackManagementView(FeedbackPort feedbackPort, boolean isReader) {
        this.feedbackPort = (feedbackPort != null) ? feedbackPort : AppContainer.getInstance().getFeedbackPort();
        this.isReader = isReader;
        initUI();
    }

    @Deprecated
    public FeedbackManagementView(Object legacyConnectionManager, boolean isReader) {
        this(AppContainer.getInstance().getFeedbackPort(), isReader);
    }

    private void initUI() {
        add(createHeader("Trang chủ", "Hộp Thư Góp Ý & Đánh Giá Dịch Vụ", "Ghi nhận và xử lý phản hồi của bạn đọc nhanh chóng", null), BorderLayout.NORTH);
        if (isReader) {
            add(createReaderFeedbackPanel(), BorderLayout.CENTER);
        } else {
            add(createStaffFeedbackPanel(), BorderLayout.CENTER);
            loadFeedbacksAsync();
        }
    }

    private JPanel createReaderFeedbackPanel() {
        SectionCard card = new SectionCard(24);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel lblDesc = new JLabel("Mọi ý kiến đóng góp của bạn đọc giúp Thư viện làng Xì Mi nâng cao chất lượng phục vụ:");
        lblDesc.setFont(UITheme.FONT_REGULAR);
        lblDesc.setForeground(UITheme.TEXT_MUTED);
        lblDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblDesc);
        card.add(Box.createVerticalStrut(16));

        JLabel lblT = new JLabel("Tiêu đề góp ý:");
        lblT.setFont(UITheme.FONT_BOLD);
        lblT.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblT);
        card.add(Box.createVerticalStrut(6));

        txtTitle = new JTextField();
        txtTitle.setFont(UITheme.FONT_REGULAR);
        txtTitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtTitle.putClientProperty("JTextField.placeholderText", "Ví dụ: Đề xuất bổ sung sách chuyên ngành...");
        card.add(txtTitle);
        card.add(Box.createVerticalStrut(14));

        JLabel lblC = new JLabel("Nội dung chi tiết:");
        lblC.setFont(UITheme.FONT_BOLD);
        lblC.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblC);
        card.add(Box.createVerticalStrut(6));

        txtContent = new JTextArea(6, 20);
        txtContent.setFont(UITheme.FONT_REGULAR);
        txtContent.setLineWrap(true);
        txtContent.setWrapStyleWord(true);
        txtContent.putClientProperty("JTextField.placeholderText", "Mô tả chi tiết ý kiến hoặc sự cố bạn gặp phải...");
        JScrollPane scroll = new JScrollPane(txtContent);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(scroll);
        card.add(Box.createVerticalStrut(8));

        lblReaderError = UITheme.createInlineErrorLabel();
        lblReaderError.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblReaderError);
        card.add(Box.createVerticalStrut(14));

        btnSubmit = UITheme.createPillButton("Gửi Góp Ý Đến Ban Quản Lý", UITheme.PRIMARY, Color.WHITE);
        btnSubmit.setPreferredSize(new Dimension(230, 38));
        btnSubmit.setToolTipText("Gửi góp ý");
        btnSubmit.addActionListener(e -> submitReaderFeedback());
        JPanel submitWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        submitWrap.setOpaque(false);
        submitWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        submitWrap.add(btnSubmit);
        card.add(submitWrap);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel createStaffFeedbackPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JPanel leftFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftFilter.setOpaque(false);
        txtStaffSearch = new SearchField("Tìm tiêu đề, bạn đọc, nội dung...");
        txtStaffSearch.setPreferredSize(new Dimension(280, 36));
        bindDebouncedSearch(txtStaffSearch, 250, this::applyStaffFilter);

        cmbStatusFilter = new JComboBox<>(new String[]{"Tất cả trạng thái", "Chưa xử lý", "Đã xử lý"});
        cmbStatusFilter.setFont(UITheme.FONT_REGULAR);
        cmbStatusFilter.setPreferredSize(new Dimension(155, 36));
        cmbStatusFilter.addActionListener(e -> applyStaffFilter());

        leftFilter.add(txtStaffSearch);
        leftFilter.add(cmbStatusFilter);

        JButton btnReload = UITheme.createPillButton("", UITheme.TINT, UITheme.ON_TINT);
        btnReload.setIcon(com.ximilib.presentation.util.IconFactory.createRefreshIcon(UITheme.ON_TINT, 16));
        btnReload.setPreferredSize(new Dimension(36, 36));
        btnReload.setMargin(new Insets(0, 0, 0, 0));
        btnReload.setToolTipText("Làm mới");
        btnReload.addActionListener(e -> loadFeedbacksAsync());

        toolbar.add(leftFilter, BorderLayout.WEST);
        toolbar.add(btnReload, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new String[]{"Mã", "Bạn Đọc", "Tiêu Đề", "Nội Dung", "Thời Gian", "Trạng Thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        feedbackTable = new JTable(tableModel);
        feedbackTable.setFont(UITheme.FONT_REGULAR);
        feedbackTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        feedbackTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        feedbackTable.getColumnModel().getColumn(1).setPreferredWidth(115);
        feedbackTable.getColumnModel().getColumn(2).setPreferredWidth(160);
        feedbackTable.getColumnModel().getColumn(3).setPreferredWidth(230);
        feedbackTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        feedbackTable.getColumnModel().getColumn(5).setPreferredWidth(100);
        feedbackTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedDetail();
            }
        });

        JScrollPane scroll = styleStandardTable(feedbackTable, 38);
        staffCardLayout = new CardLayout();
        staffTableContainer = new JPanel(staffCardLayout);
        staffTableContainer.setOpaque(false);
        staffTableContainer.add(scroll, "TABLE");
        staffTableContainer.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            110,
            "Không có góp ý phù hợp",
            "Thử xóa từ khóa tìm kiếm hoặc chọn trạng thái khác."
        ), "EMPTY");

        SectionCard detailCard = SectionCard.whiteCard(new BorderLayout(0, 12), 18);
        detailCard.setPreferredSize(new Dimension(330, 0));

        JPanel detailHeader = new JPanel();
        detailHeader.setOpaque(false);
        detailHeader.setLayout(new BoxLayout(detailHeader, BoxLayout.Y_AXIS));

        lblDetailTitle = new JLabel("Chọn một góp ý để xem chi tiết");
        lblDetailTitle.setFont(UITheme.FONT_TITLE);
        lblDetailTitle.setForeground(UITheme.TEXT_MAIN);

        lblDetailMeta = new JLabel("Bấm vào dòng bất kỳ trong bảng bên trái");
        lblDetailMeta.setFont(UITheme.FONT_SMALL);
        lblDetailMeta.setForeground(UITheme.TEXT_MUTED);

        detailHeader.add(lblDetailTitle);
        detailHeader.add(Box.createVerticalStrut(4));
        detailHeader.add(lblDetailMeta);
        detailCard.add(detailHeader, BorderLayout.NORTH);

        txtDetailContent = new JTextArea();
        txtDetailContent.setEditable(false);
        txtDetailContent.setLineWrap(true);
        txtDetailContent.setWrapStyleWord(true);
        txtDetailContent.setFont(UITheme.FONT_REGULAR);
        txtDetailContent.setBackground(UITheme.PAGE_BG);
        txtDetailContent.setBorder(new EmptyBorder(10, 12, 10, 12));
        JScrollPane detailScroll = new JScrollPane(txtDetailContent);
        detailScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        detailCard.add(detailScroll, BorderLayout.CENTER);

        btnProcess = UITheme.createPillButton("Đánh Dấu Đã Xử Lý", UITheme.PRIMARY, Color.WHITE);
        btnProcess.setPreferredSize(new Dimension(180, 38));
        btnProcess.setToolTipText("Đánh dấu đã xử lý");
        btnProcess.setEnabled(false);
        btnProcess.addActionListener(e -> markAsProcessed());
        detailCard.add(btnProcess, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, staffTableContainer, detailCard);
        split.setResizeWeight(0.66);
        split.setDividerSize(10);
        split.setBorder(null);
        split.setOpaque(false);
        panel.add(split, BorderLayout.CENTER);

        return panel;
    }

    private void submitReaderFeedback() {
        String title = txtTitle.getText().trim();
        String content = txtContent.getText().trim();
        UITheme.setFieldError(txtTitle, lblReaderError, null);
        UITheme.setFieldError(txtContent, null, null);
        if (title.isEmpty()) {
            UITheme.setFieldError(txtTitle, lblReaderError, "Vui lòng nhập tiêu đề góp ý.");
            return;
        }
        if (content.isEmpty()) {
            UITheme.setFieldError(txtContent, lblReaderError, "Vui lòng nhập nội dung chi tiết góp ý.");
            return;
        }

        String userId = (UserSession.getCurrentUser() != null) ? UserSession.getCurrentUser().getId() : "ND004";
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Đang gửi...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                feedbackPort.submitFeedback(userId, title, content);
                return null;
            }

            @Override
            protected void done() {
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Gửi Góp Ý Đến Ban Quản Lý");
                try {
                    get();
                    txtTitle.setText("");
                    txtContent.setText("");
                    UiModalHelper.showToastSuccess(FeedbackManagementView.this, "Cảm ơn bạn đã gửi phản hồi! Thư viện sẽ sớm tiếp nhận.");
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(FeedbackManagementView.this, "Không thể gửi góp ý: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void loadFeedbacksAsync() {
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                return feedbackPort.getAllFeedbacks();
            }

            @Override
            protected void done() {
                try {
                    allFeedbacks.clear();
                    List<Object[]> rows = get();
                    if (rows != null) {
                        allFeedbacks.addAll(rows);
                    }
                    applyStaffFilter();
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(FeedbackManagementView.this, "Lỗi tải danh sách góp ý: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void applyStaffFilter() {
        if (tableModel == null) return;
        String kw = (txtStaffSearch != null) ? txtStaffSearch.getText().trim().toLowerCase() : "";
        int statusIdx = (cmbStatusFilter != null) ? cmbStatusFilter.getSelectedIndex() : 0;

        tableModel.setRowCount(0);
        for (Object[] r : allFeedbacks) {
            String reader = String.valueOf(r[1]).toLowerCase();
            String title = String.valueOf(r[2]).toLowerCase();
            String content = String.valueOf(r[3]).toLowerCase();
            String status = String.valueOf(r[5]).toLowerCase();

            boolean matchKw = kw.isEmpty() || reader.contains(kw) || title.contains(kw) || content.contains(kw);
            boolean isDone = status.contains("đã xử lý");
            boolean matchStatus = (statusIdx == 0) || (statusIdx == 1 && !isDone) || (statusIdx == 2 && isDone);
            if (matchKw && matchStatus) {
                tableModel.addRow(r);
            }
        }
        staffCardLayout.show(staffTableContainer, tableModel.getRowCount() == 0 ? "EMPTY" : "TABLE");
        selectedFeedbackId = null;
        if (btnProcess != null) {
            btnProcess.setEnabled(false);
            btnProcess.setText("Đánh Dấu Đã Xử Lý");
        }
    }

    private void updateSelectedDetail() {
        int viewRow = feedbackTable.getSelectedRow();
        if (viewRow < 0) {
            selectedFeedbackId = null;
            btnProcess.setEnabled(false);
            btnProcess.setText("Đánh Dấu Đã Xử Lý");
            return;
        }
        int row = feedbackTable.convertRowIndexToModel(viewRow);
        selectedFeedbackId = (Integer) tableModel.getValueAt(row, 0);
        String reader = String.valueOf(tableModel.getValueAt(row, 1));
        String title = String.valueOf(tableModel.getValueAt(row, 2));
        String content = String.valueOf(tableModel.getValueAt(row, 3));
        String time = String.valueOf(tableModel.getValueAt(row, 4));
        String status = String.valueOf(tableModel.getValueAt(row, 5));

        lblDetailTitle.setText("<html><div style='width:270px;'>" + title + "</div></html>");
        String displayTime = time.replace('T', ' ');
        if (displayTime.length() > 16) displayTime = displayTime.substring(0, 16);
        lblDetailMeta.setText("#" + selectedFeedbackId + " • " + reader + " • " + displayTime + " • " + status);
        txtDetailContent.setText(content);
        txtDetailContent.setCaretPosition(0);
        boolean canProcess = !status.toLowerCase().contains("đã xử lý");
        btnProcess.setEnabled(canProcess);
        btnProcess.setText(canProcess ? ("Đánh Dấu Đã Xử Lý #" + selectedFeedbackId) : "Đã Xử Lý");
    }

    private void markAsProcessed() {
        if (selectedFeedbackId == null) {
            UiModalHelper.showToastWarning(this, "Vui lòng chọn dòng góp ý cần xử lý!");
            return;
        }

        final int id = selectedFeedbackId;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                feedbackPort.markAsProcessed(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UiModalHelper.showToastSuccess(FeedbackManagementView.this, "Đã cập nhật trạng thái xử lý góp ý #" + id);
                    loadFeedbacksAsync();
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(FeedbackManagementView.this, "Lỗi cập nhật góp ý: " + cause.getMessage());
                }
            }
        }.execute();
    }
}
