package com.ximilib.presentation.view;

import com.ximilib.application.dto.PatronDto;
import com.ximilib.application.service.AuthenticationService;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PatronManagementView extends BaseViewPanel {

    private final AuthenticationService authService;
    private final PatronTableModel tableModel = new PatronTableModel();
    private JTable patronTable;
    private SearchField txtSearch;
    private JComboBox<String> cmbStatusFilter;
    private CardLayout tableCardLayout;
    private JPanel tableCardPanel;
    private final List<PatronDto> allLoadedPatrons = new ArrayList<>();

    public PatronManagementView() {
        this(AppContainer.getInstance().getAuthenticationService());
    }

    public PatronManagementView(AuthenticationService service) {
        this.authService = service != null ? service : AppContainer.getInstance().getAuthenticationService();
        initUI();
        loadPatronsAsync("");
    }

    private void initUI() {
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        searchBox.setOpaque(false);
        txtSearch = new SearchField("Tìm theo tên, email, số thẻ...");
        txtSearch.setPreferredSize(new Dimension(250, 36));
        bindDebouncedSearch(txtSearch, 300, () -> loadPatronsAsync(txtSearch.getText().trim()));

        cmbStatusFilter = new JComboBox<>(new String[]{"Tất cả thẻ", "Hoạt động", "Hết hạn", "Bị khóa", "Chưa cấp"});
        cmbStatusFilter.setFont(UITheme.FONT_REGULAR);
        cmbStatusFilter.setPreferredSize(new Dimension(135, 36));
        cmbStatusFilter.addActionListener(e -> applyStatusFilter());

        searchBox.add(txtSearch);
        searchBox.add(cmbStatusFilter);

        add(createHeader("Trang chủ", "Hồ sơ độc giả & Quản lý thẻ",
            "Danh sách bạn đọc đã đăng ký tài khoản và thông tin thẻ thư viện điện tử", searchBox), BorderLayout.NORTH);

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

        patronTable = new JTable(tableModel);
        patronTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scroll = styleStandardTable(patronTable, 48, 4);
        enableJumpToItem(patronTable, 0);

        patronTable.getColumnModel().getColumn(0).setPreferredWidth(220);
        patronTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        patronTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        patronTable.getColumnModel().getColumn(3).setPreferredWidth(130);
        patronTable.getColumnModel().getColumn(4).setPreferredWidth(160);

        patronTable.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        patronTable.getColumnModel().getColumn(4).setCellRenderer(new PatronActionRenderer());
        patronTable.getColumnModel().getColumn(4).setCellEditor(new PatronActionEditor());

        tableCardLayout = new CardLayout();
        tableCardPanel = new JPanel(tableCardLayout);
        tableCardPanel.setOpaque(false);
        tableCardPanel.add(scroll, "TABLE");
        tableCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            120,
            "Không tìm thấy bạn đọc phù hợp",
            "Hãy thử từ khóa khác hoặc đặt lại bộ lọc trạng thái thẻ."
        ), "EMPTY");

        card.add(tableCardPanel, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        main.add(card, BorderLayout.CENTER);

        add(main, BorderLayout.CENTER);
    }

    private void loadPatronsAsync(String keyword) {
        SwingWorker<List<PatronDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<PatronDto> doInBackground() {
                return authService.searchPatrons(keyword);
            }

            @Override
            protected void done() {
                try {
                    List<PatronDto> list = get();
                    allLoadedPatrons.clear();
                    if (list != null) allLoadedPatrons.addAll(list);
                    SwingUtilities.invokeLater(() -> applyStatusFilter());
                } catch (Exception ex) {
                    UiModalHelper.showToastError(PatronManagementView.this, "Lỗi tải bạn đọc: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void applyStatusFilter() {
        int idx = (cmbStatusFilter != null) ? cmbStatusFilter.getSelectedIndex() : 0;
        if (idx == 0) {
            tableModel.setPatrons(allLoadedPatrons);
        } else {
            List<PatronDto> filtered = new ArrayList<>();
            for (PatronDto p : allLoadedPatrons) {
                String st = tableModel.resolveStatusLabel(p);
                if ((idx == 1 && "Hoạt động".equals(st))
                        || (idx == 2 && "Hết hạn".equals(st))
                        || (idx == 3 && "Bị khóa".equals(st))
                        || (idx == 4 && "Chưa cấp".equals(st))) {
                    filtered.add(p);
                }
            }
            tableModel.setPatrons(filtered);
        }
        if (tableCardLayout != null && tableCardPanel != null) {
            tableCardLayout.show(tableCardPanel, tableModel.getRowCount() == 0 ? "EMPTY" : "TABLE");
        }
    }

    private void toggleLockCard(PatronDto patron) {
        boolean isLocked = "KHOA".equalsIgnoreCase(patron.getCardStatus()) || "0".equals(patron.getCardStatus());
        String newStatus = isLocked ? "HOAT_DONG" : "KHOA";
        String prompt = isLocked ? ("Mở khóa thẻ " + patron.getCardNumber() + "?") : ("Khóa thẻ " + patron.getCardNumber() + "?");

        UiModalHelper.showConfirm(this, "Xác nhận", prompt, "Hủy", isLocked ? "Mở khóa" : "Khóa thẻ", () -> {
            try {
                authService.updateCardStatus(patron.getCardNumber(), newStatus);
                UiModalHelper.showToastSuccess(this, "Đã cập nhật trạng thái thẻ thành công!");
                loadPatronsAsync(txtSearch.getText().trim());
            } catch (Exception ex) {
                UiModalHelper.showToastError(this, "Lỗi cập nhật thẻ: " + ex.getMessage());
            }
        });
    }

    private void extendCard(PatronDto patron) {
        UiModalHelper.showConfirm(this, "Gia hạn thẻ", "Gia hạn thẻ " + patron.getCardNumber() + " thêm 365 ngày?", "Hủy", "Gia hạn", () -> {
            try {
                authService.extendCardValidity(patron.getCardNumber(), 365);
                UiModalHelper.showToastSuccess(this, "Đã gia hạn thẻ thêm 365 ngày thành công!");
                loadPatronsAsync(txtSearch.getText().trim());
            } catch (Exception ex) {
                UiModalHelper.showToastError(this, "Lỗi gia hạn thẻ: " + ex.getMessage());
            }
        });
    }

    private void showEditPatronModal(PatronDto patron) {
        if (patron == null) return;
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setPreferredSize(new Dimension(420, 260));

        JLabel lblName = new JLabel(patron.getFullName());
        JLabel lblEmail = new JLabel(patron.getEmail() != null ? patron.getEmail() : "-");
        JLabel lblCard = new JLabel(patron.getCardNumber() != null ? patron.getCardNumber() : "Chưa cấp");
        JLabel lblExpiry = new JLabel(patron.getExpiryDate() != null ? patron.getExpiryDate().toString() : "-");
        boolean isLocked = "KHOA".equalsIgnoreCase(patron.getCardStatus()) || "0".equals(patron.getCardStatus());
        JLabel lblStatus = new JLabel(isLocked ? "Bị khóa" : "Hoạt động");
        lblStatus.setFont(UITheme.FONT_BOLD);
        lblStatus.setForeground(isLocked ? UITheme.DANGER_TEXT : UITheme.SUCCESS_TEXT);

        form.add(new JLabel("Họ và tên:"));
        form.add(lblName);
        form.add(new JLabel("Email:"));
        form.add(lblEmail);
        form.add(new JLabel("Số thẻ:"));
        form.add(lblCard);
        form.add(new JLabel("Hạn thẻ:"));
        form.add(lblExpiry);
        form.add(new JLabel("Trạng thái thẻ:"));
        form.add(lblStatus);

        JButton btnDelete = UITheme.createPillButton("Vô hiệu hóa hồ sơ", UITheme.DANGER_BG, UITheme.DANGER_TEXT);
        btnDelete.addActionListener(e -> {
            UiModalHelper.closeModal("PATRON_EDIT");
            UiModalHelper.showConfirm(this, "Xác nhận", "Vô hiệu hóa bạn đọc " + patron.getFullName() + "?", "Hủy", "Vô hiệu hóa", () -> {
                try {
                    authService.toggleUserStatus(patron.getUserId(), false);
                    UiModalHelper.showToastSuccess(this, "Đã cập nhật trạng thái hồ sơ!");
                    loadPatronsAsync(txtSearch.getText().trim());
                } catch (Exception ex) {
                    UiModalHelper.showToastError(this, "Lỗi vô hiệu hóa hồ sơ: " + ex.getMessage());
                }
            });
        });
        form.add(new JLabel("Thao tác nâng cao:"));
        form.add(btnDelete);

        UiModalHelper.showCustomModal(
            this,
            "PATRON_EDIT",
            "Chi tiết hồ sơ độc giả",
            form,
            raven.modal.component.SimpleModalBorder.CLOSE_OPTION,
            (controller, action) -> controller.close()
        );
    }

    private class PatronTableModel extends AbstractTableModel {
        private final String[] cols = {"Họ và tên", "Email", "Hạn thẻ", "Trạng thái", "Thao tác"};
        private final List<PatronDto> patrons = new ArrayList<>();

        public void setPatrons(List<PatronDto> list) {
            patrons.clear();
            if (list != null) patrons.addAll(list);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return patrons.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return c == 4; }

        public String resolveStatusLabel(PatronDto p) {
            if ("CHUA_CAP".equalsIgnoreCase(p.getCardStatus())) return "Chưa cấp";
            if ("HOAT_DONG".equalsIgnoreCase(p.getCardStatus()) || "1".equals(p.getCardStatus())) {
                return p.isExpired() ? "Hết hạn" : "Hoạt động";
            }
            return "Bị khóa";
        }

        @Override
        public Object getValueAt(int r, int c) {
            PatronDto p = patrons.get(r);
            return switch (c) {
                case 0 -> p.getFullName();
                case 1 -> p.getEmail();
                case 2 -> p.getExpiryDate() != null ? p.getExpiryDate() : "-";
                case 3 -> resolveStatusLabel(p);
                case 4 -> p;
                default -> null;
            };
        }
    }

    private class PatronActionRenderer implements javax.swing.table.TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        private final JButton btnLock = new JButton();
        private final JButton btnExtend = new JButton();
        private final JButton btnEdit = new JButton();

        PatronActionRenderer() {
            panel.setOpaque(false);
            styleIconButton(btnLock, UITheme.SUCCESS_BG, "Khóa/Mở khóa thẻ");
            styleIconButton(btnExtend, UITheme.SUCCESS_BG, "Gia hạn thẻ (+365 ngày)");
            styleIconButton(btnEdit, UITheme.TINT, "Chỉnh sửa & Chi tiết hồ sơ");
            panel.add(btnLock);
            panel.add(btnExtend);
            panel.add(btnEdit);
        }

        private void styleIconButton(JButton btn, Color bg, String tooltip) {
            btn.setPreferredSize(new Dimension(32, 32));
            btn.setBackground(bg);
            btn.setToolTipText(tooltip);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(s, r));
            if (v instanceof PatronDto p) {
                boolean isLocked = "KHOA".equalsIgnoreCase(p.getCardStatus()) || "0".equals(p.getCardStatus());
                boolean noCard = "CHUA_CAP".equalsIgnoreCase(p.getCardStatus());
                btnLock.setEnabled(!noCard);
                btnExtend.setEnabled(!noCard);
                btnLock.setIcon(isLocked
                    ? IconFactory.createLockIcon(UITheme.DANGER_TEXT, 16)
                    : IconFactory.createUnlockIcon(UITheme.SUCCESS_TEXT, 16));
                btnLock.setBackground(isLocked ? UITheme.DANGER_BG : UITheme.SUCCESS_BG);
                btnLock.setToolTipText(noCard ? "Chưa cấp thẻ" : (isLocked ? "Mở khóa thẻ" : "Khóa thẻ"));
                btnExtend.setToolTipText(noCard ? "Chưa cấp thẻ" : "Gia hạn thẻ");
                btnExtend.setIcon(IconFactory.createClockIcon(noCard ? UITheme.TEXT_MUTED : UITheme.SUCCESS_TEXT, 16));
                btnEdit.setIcon(IconFactory.createEditIcon(UITheme.PRIMARY, 16));
            }
            return panel;
        }
    }

    private class PatronActionEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        private final JButton btnLock = new JButton();
        private final JButton btnExtend = new JButton();
        private final JButton btnEdit = new JButton();
        private PatronDto editingPatron;

        PatronActionEditor() {
            panel.setOpaque(false);
            styleIconButton(btnLock, UITheme.SUCCESS_BG, "Khóa/Mở khóa thẻ");
            styleIconButton(btnExtend, UITheme.SUCCESS_BG, "Gia hạn thẻ (+365 ngày)");
            styleIconButton(btnEdit, UITheme.TINT, "Chỉnh sửa & Chi tiết hồ sơ");

            btnLock.addActionListener(e -> {
                PatronDto p = editingPatron;
                fireEditingStopped();
                if (p != null) {
                    SwingUtilities.invokeLater(() -> toggleLockCard(p));
                }
            });
            btnExtend.addActionListener(e -> {
                PatronDto p = editingPatron;
                fireEditingStopped();
                if (p != null) {
                    SwingUtilities.invokeLater(() -> extendCard(p));
                }
            });
            btnEdit.addActionListener(e -> {
                PatronDto p = editingPatron;
                fireEditingStopped();
                if (p != null) {
                    SwingUtilities.invokeLater(() -> showEditPatronModal(p));
                }
            });

            panel.add(btnLock);
            panel.add(btnExtend);
            panel.add(btnEdit);
        }

        private void styleIconButton(JButton btn, Color bg, String tooltip) {
            btn.setPreferredSize(new Dimension(32, 32));
            btn.setBackground(bg);
            btn.setToolTipText(tooltip);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            if (v instanceof PatronDto p) {
                editingPatron = p;
                boolean isLocked = "KHOA".equalsIgnoreCase(p.getCardStatus()) || "0".equals(p.getCardStatus());
                boolean noCard = "CHUA_CAP".equalsIgnoreCase(p.getCardStatus());
                btnLock.setEnabled(!noCard);
                btnExtend.setEnabled(!noCard);
                btnLock.setIcon(isLocked
                    ? IconFactory.createLockIcon(UITheme.DANGER_TEXT, 16)
                    : IconFactory.createUnlockIcon(UITheme.SUCCESS_TEXT, 16));
                btnLock.setBackground(isLocked ? UITheme.DANGER_BG : UITheme.SUCCESS_BG);
                btnExtend.setIcon(IconFactory.createClockIcon(noCard ? UITheme.TEXT_MUTED : UITheme.SUCCESS_TEXT, 16));
                btnEdit.setIcon(IconFactory.createEditIcon(UITheme.PRIMARY, 16));
            } else {
                editingPatron = null;
            }
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return editingPatron;
        }
    }

    private static class StatusBadgeRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setBackground(UITheme.getStripedRowBg(isSelected, row));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            String val = (value != null) ? value.toString() : "";
            if ("Hoạt động".equalsIgnoreCase(val)) {
                lbl.setForeground(UITheme.SUCCESS_TEXT);
            } else if ("Hết hạn".equalsIgnoreCase(val)) {
                lbl.setForeground(UITheme.WARNING_TEXT);
            } else {
                lbl.setForeground(UITheme.DANGER_TEXT);
            }
            lbl.setFont(UITheme.FONT_BOLD);
            return lbl;
        }
    }
}
