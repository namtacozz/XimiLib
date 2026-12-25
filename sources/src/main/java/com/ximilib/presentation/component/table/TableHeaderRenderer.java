package com.ximilib.presentation.component.table;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.presentation.util.UITheme;
import java.awt.*;
import java.util.Set;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

public class TableHeaderRenderer extends DefaultTableCellRenderer {

    private final JCheckBox chkAll = new JCheckBox();
    private final Set<String> selectedBookIds;

    public TableHeaderRenderer(BookTableModel tableModel, Set<String> selectedBookIds, Runnable onSelectionChanged) {
        this.selectedBookIds = selectedBookIds;

        chkAll.setOpaque(false);
        chkAll.setHorizontalAlignment(SwingConstants.CENTER);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int col) {
        int modelCol = (table != null) ? table.convertColumnIndexToModel(col) : col;
        if (modelCol == 0) {
            JPanel p = new JPanel(new GridBagLayout());
            p.setBackground(UITheme.PRIMARY_TINT);
            p.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));
            boolean allSelected = (table.getRowCount() > 0 && selectedBookIds.size() >= table.getRowCount());
            chkAll.setSelected(allSelected);
            p.add(chkAll);
            return p;
        }

        JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(UITheme.TEXT_MUTED);
        lbl.setBackground(UITheme.PRIMARY_TINT);
        lbl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
            BorderFactory.createEmptyBorder(0, 12, 0, 12)
        ));
        lbl.setOpaque(true);
        lbl.setIcon(getSortIcon(table, modelCol));
        lbl.setHorizontalTextPosition(SwingConstants.LEFT);
        lbl.setIconTextGap(6);
        return lbl;
    }

    private Icon getSortIcon(JTable table, int modelCol) {
        if (table == null || table.getRowSorter() == null) return null;
        for (RowSorter.SortKey key : table.getRowSorter().getSortKeys()) {
            if (key.getColumn() == modelCol && key.getSortOrder() != SortOrder.UNSORTED) {
                boolean asc = (key.getSortOrder() == SortOrder.ASCENDING);
                return new Icon() {
                    @Override
                    public void paintIcon(Component c, Graphics g, int x, int y) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(UITheme.PRIMARY);
                        int[] xs = {x, x + 8, x + 4};
                        int[] ys = asc ? new int[]{y + 6, y + 6, y + 1} : new int[]{y + 2, y + 2, y + 7};
                        g2.fillPolygon(xs, ys, 3);
                        g2.dispose();
                    }

                    @Override
                    public int getIconWidth() {
                        return 9;
                    }

                    @Override
                    public int getIconHeight() {
                        return 9;
                    }
                };
            }
        }
        return null;
    }
}
