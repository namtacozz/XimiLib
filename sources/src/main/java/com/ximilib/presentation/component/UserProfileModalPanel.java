package com.ximilib.presentation.component;

import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.view.LoginForm;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UserSession;
import com.ximilib.domain.model.User;
import com.ximilib.presentation.util.UiModalHelper;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.TitledBorder;
import raven.popup.component.GlassPaneChild;

public class UserProfileModalPanel extends GlassPaneChild {

    private final JFrame parentFrame;
    private final User currentUser;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String role;

    private JPasswordField txtCurrentPass;
    private JPasswordField txtNewPass;
    private JPasswordField txtConfirmPass;
    private PasswordPolicyChecklist policyChecklist;
    private JLabel lblPassError;

    public UserProfileModalPanel(JFrame parent, User user) {
        this.parentFrame = parent;
        this.currentUser = (user != null) ? user : UserSession.getCurrentUser();
        this.fullName = (currentUser != null && currentUser.getFullName() != null) ? currentUser.getFullName() : "Người dùng";
        this.email = (currentUser != null && currentUser.getEmail() != null) ? currentUser.getEmail() : "Chưa cập nhật";
        this.phone = (currentUser != null && currentUser.getPhone() != null) ? currentUser.getPhone() : "Chưa cập nhật";
        this.role = (currentUser != null && currentUser.getRole() != null) ? currentUser.getRole() : "Độc Giả";

        setLayout(new BorderLayout());
        setOpaque(false);
        initUI();
    }

    public static void show(JFrame parent, User user) {
        UiModalHelper.showQuickPopup(new UserProfileModalPanel(parent, user));
    }

