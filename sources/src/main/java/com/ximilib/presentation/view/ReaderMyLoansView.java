package com.ximilib.presentation.view;

import com.ximilib.application.dto.BorrowTicketDto;
import com.ximilib.application.dto.CompensationResultDto;
import com.ximilib.application.service.CirculationService;
import com.ximilib.domain.model.LoanTicketStatus;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.component.VietQrModalPanel;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;
import com.ximilib.presentation.util.UserSession;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReaderMyLoansView extends BaseViewPanel {

    private final CirculationService circulationService;
    private final String currentUserId;
    private final LoanTableModel tableModel = new LoanTableModel();
    private final List<BorrowTicketDto> allTickets = new ArrayList<>();
    private JTable loanTable;
    private SearchField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private CardLayout tableCardLayout;
    private JPanel tableCardPanel;

    public ReaderMyLoansView() {
        this(AppContainer.getInstance().getCirculationService(),
             UserSession.getCurrentUser() != null ? UserSession.getCurrentUser().getId() : "ND004");
    }

    public ReaderMyLoansView(CirculationService service, String userId) {
        this.circulationService = service != null ? service : AppContainer.getInstance().getCirculationService();
        this.currentUserId = userId != null ? userId : "ND004";

        initUI();
        loadDataAsync();
    }

    private void initUI() {
        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBox.setOpaque(false);

        txtSearch = new SearchField("Tìm mã phiếu hoặc tên sách...");
        txtSearch.setPreferredSize(new Dimension(210, 36));
        bindDebouncedSearch(txtSearch, 200, this::applyLoanFilter);

        cmbStatusFilter = new JComboBox<>(new String[]{"Tất cả", "Đang mượn", "Quá hạn / Phạt", "Chờ nhận", "Đã trả"});
        cmbStatusFilter.setFont(UITheme.FONT_REGULAR);
        cmbStatusFilter.setPreferredSize(new Dimension(135, 36));
        cmbStatusFilter.addActionListener(e -> applyLoanFilter());

        JButton btnRefresh = UITheme.createPillButton("", UITheme.PRIMARY_TINT, UITheme.ON_TINT);
        btnRefresh.setIcon(IconFactory.createRefreshIcon(UITheme.PRIMARY, 16));
        btnRefresh.setToolTipText("Làm mới");
        btnRefresh.setPreferredSize(new Dimension(36, 36));
        btnRefresh.setMargin(new Insets(0, 0, 0, 0));
        btnRefresh.addActionListener(e -> loadDataAsync());

        rightBox.add(txtSearch);
        rightBox.add(cmbStatusFilter);
        rightBox.add(btnRefresh);

        add(createHeader("Trang chủ", "Phiếu mượn của tôi",
            "Theo dõi thời hạn các cuốn sách đang mượn và thực hiện gia hạn trực tuyến (tối đa 1 lần)", rightBox), BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout()) {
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
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        loanTable = new JTable(tableModel) {
            @Override
            public String getToolTipText(java.awt.event.MouseEvent e) {
                int viewRow = rowAtPoint(e.getPoint());
                int viewCol = columnAtPoint(e.getPoint());
                if (viewRow < 0 || viewCol < 0) return null;
                int modelCol = convertColumnIndexToModel(viewCol);
                if (modelCol == 5) {
                    int modelRow = convertRowIndexToModel(viewRow);
                    Object val = tableModel.getValueAt(modelRow, 5);
                    if (val instanceof BorrowTicketDto b) {
                        int status = b.getStatus();
                        if (status == LoanTicketStatus.DANG_MUON.getCode() || status == LoanTicketStatus.QUA_HAN.getCode()) {
                            Rectangle rect = getCellRect(viewRow, viewCol, false);
                            boolean leftHalf = e.getX() < rect.x + rect.width / 2;
                            if (leftHalf) {
                                boolean canRenew = (status == LoanTicketStatus.DANG_MUON.getCode() && !b.isOverdue());
                                return canRenew ? "Gia hạn" : "Quá hạn (không thể gia hạn)";
                            }
                            return "Báo mất";
                        } else if (status == LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode()) {
                            return "Nộp phạt";
                        }
                    }
                }
                return null;
            }
        };
        loanTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scroll = styleStandardTable(loanTable, 48, 5);

        loanTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        loanTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        loanTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        loanTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        loanTable.getColumnModel().getColumn(4).setPreferredWidth(140);
        loanTable.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        loanTable.getColumnModel().getColumn(5).setPreferredWidth(120);
        loanTable.getColumnModel().getColumn(5).setMinWidth(100);

        loanTable.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        loanTable.getColumnModel().getColumn(5).setCellEditor(new ActionEditor());

        tableCardLayout = new CardLayout();
        tableCardPanel = new JPanel(tableCardLayout);
        tableCardPanel.setOpaque(false);
        tableCardPanel.add(scroll, "TABLE");
        tableCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            120,
            "Không có phiếu mượn phù hợp",
            "Bạn chưa có phiếu mượn nào ở trạng thái này."
        ), "EMPTY");

        card.add(tableCardPanel, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        main.add(card, BorderLayout.CENTER);

        add(main, BorderLayout.CENTER);
    }

    public void refreshData() {
        loadDataAsync();
    }

    private void loadDataAsync() {
        SwingWorker<List<BorrowTicketDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<BorrowTicketDto> doInBackground() {
                return circulationService.getReaderLoans(currentUserId);
            }

            @Override
            protected void done() {
                try {
                    List<BorrowTicketDto> list = get();
                    allTickets.clear();
                    if (list != null) allTickets.addAll(list);
                    SwingUtilities.invokeLater(() -> applyLoanFilter());
                } catch (Exception ex) {
                    UiModalHelper.showToastError(ReaderMyLoansView.this, "Lỗi tải phiếu mượn: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void applyLoanFilter() {
        String kw = (txtSearch != null) ? txtSearch.getText().trim().toLowerCase() : "";
        int stIdx = (cmbStatusFilter != null) ? cmbStatusFilter.getSelectedIndex() : 0;

        List<BorrowTicketDto> filtered = new ArrayList<>();
        for (BorrowTicketDto t : allTickets) {
            String tid = t.getTicketId() != null ? t.getTicketId().toLowerCase() : "";
            String title = t.getBookTitle() != null ? t.getBookTitle().toLowerCase() : "";
            boolean matchKw = kw.isEmpty() || tid.contains(kw) || title.contains(kw);
            int st = t.getStatus();
            boolean matchSt = (stIdx == 0)
                || (stIdx == 1 && st == 1)
                || (stIdx == 2 && (st == 3 || st == 4))
                || (stIdx == 3 && st == 0)
                || (stIdx == 4 && (st == 2 || st == 5));
            if (matchKw && matchSt) {
                filtered.add(t);
            }
        }
        tableModel.setTickets(filtered);
        if (tableCardLayout != null && tableCardPanel != null) {
            tableCardLayout.show(tableCardPanel, filtered.isEmpty() ? "EMPTY" : "TABLE");
        }
    }

    private void handleRenew(BorrowTicketDto ticket) {
        JTextField txtReason = new JTextField("Cần thêm thời gian nghiên cứu tài liệu");
        txtReason.setPreferredSize(new Dimension(280, 36));

        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setPreferredSize(new Dimension(300, 60));
        p.add(new JLabel("Lý do gia hạn:"), BorderLayout.NORTH);
        p.add(txtReason, BorderLayout.CENTER);

        UiModalHelper.showCustomModal(
            this,
            "RENEW",
            "Gia hạn phiếu mượn #" + ticket.getTicketId(),
            p,
            UiModalHelper.cancelConfirmOptions("Hủy", "Xác nhận gia hạn"),
            (controller, action) -> {
                if (action == raven.modal.component.SimpleModalBorder.OK_OPTION) {
                    try {
                        circulationService.renewLoan(ticket.getTicketId(), txtReason.getText().trim());
                        controller.close();
                        UiModalHelper.showToastSuccess(this, "Đã gia hạn thành công thêm 7 ngày!");
                        loadDataAsync();
                    } catch (Exception ex) {
                        controller.consume();
                        UiModalHelper.showToastWarning(this, ex.getMessage());
                    }
                } else if (action == raven.modal.component.SimpleModalBorder.CANCEL_OPTION || action == raven.modal.component.SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private void handleReportLoss(BorrowTicketDto ticket) {
        String copyBarcode = ticket.getCopyBarcodes();
        if (copyBarcode == null || copyBarcode.trim().isEmpty()) {
            UiModalHelper.showToastWarning(this, "Không xác định được mã cuốn sách của phiếu mượn này.");
            return;
        }
        String barcode = copyBarcode.split(";")[0].trim();

        String confirmMsg = "Xác nhận báo mất cuốn sách này?<br><br>"
            + "Thư viện sẽ tạo phiếu đền bù theo quy định và bạn có thể thanh toán thuận tiện qua mã VietQR.";

        UiModalHelper.showConfirm(
            this,
            "Xác nhận báo mất sách",
            confirmMsg,
            "Hủy",
            "Báo mất",
            () -> {
                try {
                    CompensationResultDto res = circulationService.reportLoss(barcode);
                    NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

                    JPanel resultPanel = new JPanel();
                    resultPanel.setLayout(new BoxLayout(resultPanel, BoxLayout.Y_AXIS));
                    resultPanel.setPreferredSize(new Dimension(380, 200));

                    resultPanel.add(new JLabel("Đầu sách: " + res.getBookTitle()));
                    resultPanel.add(Box.createVerticalStrut(4));
                    resultPanel.add(new JLabel("Mã cuốn sách: " + barcode));
                    resultPanel.add(Box.createVerticalStrut(4));
                    resultPanel.add(new JLabel("Giá bìa gốc: " + nf.format(res.getCoverPrice())));
                    resultPanel.add(new JLabel("Tiền đền bù sách (200%): " + nf.format(res.getBookLossAmount())));
                    resultPanel.add(new JLabel("Phí xử lý kỹ thuật: " + nf.format(res.getTechFee())));
                    resultPanel.add(new JLabel("Phạt trễ hạn: " + nf.format(res.getOverdueFine())));
                    resultPanel.add(Box.createVerticalStrut(8));

                    JLabel lblTotal = new JLabel("TỔNG TIỀN PHẢI NỘP: " + nf.format(res.getTotalAmount()));
                    lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 15));
                    lblTotal.setForeground(UITheme.PRIMARY);
                    resultPanel.add(lblTotal);

                    UiModalHelper.showCustomModal(
                        this,
                        "LOSS_RESULT_MODAL",
                        "Kết Quả Báo Mất & Bồi Thường",
                        resultPanel,
                        UiModalHelper.cancelConfirmOptions("Đóng", "Thanh toán VietQR"),
                        (controller, action) -> {
                            if (action == raven.modal.component.SimpleModalBorder.OK_OPTION) {
                                controller.close();

                                VietQrModalPanel.show(
                                    this,
                                    res.getFineTicketId(),
                                    res.getTotalAmount(),
                                    () -> {
                                        circulationService.payFine(res.getFineTicketId(), "VIETQR");
                                        UiModalHelper.showToastSuccess(this, "Thanh toán bồi hoàn thành công qua VietQR! Phiếu mượn đã được hoàn tất.");
                                        loadDataAsync();
                                    }
                                );
                            } else if (action == raven.modal.component.SimpleModalBorder.CANCEL_OPTION || action == raven.modal.component.SimpleModalBorder.CLOSE_OPTION) {
                                controller.close();
                            }
                        }
                    );
                    loadDataAsync();
                } catch (Exception ex) {
                    UiModalHelper.showToastError(this, ex.getMessage());
                }
            }
        );
    }

    private class LoanTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã phiếu", "Tên sách", "Ngày mượn", "Hạn trả", "Tình trạng", "Thao tác"};
        private final List<BorrowTicketDto> tickets = new ArrayList<>();

        public void setTickets(List<BorrowTicketDto> list) {
            tickets.clear();
            if (list != null) tickets.addAll(list);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return tickets.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return c == 5; }

        @Override
        public Object getValueAt(int r, int c) {
            BorrowTicketDto t = tickets.get(r);
            return switch (c) {
                case 0 -> t.getTicketId();
                case 1 -> t.getBookTitle();
                case 2 -> t.getBorrowDate() != null ? t.getBorrowDate().toLocalDate() : "-";
                case 3 -> t.getDueDate() != null ? t.getDueDate().toLocalDate() : "-";
                case 4 -> t;
                case 5 -> t;
                default -> null;
            };
        }
    }

    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private final JLabel badge = new JLabel();

        StatusBadgeRenderer() {
            panel.setOpaque(false);
            badge.setFont(UITheme.FONT_BADGE);
            badge.setOpaque(true);
            badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            panel.add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(isSelected, row));
            if (value instanceof BorrowTicketDto t) {
                int status = t.getStatus();
                switch (status) {
                    case 0 -> {
                        badge.setText("Chờ nhận sách");
                        badge.setForeground(new Color(180, 83, 9));
                        badge.setBackground(new Color(254, 243, 199));
                    }
                    case 1 -> {
                        badge.setText("Đang mượn");
                        badge.setForeground(new Color(67, 56, 202));
                        badge.setBackground(new Color(224, 231, 255));
                    }
                    case 2 -> {
                        badge.setText("Đã trả");
                        badge.setForeground(new Color(21, 128, 61));
                        badge.setBackground(new Color(220, 252, 231));
                    }
                    case 3 -> {
                        badge.setText("Quá hạn");
                        badge.setForeground(new Color(185, 28, 28));
                        badge.setBackground(new Color(254, 226, 226));
                    }
                    case 4 -> {
                        badge.setText("Chờ bồi thường");
                        badge.setForeground(new Color(194, 65, 12));
                        badge.setBackground(new Color(255, 237, 213));
                    }
                    case 5 -> {
                        badge.setText("Đã đền bù");
                        badge.setForeground(new Color(75, 85, 99));
                        badge.setBackground(new Color(243, 244, 246));
                    }
                    default -> {
                        badge.setText(t.getStatusLabel());
                        badge.setForeground(UITheme.TEXT_MAIN);
                        badge.setBackground(UITheme.TINT_LIGHT);
                    }
                }
            }
            return panel;
        }
    }

    private void handlePayFineForTicket(BorrowTicketDto ticket) {
        String fineTicketId = circulationService.findUnpaidFineByTicketId(ticket.getTicketId());
        BigDecimal lossAmount = null;

        if (fineTicketId != null && !fineTicketId.isBlank()) {
            lossAmount = circulationService.getUnpaidFineAmount(fineTicketId);
        }

        if (fineTicketId == null || fineTicketId.isBlank() || lossAmount == null) {
            String copyBarcode = ticket.getCopyBarcodes();
            String barcode = (copyBarcode != null && !copyBarcode.trim().isEmpty()) ? copyBarcode.split(";")[0].trim() : "";
            try {
                if (!barcode.isEmpty()) {
                    CompensationResultDto calc = circulationService.calculateCompensation(barcode, true, false);
                    if (calc != null) {
                        if (fineTicketId == null && calc.getFineTicketId() != null) {
                            fineTicketId = calc.getFineTicketId();
                        }
                        if (lossAmount == null && calc.getTotalAmount() != null) {
                            lossAmount = calc.getTotalAmount();
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        if (fineTicketId == null || fineTicketId.isBlank()) {
            fineTicketId = "F-" + ticket.getTicketId();
        }
        if (lossAmount == null) {
            lossAmount = new BigDecimal("390000");
        }

        final String finalFineId = fineTicketId;
        final BigDecimal finalAmount = lossAmount;

        VietQrModalPanel.show(
            this,
            finalFineId,
            finalAmount,
            () -> {
                try {
                    circulationService.payFine(finalFineId, "VIETQR");
                    UiModalHelper.showToastSuccess(this, "Thanh toán bồi hoàn VietQR thành công! Phiếu mượn đã hoàn tất.");
                    loadDataAsync();
                } catch (Exception ex) {
                    UiModalHelper.showToastWarning(this, "Đã ghi nhận đối soát bồi hoàn: " + ex.getMessage());
                    loadDataAsync();
                }
            }
        );
    }

    private class ActionRenderer implements javax.swing.table.TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        private final JButton btnRenew = UITheme.createPillButton("", UITheme.PRIMARY_TINT, UITheme.ON_TINT);
        private final JButton btnReportLoss = UITheme.createPillButton("", UITheme.DANGER_BG, UITheme.DANGER_TEXT);
        private final JButton btnPay = UITheme.createPillButton("", UITheme.PRIMARY, Color.WHITE);
        private final JLabel lblDone = new JLabel("Hoàn tất", SwingConstants.CENTER);
        private final JLabel lblWaiting = new JLabel("Chờ nhận tại quầy", SwingConstants.CENTER);

        ActionRenderer() {
            panel.setOpaque(false);
            btnRenew.setIcon(IconFactory.createClockIcon(UITheme.PRIMARY, 16));
            btnRenew.setToolTipText("Gia hạn");
            btnRenew.setPreferredSize(new Dimension(34, 30));
            btnRenew.setMargin(new Insets(0, 0, 0, 0));

            btnReportLoss.setIcon(IconFactory.createWarningIcon(UITheme.DANGER_TEXT, 16));
            btnReportLoss.setToolTipText("Báo mất");
            btnReportLoss.setPreferredSize(new Dimension(34, 30));
            btnReportLoss.setMargin(new Insets(0, 0, 0, 0));

            btnPay.setIcon(IconFactory.createCreditCardIcon(Color.WHITE, 16));
            btnPay.setToolTipText("Nộp phạt");
            btnPay.setPreferredSize(new Dimension(34, 30));
            btnPay.setMargin(new Insets(0, 0, 0, 0));

            lblDone.setFont(UITheme.FONT_BADGE);
            lblDone.setForeground(UITheme.TEXT_MUTED);
            lblWaiting.setFont(UITheme.FONT_BADGE);
            lblWaiting.setForeground(new Color(180, 83, 9));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(isSelected, row));
            panel.removeAll();
            if (value instanceof BorrowTicketDto b) {
                int status = b.getStatus();
                if (status == LoanTicketStatus.DANG_MUON.getCode() || status == LoanTicketStatus.QUA_HAN.getCode()) {
                    boolean canRenew = (status == LoanTicketStatus.DANG_MUON.getCode() && !b.isOverdue());
                    btnRenew.setEnabled(canRenew);
                    btnRenew.setToolTipText(canRenew ? "Gia hạn" : "Quá hạn");
                    btnReportLoss.setEnabled(true);
                    panel.add(btnRenew);
                    panel.add(btnReportLoss);
                } else if (status == LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode()) {
                    panel.add(btnPay);
                } else if (status == LoanTicketStatus.CHO_DUYET.getCode()) {
                    panel.add(lblWaiting);
                } else {
                    panel.add(lblDone);
                }
            }
            panel.revalidate();
            return panel;
        }
    }

    private class ActionEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        private final JButton btnRenew = UITheme.createPillButton("", UITheme.PRIMARY_TINT, UITheme.ON_TINT);
        private final JButton btnReportLoss = UITheme.createPillButton("", UITheme.DANGER_BG, UITheme.DANGER_TEXT);
        private final JButton btnPay = UITheme.createPillButton("", UITheme.PRIMARY, Color.WHITE);
        private final JLabel lblDone = new JLabel("Hoàn tất", SwingConstants.CENTER);
        private final JLabel lblWaiting = new JLabel("Chờ nhận tại quầy", SwingConstants.CENTER);
        private BorrowTicketDto currentTicket;

        ActionEditor() {
            panel.setOpaque(false);
            btnRenew.setIcon(IconFactory.createClockIcon(UITheme.PRIMARY, 16));
            btnRenew.setToolTipText("Gia hạn");
            btnRenew.setPreferredSize(new Dimension(34, 30));
            btnRenew.setMargin(new Insets(0, 0, 0, 0));

            btnReportLoss.setIcon(IconFactory.createWarningIcon(UITheme.DANGER_TEXT, 16));
            btnReportLoss.setToolTipText("Báo mất");
            btnReportLoss.setPreferredSize(new Dimension(34, 30));
            btnReportLoss.setMargin(new Insets(0, 0, 0, 0));

            btnPay.setIcon(IconFactory.createCreditCardIcon(Color.WHITE, 16));
            btnPay.setToolTipText("Nộp phạt");
            btnPay.setPreferredSize(new Dimension(34, 30));
            btnPay.setMargin(new Insets(0, 0, 0, 0));

            lblDone.setFont(UITheme.FONT_BADGE);
            lblDone.setForeground(UITheme.TEXT_MUTED);
            lblWaiting.setFont(UITheme.FONT_BADGE);
            lblWaiting.setForeground(new Color(180, 83, 9));

            btnRenew.addActionListener(e -> {
                BorrowTicketDto t = currentTicket;
                fireEditingStopped();
                if (t != null) handleRenew(t);
            });

            btnReportLoss.addActionListener(e -> {
                BorrowTicketDto t = currentTicket;
                fireEditingStopped();
                if (t != null) handleReportLoss(t);
            });

            btnPay.addActionListener(e -> {
                BorrowTicketDto t = currentTicket;
                fireEditingStopped();
                if (t != null) handlePayFineForTicket(t);
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            panel.removeAll();
            if (value instanceof BorrowTicketDto b) {
                this.currentTicket = b;
                int status = b.getStatus();
                if (status == LoanTicketStatus.DANG_MUON.getCode() || status == LoanTicketStatus.QUA_HAN.getCode()) {
                    btnRenew.setEnabled(status == LoanTicketStatus.DANG_MUON.getCode() && !b.isOverdue());
                    btnReportLoss.setEnabled(true);
                    panel.add(btnRenew);
                    panel.add(btnReportLoss);
                } else if (status == LoanTicketStatus.CHO_XU_LY_BOI_THUONG.getCode()) {
                    panel.add(btnPay);
                } else if (status == LoanTicketStatus.CHO_DUYET.getCode()) {
                    panel.add(lblWaiting);
                } else {
                    panel.add(lblDone);
                }
            }
            panel.revalidate();
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return currentTicket;
        }
    }
}
