package com.ximilib.presentation.view;

import com.ximilib.application.service.BookCatalogService;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CategoryManagementView extends BaseViewPanel {

    private final BookCatalogService bookCatalogService;
    private final CategoryTableModel tableModel = new CategoryTableModel();
    private final Map<Integer, String> allCategories = new LinkedHashMap<>();
    private JTable categoryTable;
    private SearchField txtSearch;
    private CardLayout tableCardLayout;
    private JPanel tableCardPanel;

    public CategoryManagementView() {
        this(AppContainer.getInstance().getBookCatalogService());
    }

    public CategoryManagementView(BookCatalogService service) {
        this.bookCatalogService = service != null ? service : AppContainer.getInstance().getBookCatalogService();
        initUI();
        loadCategoriesAsync();
    }

    private void initUI() {
        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightBox.setOpaque(false);

        txtSearch = new SearchField("Lọc nhanh thể loại...");
        txtSearch.setPreferredSize(new Dimension(220, 36));
        bindDebouncedSearch(txtSearch, 200, this::applyFilter);

        JButton btnAdd = UITheme.createPillButton("+ Thêm thể loại", UITheme.PRIMARY, Color.WHITE);
        btnAdd.setFont(UITheme.FONT_BOLD);
        btnAdd.setPreferredSize(new Dimension(150, 36));
        btnAdd.setToolTipText("Thêm thể loại");
        btnAdd.addActionListener(e -> showAddCategoryDialog());

        rightBox.add(txtSearch);
        rightBox.add(btnAdd);

        add(createHeader("Trang chủ", "Quản lý thể loại sách",
            "Danh mục các phân loại sách phục vụ việc sắp xếp và tra cứu trong kho", rightBox), BorderLayout.NORTH);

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

        categoryTable = new JTable(tableModel);
        categoryTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scroll = styleStandardTable(categoryTable, 44, 2);
        enableJumpToItem(categoryTable, 1);

        categoryTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        categoryTable.getColumnModel().getColumn(0).setMaxWidth(100);
        categoryTable.getColumnModel().getColumn(1).setPreferredWidth(350);
        categoryTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        categoryTable.getColumnModel().getColumn(2).setMaxWidth(160);

        categoryTable.getColumnModel().getColumn(2).setCellRenderer(new ActionCell());
        categoryTable.getColumnModel().getColumn(2).setCellEditor(new ActionCell());

        tableCardLayout = new CardLayout();
        tableCardPanel = new JPanel(tableCardLayout);
        tableCardPanel.setOpaque(false);
        tableCardPanel.add(scroll, "TABLE");
        tableCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_SEARCH,
            110,
            "Chưa có thể loại phù hợp",
            "Nhấn '+ Thêm thể loại' hoặc xóa bộ lọc để xem danh sách."
        ), "EMPTY");

        card.add(tableCardPanel, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        main.add(card, BorderLayout.CENTER);

        add(main, BorderLayout.CENTER);
    }

    private void loadCategoriesAsync() {
        SwingWorker<Map<Integer, String>, Void> worker = new SwingWorker<>() {
            @Override
            protected Map<Integer, String> doInBackground() {
                return bookCatalogService.getCategories();
            }

            @Override
            protected void done() {
                try {
                    Map<Integer, String> map = get();
                    allCategories.clear();
                    if (map != null) allCategories.putAll(map);
                    SwingUtilities.invokeLater(() -> applyFilter());
                } catch (Exception ex) {
                    UiModalHelper.showToastError(CategoryManagementView.this, "Lỗi tải thể loại: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void applyFilter() {
        String kw = (txtSearch != null) ? txtSearch.getText().trim().toLowerCase() : "";
        Map<Integer, String> filtered = new LinkedHashMap<>();
        for (Map.Entry<Integer, String> entry : allCategories.entrySet()) {
            if (kw.isEmpty() || entry.getValue().toLowerCase().contains(kw)) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        tableModel.setCategories(filtered);
        if (tableCardLayout != null && tableCardPanel != null) {
            tableCardLayout.show(tableCardPanel, filtered.isEmpty() ? "EMPTY" : "TABLE");
        }
    }

    private void showAddCategoryDialog() {
        showCategoryFormModal(null, "");
    }

    private void showEditCategoryDialog(int id, String currentName) {
        showCategoryFormModal(id, currentName);
    }

    private void showCategoryFormModal(Integer id, String initialName) {
        JTextField txtName = new JTextField(initialName);
        txtName.setFont(UITheme.FONT_REGULAR);
        txtName.putClientProperty("JTextField.placeholderText", "Ví dụ: Khoa học máy tính");
        JLabel lblErr = UITheme.createInlineErrorLabel();

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(320, 92));
        JLabel lblTitle = new JLabel("Tên thể loại:");
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtName.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtName.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        lblErr.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lblTitle);
        p.add(Box.createVerticalStrut(6));
        p.add(txtName);
        p.add(Box.createVerticalStrut(4));
        p.add(lblErr);

        boolean isEdit = (id != null);
        UiModalHelper.showCustomModal(
            this,
            isEdit ? "EDIT_CAT" : "ADD_CAT",
            isEdit ? ("Sửa thể loại #" + id) : "Thêm thể loại sách",
            p,
            UiModalHelper.cancelConfirmOptions("Hủy", isEdit ? "Lưu thay đổi" : "Thêm thể loại"),
            (controller, action) -> {
                if (action == raven.modal.component.SimpleModalBorder.OK_OPTION) {
                    String name = txtName.getText().trim();
                    if (name.isEmpty()) {
                        controller.consume();
                        UITheme.setFieldError(txtName, lblErr, "Tên thể loại không được để trống.");
                        return;
                    }
                    try {
                        if (isEdit) {
                            bookCatalogService.updateCategory(id, name, "");
                            controller.close();
                            UiModalHelper.showToastSuccess(this, "Đã cập nhật thể loại.");
                        } else {
                            bookCatalogService.addCategory(name, "");
                            controller.close();
                            UiModalHelper.showToastSuccess(this, "Đã thêm thể loại: " + name);
                        }
                        loadCategoriesAsync();
                    } catch (Exception ex) {
                        controller.consume();
                        UITheme.setFieldError(txtName, lblErr, ex.getMessage());
                    }
                } else if (action == raven.modal.component.SimpleModalBorder.CANCEL_OPTION || action == raven.modal.component.SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
    }

    private void handleDeleteCategory(int id, String name) {
        UiModalHelper.showConfirm(this, "Xác nhận xóa", "Bạn có chắc muốn xóa thể loại \"" + name + "\"?", "Hủy", "Xóa", () -> {
            try {
                bookCatalogService.deleteCategory(id);
                loadCategoriesAsync();
                UiModalHelper.showToastSuccess(this, "Đã xóa thể loại.");
            } catch (Exception e) {
                UiModalHelper.showToastError(this, "Không thể xóa thể loại đang có sách.");
            }
        });
    }

    private static class CategoryEntry {
        final int id;
        final String name;
        CategoryEntry(int id, String name) { this.id = id; this.name = name; }
    }

    private class CategoryTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã", "Tên thể loại", "Thao tác"};
        private final List<CategoryEntry> entries = new ArrayList<>();

        public void setCategories(Map<Integer, String> map) {
            entries.clear();
            if (map != null) {
                map.forEach((k, v) -> entries.add(new CategoryEntry(k, v)));
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return entries.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return c == 2; }

        @Override
        public Object getValueAt(int r, int c) {
            CategoryEntry e = entries.get(r);
            return switch (c) {
                case 0 -> e.id;
                case 1 -> e.name;
                case 2 -> e;
                default -> null;
            };
        }
    }

    private class ActionCell extends AbstractCellEditor implements javax.swing.table.TableCellRenderer, javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        private final JButton btnEdit = new JButton(IconFactory.createEditIcon(UITheme.PRIMARY, 16));
        private final JButton btnDel = new JButton(IconFactory.createTrashIcon(UITheme.DANGER_TEXT, 16));
        private CategoryEntry currentEntry;

        ActionCell() {
            panel.setOpaque(false);
            styleButton(btnEdit);
            styleButton(btnDel);
            btnEdit.setToolTipText("Sửa");
            btnDel.setToolTipText("Xóa");

            btnEdit.addActionListener(e -> {
                CategoryEntry target = currentEntry;
                fireEditingStopped();
                if (target != null) showEditCategoryDialog(target.id, target.name);
            });
            btnDel.addActionListener(e -> {
                CategoryEntry target = currentEntry;
                fireEditingStopped();
                if (target != null) handleDeleteCategory(target.id, target.name);
            });

            panel.add(btnEdit);
            panel.add(btnDel);
        }

        private void styleButton(JButton b) {
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(s, r));
            return panel;
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            if (v instanceof CategoryEntry ce) currentEntry = ce;
            return panel;
        }
        @Override public Object getCellEditorValue() { return currentEntry; }
    }
}