    private void initUI() {
        JPanel container = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(UITheme.BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setOpaque(false);
        topHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel lblHeaderTitle = new JLabel("Thông Tin Tài Khoản");
        lblHeaderTitle.setFont(UITheme.FONT_BOLD);
        lblHeaderTitle.setForeground(UITheme.TEXT_MAIN);

        JButton btnCloseX = createCloseVectorButton();

        topHeader.add(lblHeaderTitle, BorderLayout.WEST);
        topHeader.add(btnCloseX, BorderLayout.EAST);

        JPanel profileHeader = new JPanel();
        profileHeader.setOpaque(false);
        profileHeader.setLayout(new BoxLayout(profileHeader, BoxLayout.Y_AXIS));

        JPanel avatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                String initial = (!fullName.isBlank()) ? String.valueOf(fullName.charAt(0)).toUpperCase() : "U";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initial, (getWidth() - fm.stringWidth(initial)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(56, 56));
        avatar.setMaximumSize(new Dimension(56, 56));
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblName = new JLabel(fullName);
        lblName.setFont(UITheme.FONT_TITLE);
        lblName.setForeground(UITheme.TEXT_MAIN);
        lblName.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblRoleBadge = new JLabel(" " + role + " ");
        lblRoleBadge.setFont(UITheme.FONT_BADGE);
        lblRoleBadge.setOpaque(true);
        lblRoleBadge.setBackground(UITheme.TINT);
        lblRoleBadge.setForeground(UITheme.ON_TINT);
        lblRoleBadge.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        lblRoleBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblContact = new JLabel(email + " • " + phone);
        lblContact.setFont(UITheme.FONT_SMALL);
        lblContact.setForeground(UITheme.TEXT_MUTED);
        lblContact.setAlignmentX(Component.CENTER_ALIGNMENT);

        profileHeader.add(avatar);
        profileHeader.add(Box.createVerticalStrut(6));
        profileHeader.add(lblName);
        profileHeader.add(Box.createVerticalStrut(3));
        profileHeader.add(lblRoleBadge);
        profileHeader.add(Box.createVerticalStrut(4));
        profileHeader.add(lblContact);

        boolean isReader = (currentUser != null && currentUser.isReader());
        JButton btnViewCard = null;
        if (isReader) {
            btnViewCard = UITheme.createPillButton("Xem Thẻ Điện Tử & Mã QR", UITheme.PRIMARY, Color.WHITE);
            btnViewCard.setFont(UITheme.FONT_SMALL);
            btnViewCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            btnViewCard.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnViewCard.addActionListener(e -> {
                String cardId = (currentUser != null && currentUser.getCardNumber() != null && !currentUser.getCardNumber().isBlank())
                        ? currentUser.getCardNumber() : ((currentUser != null && currentUser.getId() != null) ? currentUser.getId() : "ND001");
                UiModalHelper.showQuickPopup(new DigitalCardPopupPanel(cardId, fullName));
            });
        }

        JPanel passCard = new JPanel(new GridBagLayout());
        passCard.setOpaque(false);
        passCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(UITheme.BORDER, 1),
                " Đổi Mật Khẩu Tài Khoản ",
                TitledBorder.CENTER,
                TitledBorder.TOP,
                UITheme.FONT_BOLD,
                UITheme.TEXT_MAIN
            ),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        txtCurrentPass = createPasswordField();
        txtNewPass = createPasswordField();
        txtConfirmPass = createPasswordField();
        txtCurrentPass.putClientProperty("JTextField.placeholderText", "Mật khẩu đang dùng");
        txtNewPass.putClientProperty("JTextField.placeholderText", "Tối thiểu 8 ký tự");
        txtConfirmPass.putClientProperty("JTextField.placeholderText", "Nhập lại mật khẩu mới");

        policyChecklist = new PasswordPolicyChecklist();
        lblPassError = UITheme.createInlineErrorLabel();
        txtNewPass.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { policyChecklist.updatePassword(new String(txtNewPass.getPassword())); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { policyChecklist.updatePassword(new String(txtNewPass.getPassword())); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { policyChecklist.updatePassword(new String(txtNewPass.getPassword())); }
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);

        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        JLabel lblCurr = new JLabel("Mật khẩu hiện tại:", SwingConstants.RIGHT);
        lblCurr.setFont(UITheme.FONT_SMALL);
        lblCurr.setForeground(UITheme.TEXT_MUTED);
        lblCurr.setPreferredSize(new Dimension(135, 30));
        passCard.add(lblCurr, gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        passCard.add(txtCurrentPass, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        JLabel lblNew = new JLabel("Mật khẩu mới:", SwingConstants.RIGHT);
        lblNew.setFont(UITheme.FONT_SMALL);
        lblNew.setForeground(UITheme.TEXT_MUTED);
        lblNew.setPreferredSize(new Dimension(135, 30));
        passCard.add(lblNew, gbc);

        gbc.gridx = 1; gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        txtNewPass.setToolTipText("Mật khẩu mới từ 8 ký tự, gồm chữ hoa, số và ký tự đặc biệt");
        passCard.add(txtNewPass, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        JLabel lblConfirm = new JLabel("Xác nhận mật khẩu:", SwingConstants.RIGHT);
        lblConfirm.setFont(UITheme.FONT_SMALL);
        lblConfirm.setForeground(UITheme.TEXT_MUTED);
        lblConfirm.setPreferredSize(new Dimension(135, 30));
        passCard.add(lblConfirm, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        passCard.add(txtConfirmPass, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(4, 4, 2, 4);
        passCard.add(policyChecklist, gbc);

        gbc.gridx = 0; gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(2, 4, 2, 4);
        passCard.add(lblPassError, gbc);

        gbc.gridx = 0; gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(8, 4, 4, 4);
        JButton btnChangePass = UITheme.createPillButton("Cập Nhật Mật Khẩu", UITheme.TINT, UITheme.ON_TINT);
        btnChangePass.setFont(UITheme.FONT_SMALL);
        btnChangePass.setBorder(BorderFactory.createEmptyBorder(6, 22, 6, 22));
        btnChangePass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnChangePass.addActionListener(e -> handleChangePassword());
        passCard.add(btnChangePass, gbc);

        JPanel bottomRow = new JPanel(new GridLayout(1, 2, 10, 0));
        bottomRow.setOpaque(false);
        bottomRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JButton btnLogout = UITheme.createPillButton("Đăng Xuất", UITheme.DANGER_BG, UITheme.DANGER_TEXT);
        btnLogout.setFont(UITheme.FONT_SMALL);
        btnLogout.addActionListener(e -> handleLogout());

        JButton btnClose = UITheme.createPillButton("Đóng", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnClose.setFont(UITheme.FONT_SMALL);
        btnClose.addActionListener(e -> UiModalHelper.closePopup());

        bottomRow.add(btnClose);
        bottomRow.add(btnLogout);

        container.add(topHeader);
        container.add(Box.createVerticalStrut(10));
        container.add(profileHeader);
        if (btnViewCard != null) {
            container.add(Box.createVerticalStrut(8));
            container.add(btnViewCard);
        }
        container.add(Box.createVerticalStrut(10));
        container.add(passCard);
        container.add(Box.createVerticalStrut(12));
        container.add(bottomRow);

        JScrollPane scroll = new JScrollPane(container);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setPreferredSize(new Dimension(476, 560));
        add(scroll, BorderLayout.CENTER);
    }

    private JButton createCloseVectorButton() {
        JButton btn = new JButton() {
            private boolean isHover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        isHover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        isHover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                int w = getWidth();
                int h = getHeight();

                if (isHover) {
                    g2.setColor(new Color(0, 0, 0, 18));
                    g2.fillOval(1, 1, w - 2, h - 2);
                }

                g2.setColor(isHover ? UITheme.TEXT_MAIN : UITheme.TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int pad = 7;
                g2.drawLine(pad, pad, w - pad, h - pad);
                g2.drawLine(w - pad, pad, pad, h - pad);

                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(26, 26));
        btn.setMaximumSize(new Dimension(26, 26));
        btn.setMinimumSize(new Dimension(26, 26));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText("Đóng");
        btn.addActionListener(e -> UiModalHelper.closePopup());
        return btn;
    }

    private JPasswordField createPasswordField() {
        JPasswordField pf = new JPasswordField();
        pf.setFont(UITheme.FONT_REGULAR);
        pf.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        pf.setPreferredSize(new Dimension(180, 32));
        pf.setMinimumSize(new Dimension(100, 32));
        return pf;
    }

    private void handleChangePassword() {
        String currentPass = new String(txtCurrentPass.getPassword()).trim();
        String newPass = new String(txtNewPass.getPassword()).trim();
        String confirmPass = new String(txtConfirmPass.getPassword()).trim();

        UITheme.setFieldError(txtCurrentPass, lblPassError, null);
        UITheme.setFieldError(txtNewPass, null, null);
        UITheme.setFieldError(txtConfirmPass, null, null);

        if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            UITheme.setFieldError(txtCurrentPass, lblPassError, "Vui lòng điền đầy đủ mật khẩu hiện tại và mật khẩu mới.");
            return;
        }

        if (currentUser == null) {
            UITheme.setFieldError(null, lblPassError, "Không tìm thấy phiên làm việc của người dùng hiện tại.");
            return;
        }

        boolean isCurrentMatch = AppContainer.getInstance().getPasswordHasher().matches(currentPass, currentUser.getPassword());
        if (!isCurrentMatch) {
            UITheme.setFieldError(txtCurrentPass, lblPassError, "Mật khẩu hiện tại không chính xác.");
            return;
        }

        if (!newPass.equals(confirmPass)) {
            UITheme.setFieldError(txtConfirmPass, lblPassError, "Mật khẩu xác nhận không khớp.");
            return;
        }

        if (!com.ximilib.infrastructure.security.SecurityUtil.validatePasswordStrength(newPass)) {
            UITheme.setFieldError(txtNewPass, lblPassError, "Mật khẩu mới chưa đáp ứng đủ 4 tiêu chuẩn bảo mật.");
            return;
        }

        try {
            AppContainer.getInstance().getAuthenticationService().resetUserPassword(currentUser.getId(), newPass);
            currentUser.setPassword(AppContainer.getInstance().getPasswordHasher().hash(newPass));
            UiModalHelper.showToastSuccess(this, "Đổi mật khẩu thành công! Hãy ghi nhớ mật khẩu mới.");
            txtCurrentPass.setText("");
            txtNewPass.setText("");
            txtConfirmPass.setText("");
            policyChecklist.updatePassword("");
        } catch (Exception ex) {
            UITheme.setFieldError(null, lblPassError, "Lỗi khi cập nhật mật khẩu: " + ex.getMessage());
        }
    }

    private void handleLogout() {
        UiModalHelper.closePopup();
        UiModalHelper.showConfirm(
            parentFrame,
            "Xác Nhận Đăng Xuất",
            "Bạn có chắc chắn muốn đăng xuất khỏi phiên làm việc hiện tại?",
            "Hủy",
            "Đăng xuất",
            () -> {
                UserSession.setCurrentUser(null);
                if (parentFrame != null) {
                    parentFrame.dispose();
                }
                new LoginForm().setVisible(true);
            }
        );
    }
}
