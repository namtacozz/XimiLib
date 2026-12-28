package com.ximilib.presentation.view;

import com.ximilib.application.dto.UserAccountDto;
import com.ximilib.application.service.AuthenticationService;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.PasswordPolicyChecklist;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;
import raven.modal.component.SimpleModalBorder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class UserRoleManagementView extends BaseViewPanel {

    private final AuthenticationService authService;
    private final UserTableModel tableModel = new UserTableModel();
    private JTable userTable;
    private SearchField txtSearch;
    private JComboBox<String> cmbRoleFilter;
    private CardLayout tableCardLayout;
    private JPanel tableCardPanel;

    private JLabel lblTotalUsers;
    private JLabel lblTotalAdmins;
    private JLabel lblTotalLibrarians;
    private JLabel lblTotalReaders;

    public UserRoleManagementView() {
        this(AppContainer.getInstance().getAuthenticationService());
    }

    public UserRoleManagementView(AuthenticationService service) {
        this.authService = service != null ? service : AppContainer.getInstance().getAuthenticationService();
        initUI();
        loadUsersAsync();
    }

    private void initUI() {
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setOpaque(false);
        topContainer.add(createHeaderSection());
        topContainer.add(Box.createVerticalStrut(14));
        topContainer.add(createKpiSection());
        topContainer.add(Box.createVerticalStrut(14));

        add(topContainer, BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);
    }

    private JPanel createHeaderSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JPanel lblBreadcrumb = createBreadcrumbBar("Trang chủ", "Quản lý tài khoản & Phân quyền", null);
        lblBreadcrumb.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitle = new JLabel("Quản Lý Tài Khoản & Phân Quyền Hệ Thống (RBAC)");
        lblTitle.setFont(UITheme.FONT_TITLE_LARGE);
        lblTitle.setForeground(UITheme.TEXT_MAIN);

        JLabel lblSub = new JLabel("Quản trị danh mục tài khoản Quản trị viên, Thủ thư, Độc giả và điều chỉnh quyền truy cập hệ thống");
        lblSub.setFont(UITheme.FONT_SMALL);
        lblSub.setForeground(UITheme.TEXT_MUTED);

        titleBox.add(lblBreadcrumb);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(lblSub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnRefresh = new JButton(IconFactory.createRefreshIcon(UITheme.TEXT_MAIN, 16));
        btnRefresh.setPreferredSize(new Dimension(38, 38));
        btnRefresh.setBackground(UITheme.BG_LIGHT);
        btnRefresh.setToolTipText("Làm mới");
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        btnRefresh.addActionListener(e -> loadUsersAsync());

        JButton btnAddStaff = UITheme.createPillButton("+ Thêm nhân viên", UITheme.PRIMARY, Color.WHITE);
        btnAddStaff.setIcon(IconFactory.createAddUserIcon(Color.WHITE, 16));
        btnAddStaff.setPreferredSize(new Dimension(188, 38));
        btnAddStaff.setMargin(new Insets(6, 12, 6, 12));
        btnAddStaff.setToolTipText("Thêm nhân viên");
        btnAddStaff.addActionListener(e -> showCreateStaffModal());

        actions.add(btnRefresh);
        actions.add(btnAddStaff);

        panel.add(titleBox, BorderLayout.WEST);
        panel.add(actions, BorderLayout.EAST);
        return panel;
    }

    private JPanel createKpiSection() {
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));

        lblTotalUsers = new JLabel("0", SwingConstants.CENTER);
        lblTotalAdmins = new JLabel("0", SwingConstants.CENTER);
        lblTotalLibrarians = new JLabel("0", SwingConstants.CENTER);
        lblTotalReaders = new JLabel("0", SwingConstants.CENTER);

        kpiRow.add(createMiniKpiCard("Tổng tài khoản", lblTotalUsers, UITheme.TEXT_MAIN));
        kpiRow.add(createMiniKpiCard("Quản trị viên (Admin)", lblTotalAdmins, UITheme.PURPLE_TEXT));
        kpiRow.add(createMiniKpiCard("Thủ thư (Librarian)", lblTotalLibrarians, UITheme.PRIMARY));
        kpiRow.add(createMiniKpiCard("Độc giả (Reader)", lblTotalReaders, new Color(37, 99, 235)));

        return kpiRow;
    }

    @Override
    protected JPanel createMiniKpiCard(String label, JLabel valLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UITheme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_BADGE);
        lbl.setForeground(UITheme.TEXT_MUTED);

        valLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        valLabel.setForeground(accentColor);

        card.add(lbl, BorderLayout.NORTH);
        card.add(valLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createTableCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(UITheme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 18, 18, 18));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftFilters.setOpaque(false);

        txtSearch = new SearchField("Tìm kiếm theo tên đăng nhập, họ tên, email, SĐT...");
        txtSearch.setPreferredSize(new Dimension(340, 36));
        bindDebouncedSearch(txtSearch, 300, this::loadUsersAsync);

        cmbRoleFilter = new JComboBox<>(new String[]{"Tất cả vai trò", "ADMIN (Quản trị viên)", "LIBRARIAN (Thủ thư)", "READER (Độc giả)"});
        cmbRoleFilter.setFont(UITheme.FONT_REGULAR);
        cmbRoleFilter.setPreferredSize(new Dimension(190, 36));
        cmbRoleFilter.addActionListener(e -> loadUsersAsync());

        leftFilters.add(txtSearch);
        leftFilters.add(cmbRoleFilter);
        toolbar.add(leftFilters, BorderLayout.WEST);

        card.add(toolbar, BorderLayout.NORTH);

        userTable = new JTable(tableModel);
        userTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scroll = styleStandardTable(userTable, 46, 6);

        userTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        userTable.getColumnModel().getColumn(1).setPreferredWidth(130);
        userTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        userTable.getColumnModel().getColumn(3).setPreferredWidth(180);
        userTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        userTable.getColumnModel().getColumn(5).setPreferredWidth(110);
        userTable.getColumnModel().getColumn(6).setPreferredWidth(150);

        userTable.getColumnModel().getColumn(0).setCellRenderer(new RoleBadgeRenderer());
        userTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        userTable.getColumnModel().getColumn(6).setCellRenderer(new ActionCellEditor());
        userTable.getColumnModel().getColumn(6).setCellEditor(new ActionCellEditor());

        tableCardLayout = new CardLayout();
        tableCardPanel = new JPanel(tableCardLayout);
        tableCardPanel.setOpaque(false);
        tableCardPanel.add(scroll, "TABLE");
        tableCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            110,
            "Không tìm thấy tài khoản nào",
            "Thử thay đổi từ khóa hoặc chọn vai trò khác."
        ), "EMPTY");

        card.add(tableCardPanel, BorderLayout.CENTER);
        return card;
    }

    private void loadUsersAsync() {
        String keyword = (txtSearch != null) ? txtSearch.getText().trim() : "";
        String roleFilter = "ALL";
        if (cmbRoleFilter != null) {
            int sel = cmbRoleFilter.getSelectedIndex();
            if (sel == 1) roleFilter = "ADMIN";
            else if (sel == 2) roleFilter = "LIBRARIAN";
            else if (sel == 3) roleFilter = "READER";
        }

        final String kw = keyword;
        final String rf = roleFilter;

        SwingWorker<List<UserAccountDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<UserAccountDto> doInBackground() {
                return authService.getAllUsers(kw, rf);
            }

            @Override
            protected void done() {
                try {
                    List<UserAccountDto> list = get();
                    tableModel.setUsers(list);
                    if (tableCardLayout != null && tableCardPanel != null) {
                        tableCardLayout.show(tableCardPanel, list.isEmpty() ? "EMPTY" : "TABLE");
                    }

                    int total = list.size();
                    long admins = 0;
                    long librarians = 0;
                    long readers = 0;
                    for (UserAccountDto u : list) {
                        if ("ADMIN".equalsIgnoreCase(u.getRoleCode())) {
                            admins++;
                        } else if ("LIBRARIAN".equalsIgnoreCase(u.getRoleCode())) {
                            librarians++;
                        } else if ("READER".equalsIgnoreCase(u.getRoleCode())) {
                            readers++;
                        }
                    }

                    lblTotalUsers.setText(String.valueOf(total));
                    lblTotalAdmins.setText(String.valueOf(admins));
                    lblTotalLibrarians.setText(String.valueOf(librarians));
                    lblTotalReaders.setText(String.valueOf(readers));
                } catch (Exception ex) {
                    UiModalHelper.showToastError(UserRoleManagementView.this, "Lỗi tải danh sách người dùng: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void showCreateStaffModal() {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setPreferredSize(new Dimension(440, 345));

        JPanel form = new JPanel(new GridLayout(6, 2, 10, 8));
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtUser = new JTextField();
        JPasswordField txtPass = new JPasswordField();
        JTextField txtName = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtPhone = new JTextField();
        JComboBox<String> cmbRole = new JComboBox<>(new String[]{"Thủ Thư (LIBRARIAN)", "Quản Trị Viên (ADMIN)"});

        txtUser.putClientProperty("JTextField.placeholderText", "VD: thuthu.lan");
        txtPass.putClientProperty("JTextField.placeholderText", "Tối thiểu 8 ký tự, chữ hoa, số");
        txtName.putClientProperty("JTextField.placeholderText", "Họ và tên đầy đủ");

        PasswordPolicyChecklist checklist = new PasswordPolicyChecklist();
        checklist.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtPass.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtPass.getPassword())); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtPass.getPassword())); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtPass.getPassword())); }
        });

        JLabel lblErr = UITheme.createInlineErrorLabel();
        lblErr.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(new JLabel("Tên đăng nhập:"));
        form.add(txtUser);
        form.add(new JLabel("Mật khẩu ban đầu:"));
        form.add(txtPass);
        form.add(new JLabel("Họ và tên:"));
        form.add(txtName);
        form.add(new JLabel("Email liên hệ:"));
        form.add(txtEmail);
        form.add(new JLabel("Số điện thoại:"));
        form.add(txtPhone);
        form.add(new JLabel("Vai trò phân quyền:"));
        form.add(cmbRole);

        wrap.add(form);
        wrap.add(Box.createVerticalStrut(6));
        wrap.add(checklist);
        wrap.add(Box.createVerticalStrut(4));
        wrap.add(lblErr);

        UiModalHelper.showCustomModal(
            this,
            "CREATE_STAFF_MODAL",
            "Cấp Tài Khoản Nhân Viên Thư Viện Mới",
            wrap,
            UiModalHelper.cancelConfirmOptions("Hủy", "Tạo tài khoản"),
            (controller, action) -> {
                if (action == SimpleModalBorder.OK_OPTION) {
                    String username = txtUser.getText().trim();
                    String rawPass = new String(txtPass.getPassword()).trim();
                    String name = txtName.getText().trim();
                    String email = txtEmail.getText().trim();
                    String phone = txtPhone.getText().trim();
                    String role = (cmbRole.getSelectedIndex() == 0) ? "LIBRARIAN" : "ADMIN";

                    UITheme.setFieldError(txtUser, lblErr, null);
                    UITheme.setFieldError(txtPass, null, null);
                    UITheme.setFieldError(txtName, null, null);
                    if (username.isEmpty() || rawPass.isEmpty() || name.isEmpty()) {
                        controller.consume();
                        UITheme.setFieldError(username.isEmpty() ? txtUser : (rawPass.isEmpty() ? txtPass : txtName),
                            lblErr, "Vui lòng nhập đầy đủ Tên đăng nhập, Mật khẩu và Họ tên.");
                        return;
                    }
                    if (!checklist.isAllSatisfied()) {
                        controller.consume();
                        UITheme.setFieldError(txtPass, lblErr, "Mật khẩu chưa đáp ứng đủ 4 tiêu chuẩn bảo mật.");
                        return;
                    }

                    try {
                        authService.createUserAccount(username, rawPass, name, email, phone, role);
                        controller.close();
                        UiModalHelper.showToastSuccess(this, "Cấp tài khoản nhân viên thành công!");
                        loadUsersAsync();
                    } catch (Exception ex) {
                        controller.consume();
                        UITheme.setFieldError(null, lblErr, ex.getMessage());
                    }
                } else if (action == SimpleModalBorder.CANCEL_OPTION || action == SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private void handleRoleChange(UserAccountDto user) {
        String[] options = {"Quản Trị Viên (ADMIN)", "Thủ Thư (LIBRARIAN)", "Độc Giả (READER)"};
        int currentIdx = "ADMIN".equalsIgnoreCase(user.getRoleCode()) ? 0 : ("LIBRARIAN".equalsIgnoreCase(user.getRoleCode()) ? 1 : 2);

        JComboBox<String> cmb = new JComboBox<>(options);
        cmb.setSelectedIndex(currentIdx);

        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setPreferredSize(new Dimension(320, 60));
        p.add(new JLabel("Chọn vai trò mới cho tài khoản [" + user.getUsername() + "]:"), BorderLayout.NORTH);
        p.add(cmb, BorderLayout.CENTER);

        UiModalHelper.showCustomModal(
            this,
            "CHANGE_ROLE_MODAL",
            "Phân Quyền Vai Trò RBAC",
            p,
            UiModalHelper.cancelConfirmOptions("Hủy", "Lưu vai trò"),
            (controller, action) -> {
                if (action == SimpleModalBorder.OK_OPTION) {
                    int sel = cmb.getSelectedIndex();
                    String newRole = (sel == 0) ? "ADMIN" : (sel == 1 ? "LIBRARIAN" : "READER");
                    try {
                        authService.updateUserRole(user.getUserId(), newRole);
                        controller.close();
                        UiModalHelper.showToastSuccess(this, "Đã cập nhật vai trò thành công!");
                        loadUsersAsync();
                    } catch (Exception ex) {
                        controller.consume();
                        UiModalHelper.showToastError(this, ex.getMessage());
                    }
                } else if (action == SimpleModalBorder.CANCEL_OPTION || action == SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private void handleToggleStatus(UserAccountDto user) {
        boolean nextState = !user.isActive();
        String actionPrompt = nextState ? "Mở khóa" : "Khóa";
        UiModalHelper.showConfirm(
            this,
            "Xác nhận thay đổi trạng thái",
            "Bạn có chắc muốn " + actionPrompt + " tài khoản [" + user.getUsername() + "] không?",
            "Hủy",
            actionPrompt,
            () -> {
                try {
                    authService.toggleUserStatus(user.getUserId(), nextState);
                    UiModalHelper.showToastSuccess(this, "Đã " + actionPrompt.toLowerCase() + " tài khoản thành công!");
                    loadUsersAsync();
                } catch (Exception ex) {
                    UiModalHelper.showToastError(this, ex.getMessage());
                }
            }
        );
    }

    private void handleResetPassword(UserAccountDto user) {
        JPasswordField txtNewPass = new JPasswordField();
        txtNewPass.putClientProperty("JTextField.placeholderText", "Nhập mật khẩu mới...");
        PasswordPolicyChecklist checklist = new PasswordPolicyChecklist();
        txtNewPass.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtNewPass.getPassword())); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtNewPass.getPassword())); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { checklist.updatePassword(new String(txtNewPass.getPassword())); }
        });
        JLabel lblErr = UITheme.createInlineErrorLabel();

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(350, 145));
        JLabel lbl = new JLabel("Nhập mật khẩu mới cho [" + user.getUsername() + "]:");
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtNewPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtNewPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        checklist.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblErr.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(6));
        p.add(txtNewPass);
        p.add(Box.createVerticalStrut(6));
        p.add(checklist);
        p.add(Box.createVerticalStrut(4));
        p.add(lblErr);

        UiModalHelper.showCustomModal(
            this,
            "RESET_PASS_MODAL",
            "Đặt Lại Mật Khẩu",
            p,
            UiModalHelper.cancelConfirmOptions("Hủy", "Đặt lại mật khẩu"),
            (controller, action) -> {
                if (action == SimpleModalBorder.OK_OPTION) {
                    String pass = new String(txtNewPass.getPassword()).trim();
                    if (!checklist.isAllSatisfied()) {
                        controller.consume();
                        UITheme.setFieldError(txtNewPass, lblErr, "Mật khẩu mới chưa đáp ứng đủ 4 tiêu chuẩn bảo mật.");
                        return;
                    }
                    try {
                        authService.resetUserPassword(user.getUserId(), pass);
                        controller.close();
                        UiModalHelper.showToastSuccess(this, "Đặt lại mật khẩu thành công!");
                    } catch (Exception ex) {
                        controller.consume();
                        UITheme.setFieldError(txtNewPass, lblErr, ex.getMessage());
                    }
                } else if (action == SimpleModalBorder.CANCEL_OPTION || action == SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private class UserTableModel extends AbstractTableModel {
        private final String[] cols = {"Vai trò", "Tên đăng nhập", "Họ và tên", "Email", "Số điện thoại", "Trạng thái", "Thao tác"};
        private final List<UserAccountDto> users = new ArrayList<>();

        public void setUsers(List<UserAccountDto> list) {
            users.clear();
            if (list != null) users.addAll(list);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return users.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return c == 6; }

        @Override
        public Object getValueAt(int r, int c) {
            UserAccountDto u = users.get(r);
            return switch (c) {
                case 0 -> cleanRoleName(u.getRoleName() != null ? u.getRoleName() : u.getRoleCode());
                case 1 -> u.getUsername();
                case 2 -> u.getFullName();
                case 3 -> (u.getEmail() != null && !u.getEmail().isEmpty()) ? u.getEmail() : "-";
                case 4 -> (u.getPhone() != null && !u.getPhone().isEmpty()) ? u.getPhone() : "-";
                case 5 -> u.isActive() ? "Hoạt động" : "Bị khóa";
                case 6 -> u;
                default -> null;
            };
        }
    }

    private static String cleanRoleName(String raw) {
        if (raw == null) return "Độc giả";
        String upper = raw.toUpperCase();
        if (upper.contains("ADMIN") || upper.contains("QUẢN TRỊ")) return "Quản trị viên";
        if (upper.contains("LIB") || upper.contains("THỦ THƯ")) return "Thủ thư";
        return "Độc giả";
    }

    private static class RoleBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setBackground(UITheme.getStripedRowBg(isSelected, row));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            String text = (value != null) ? value.toString() : "";
            if (text.contains("Quản trị") || text.contains("ADMIN")) {
                lbl.setForeground(UITheme.PURPLE_TEXT);
            } else if (text.contains("Thủ thư") || text.contains("LIBRARIAN")) {
                lbl.setForeground(UITheme.PRIMARY);
            } else {
                lbl.setForeground(new Color(37, 99, 235));
            }
            lbl.setFont(UITheme.FONT_BOLD);
            return lbl;
        }
    }

    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            lbl.setBackground(UITheme.getStripedRowBg(isSelected, row));
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            String text = (value != null) ? value.toString() : "";
            if ("Hoạt động".equalsIgnoreCase(text)) {
                lbl.setForeground(UITheme.SUCCESS_TEXT);
            } else {
                lbl.setForeground(UITheme.DANGER_TEXT);
            }
            lbl.setFont(UITheme.FONT_BOLD);
            return lbl;
        }
    }

    private class ActionCellEditor extends AbstractCellEditor implements javax.swing.table.TableCellRenderer, javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        private final JButton btnRole = new JButton();
        private final JButton btnStatus = new JButton();
        private final JButton btnReset = new JButton();
        private UserAccountDto currentUser;

        ActionCellEditor() {
            panel.setOpaque(false);
            styleIconButton(btnRole, UITheme.TINT, "Phân quyền tài khoản");
            styleIconButton(btnStatus, UITheme.DANGER_BG, "Khóa/Mở tài khoản");
            styleIconButton(btnReset, UITheme.BG_LIGHT, "Đặt lại mật khẩu");

            btnRole.setIcon(IconFactory.createShieldIcon(UITheme.PRIMARY, 14));
            btnReset.setIcon(IconFactory.createKeyIcon(UITheme.TEXT_MAIN, 14));

            btnRole.addActionListener(e -> {
                UserAccountDto target = currentUser;
                fireEditingStopped();
                if (target != null) handleRoleChange(target);
            });

            btnStatus.addActionListener(e -> {
                UserAccountDto target = currentUser;
                fireEditingStopped();
                if (target != null) handleToggleStatus(target);
            });

            btnReset.addActionListener(e -> {
                UserAccountDto target = currentUser;
                fireEditingStopped();
                if (target != null) handleResetPassword(target);
            });

            panel.add(btnRole);
            panel.add(btnStatus);
            panel.add(btnReset);
        }

        private void styleIconButton(JButton btn, Color bg, String tooltip) {
            btn.setPreferredSize(new Dimension(32, 32));
            btn.setBackground(bg);
            btn.setToolTipText(tooltip);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        }

        private void updateButtonStates(UserAccountDto u) {
            boolean active = u.isActive();
            btnStatus.setIcon(active
                ? IconFactory.createLockIcon(UITheme.DANGER_TEXT, 14)
                : IconFactory.createUnlockIcon(UITheme.SUCCESS_TEXT, 14));
            btnStatus.setBackground(active ? UITheme.DANGER_BG : UITheme.SUCCESS_BG);
            btnStatus.setToolTipText(active ? "Khóa tài khoản" : "Mở khóa tài khoản");
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(isSelected, row));
            if (value instanceof UserAccountDto u) {
                currentUser = u;
                updateButtonStates(u);
            }
            return panel;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int col) {
            if (value instanceof UserAccountDto u) {
                currentUser = u;
                updateButtonStates(u);
            }
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return currentUser;
        }
    }
}
