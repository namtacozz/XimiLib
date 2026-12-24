package com.ximilib.presentation.component.table;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.presentation.util.UITheme;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.Set;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class ActionCellRenderer extends JPanel implements TableCellRenderer {

    private final JLabel btnDelete;
    private final JLabel btnEdit;
    private final BookTableModel tableModel;
    private final Set<String> selectedBookIds;

    public ActionCellRenderer(BookTableModel tableModel, Set<String> selectedBookIds) {
        this.tableModel = tableModel;
        this.selectedBookIds = selectedBookIds;

        setLayout(new FlowLayout(FlowLayout.CENTER, 10, 14));
        setOpaque(true);

        btnDelete = new JLabel(IconFactory.createTrashIcon(UITheme.TEXT_MUTED, 16));
        btnDelete.setToolTipText("Xóa đầu sách (Xóa mềm)");

        btnEdit = new JLabel(IconFactory.createEditIcon(UITheme.TEXT_MUTED, 16));
        btnEdit.setToolTipText("Chỉnh sửa thông tin đầu sách");

        add(btnDelete);
        add(btnEdit);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        int modelRow = (table != null) ? table.convertRowIndexToModel(row) : row;
        BookSummaryDto b = tableModel.getBookAt(modelRow);
        boolean isChecked = (b != null && selectedBookIds.contains(b.getBookId()));
        setBackground(UITheme.getStripedRowBg(isChecked || isSelected, row));

        Object hoveredObj = (table != null) ? table.getClientProperty("hoveredRow") : null;
        boolean isHovered = (hoveredObj instanceof Integer && (Integer) hoveredObj == row);
        boolean active = isHovered || isSelected || isChecked;
        btnDelete.setIcon(IconFactory.createTrashIcon(active ? UITheme.DANGER_TEXT : UITheme.PASTEL_MID, 16));
        btnEdit.setIcon(IconFactory.createEditIcon(active ? UITheme.PRIMARY : UITheme.PASTEL_MID, 16));
        return this;
    }
}
