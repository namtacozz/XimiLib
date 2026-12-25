package com.ximilib.presentation.view;

import com.ximilib.application.port.SystemSettingsPort;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;
import com.ximilib.presentation.util.UserSession;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SystemSettingsView extends BaseViewPanel {

    private final SystemSettingsPort settingsPort;
    private final DefaultTableModel tableModel;
    private final Map<String, String> originalValues = new LinkedHashMap<>();
    private JTable settingsTable;
    private JLabel lblInlineError;

    public SystemSettingsView() {
        this(AppContainer.getInstance().getSystemSettingsPort());
    }

    public SystemSettingsView(SystemSettingsPort settingsPort) {
        this.settingsPort = (settingsPort != null) ? settingsPort : AppContainer.getInstance().getSystemSettingsPort();

        tableModel = new DefaultTableModel(new String[]{"Mã Tham Số", "Giá Trị Quy Định", "Mô Tả Nghiệp Vụ (SRS)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 1;
            }
        };

        initUI();
        loadSettingsAsync();
    }

    @Deprecated
    public SystemSettingsView(Object legacyConnectionManager) {
        this(AppContainer.getInstance().getSystemSettingsPort());
    }

    private void initUI() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnDiscard = UITheme.createPillButton("Hủy Thay Đổi", UITheme.TINT_LIGHT, UITheme.TEXT_MAIN);
        btnDiscard.setPreferredSize(new Dimension(120, 36));
        btnDiscard.setToolTipText("Hủy thay đổi");
        btnDiscard.addActionListener(e -> discardChanges());

        JButton btnReload = UITheme.createPillButton("", UITheme.TINT, UITheme.ON_TINT);
        btnReload.setIcon(com.ximilib.presentation.util.IconFactory.createRefreshIcon(UITheme.ON_TINT, 16));
        btnReload.setPreferredSize(new Dimension(36, 36));
        btnReload.setMargin(new Insets(0, 0, 0, 0));
        btnReload.setToolTipText("Tải lại");
        btnReload.addActionListener(e -> loadSettingsAsync());

        JButton btnSave = UITheme.createPillButton("Lưu Thay Đổi", UITheme.PRIMARY, Color.WHITE);
        btnSave.setPreferredSize(new Dimension(130, 36));
        btnSave.setToolTipText("Lưu thay đổi");
        btnSave.addActionListener(e -> saveAllModifiedSettings());

        actions.add(btnDiscard);
        actions.add(btnReload);
        actions.add(btnSave);

        add(createHeader("Trang chủ", "Cấu Hình Tham Số Nghiệp Vụ Thư Viện",
            "Nhấp đúp vào cột Giá Trị Quy Định để sửa hàng loạt, sau đó nhấn Lưu Thay Đổi", actions), BorderLayout.NORTH);

        settingsTable = new JTable(tableModel);
        settingsTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scrollPane = styleStandardTable(settingsTable, 38);

        settingsTable.getColumnModel().getColumn(0).setPreferredWidth(180);
        settingsTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        settingsTable.getColumnModel().getColumn(2).setPreferredWidth(450);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 8));
        centerWrap.setOpaque(false);
        lblInlineError = UITheme.createInlineErrorLabel();
        centerWrap.add(lblInlineError, BorderLayout.NORTH);
        centerWrap.add(scrollPane, BorderLayout.CENTER);

        add(centerWrap, BorderLayout.CENTER);
    }

    private void loadSettingsAsync() {
        UITheme.setFieldError(null, lblInlineError, null);
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                return settingsPort.getAllSettings();
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    tableModel.setRowCount(0);
                    originalValues.clear();
                    for (Object[] row : rows) {
                        tableModel.addRow(row);
                        originalValues.put(String.valueOf(row[0]), String.valueOf(row[1]));
                    }
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(SystemSettingsView.this, "Lỗi tải cấu hình: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void discardChanges() {
        if (settingsTable.isEditing()) {
            settingsTable.getCellEditor().cancelCellEditing();
        }
        UITheme.setFieldError(null, lblInlineError, null);
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            String key = String.valueOf(tableModel.getValueAt(r, 0));
            if (originalValues.containsKey(key)) {
                tableModel.setValueAt(originalValues.get(key), r, 1);
            }
        }
        UiModalHelper.showToastInfo(this, "Đã khôi phục giá trị trước khi chỉnh sửa.");
    }

    private void saveAllModifiedSettings() {
        if (settingsTable.isEditing()) {
            settingsTable.getCellEditor().stopCellEditing();
        }
        UITheme.setFieldError(null, lblInlineError, null);

        Map<String, String> changed = new LinkedHashMap<>();
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            String key = String.valueOf(tableModel.getValueAt(r, 0));
            String val = String.valueOf(tableModel.getValueAt(r, 1)).trim();
            if (val.isEmpty()) {
                UITheme.setFieldError(null, lblInlineError, "Giá trị tham số [" + key + "] không được để trống.");
                return;
            }
            if (!val.equals(originalValues.get(key))) {
                changed.put(key, val);
            }
        }

        if (changed.isEmpty()) {
            UiModalHelper.showToastInfo(this, "Chưa có tham số nào thay đổi.");
            return;
        }

        String user = (UserSession.getCurrentUser() != null) ? UserSession.getCurrentUser().getId() : "ADMIN";
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                for (Map.Entry<String, String> entry : changed.entrySet()) {
                    settingsPort.updateSetting(entry.getKey(), entry.getValue(), user);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    originalValues.putAll(changed);
                    UiModalHelper.showToastSuccess(SystemSettingsView.this, "Đã lưu " + changed.size() + " tham số thay đổi!");
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    UiModalHelper.showToastError(SystemSettingsView.this, "Lỗi lưu cấu hình: " + cause.getMessage());
                }
            }
        }.execute();
    }
}
