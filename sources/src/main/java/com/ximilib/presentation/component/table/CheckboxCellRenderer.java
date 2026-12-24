package com.ximilib.presentation.component.table;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.presentation.util.UITheme;
import java.awt.Component;
import java.util.Set;
import javax.swing.JCheckBox;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.TableCellRenderer;

public class CheckboxCellRenderer extends JCheckBox implements TableCellRenderer {

    private final BookTableModel tableModel;
    private final Set<String> selectedBookIds;

    public CheckboxCellRenderer(BookTableModel tableModel, Set<String> selectedBookIds) {
        this.tableModel = tableModel;
        this.selectedBookIds = selectedBookIds;
        setHorizontalAlignment(SwingConstants.CENTER);
        setOpaque(true);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        int modelRow = (table != null) ? table.convertRowIndexToModel(row) : row;
        BookSummaryDto b = tableModel.getBookAt(modelRow);
        boolean isChecked = (b != null && selectedBookIds.contains(b.getBookId()));
        setSelected(isChecked);
        setBackground(UITheme.getStripedRowBg(isChecked || isSelected, row));
        return this;
    }
}
