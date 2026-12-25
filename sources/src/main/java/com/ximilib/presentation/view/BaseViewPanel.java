package com.ximilib.presentation.view;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.presentation.component.SectionCard;
import com.ximilib.presentation.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public abstract class BaseViewPanel extends JPanel {

    protected BaseViewPanel() {
        super(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 28, 28));
    }

    protected JPanel createBreadcrumbBar(String parentLabel, String currentLabel, Runnable onParentClick) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));

        JLabel lblParent = new JLabel(parentLabel);
        lblParent.setFont(UITheme.FONT_SMALL);
        lblParent.setForeground(UITheme.TEXT_MUTED);
        lblParent.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblParent.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                lblParent.setForeground(UITheme.PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lblParent.setForeground(UITheme.TEXT_MUTED);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onParentClick != null) {
                    onParentClick.run();
                } else if (MainDashboardFrame.getInstance() != null) {
                    MainDashboardFrame.getInstance().navigateTo("Trang chủ");
                }
            }
        });

        JLabel lblSep = new JLabel(">");
        lblSep.setFont(UITheme.FONT_SMALL);
        lblSep.setForeground(UITheme.TEXT_MUTED);

        JLabel lblCurrent = new JLabel(currentLabel);
        lblCurrent.setFont(UITheme.FONT_SMALL.deriveFont(Font.BOLD));
        lblCurrent.setForeground(UITheme.PRIMARY);

        bar.add(lblParent);
        bar.add(lblSep);
        bar.add(lblCurrent);
        return bar;
    }

    protected JPanel createHeader(String titleText, String subtitleText, JComponent rightAction) {
        return createHeader(null, titleText, subtitleText, rightAction);
    }

    protected JPanel createHeader(String breadcrumbParent, String titleText, String subtitleText, JComponent rightAction) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        if (breadcrumbParent != null && !breadcrumbParent.isBlank()) {
            JPanel crumb = createBreadcrumbBar(breadcrumbParent, titleText, null);
            crumb.setAlignmentX(Component.LEFT_ALIGNMENT);
            textPanel.add(crumb);
        }

        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel(subtitleText);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(UITheme.TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        textPanel.add(title);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(sub);

        header.add(textPanel, BorderLayout.WEST);
        if (rightAction != null) {
            header.add(rightAction, BorderLayout.EAST);
        }
        return header;
    }

    protected JPanel createMiniKpiCard(String label, JLabel valueLabel, Color accent) {
        SectionCard card = new SectionCard(new BorderLayout(12, 0), new Insets(12, 16, 12, 16), 12, Color.WHITE, UITheme.CARD_BORDER);

        JPanel leftBar = new SectionCard(4, accent);
        leftBar.setPreferredSize(new Dimension(4, 36));

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(UITheme.TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);

        center.add(lbl);
        center.add(Box.createVerticalStrut(2));
        center.add(valueLabel);

        card.add(leftBar, BorderLayout.WEST);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    protected JScrollPane styleStandardTable(JTable table, int rowHeight, int... nonSortableCols) {
        applyTableStyle(table, rowHeight, nonSortableCols);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    protected void applyTableStyle(JTable table, int rowHeight, int... nonSortableCols) {
        table.setRowHeight(rowHeight > 0 ? rowHeight : 44);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(241, 245, 249));
        table.setSelectionBackground(UITheme.TINT);
        table.setSelectionForeground(UITheme.TEXT_PRIMARY);

        DefaultTableCellRenderer stripedRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                c.setBackground(UITheme.getStripedRowBg(isSelected, row));
                c.setForeground(UITheme.TEXT_PRIMARY);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, stripedRenderer);
        table.setDefaultRenderer(String.class, stripedRenderer);
        table.setDefaultRenderer(Number.class, stripedRenderer);

        TableModel model = table.getModel();
        if (model != null && model.getColumnCount() > 0) {
            TableRowSorter<TableModel> sorter = new TableRowSorter<>(model);
            if (nonSortableCols != null) {
                for (int col : nonSortableCols) {
                    if (col >= 0 && col < model.getColumnCount()) {
                        sorter.setSortable(col, false);
                    }
                }
            }
            table.setRowSorter(sorter);
        }

        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(UITheme.TINT);
        table.getTableHeader().setForeground(UITheme.TEXT_PRIMARY);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setReorderingAllowed(false);
    }

    protected Timer bindDebouncedSearch(JTextField field, int delayMs, Runnable action) {
        Timer timer = new Timer(delayMs, e -> {
            if (action != null) {
                action.run();
            }
        });
        timer.setRepeats(false);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                timer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                timer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                timer.restart();
            }
        });
        return timer;
    }

    protected JLabel createStepBadge(int stepNumber) {
        JLabel badge = new JLabel(String.valueOf(stepNumber), javax.swing.SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Object stateObj = getClientProperty("stepState");
                int state = (stateObj instanceof Integer) ? (Integer) stateObj : 0;
                if (state == 2) {
                    g2.setColor(UITheme.SUCCESS_TEXT);
                } else if (state == 1) {
                    g2.setColor(UITheme.PRIMARY);
                } else {
                    g2.setColor(UITheme.TINT);
                }
                g2.fillOval(0, 0, getWidth(), getHeight());
                if (state == 2) {
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int w = getWidth();
                    int h = getHeight();
                    g2.drawLine(w / 4 + 1, h / 2, w / 2 - 1, h * 3 / 4 - 2);
                    g2.drawLine(w / 2 - 1, h * 3 / 4 - 2, w * 3 / 4, h / 3);
                    g2.dispose();
                    return;
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(24, 24));
        badge.setMinimumSize(new Dimension(24, 24));
        badge.setMaximumSize(new Dimension(24, 24));
        badge.setFont(UITheme.FONT_BADGE);
        updateStepBadge(badge, stepNumber == 1 ? 1 : 0);
        return badge;
    }

    protected void updateStepBadge(JLabel badge, int state) {
        if (badge == null) return;
        badge.putClientProperty("stepState", state);
        badge.setForeground(state == 0 ? UITheme.TEXT_MUTED : Color.WHITE);
        badge.repaint();
    }

    protected void enableJumpToItem(JTable table, int targetCol) {
        if (table == null) return;
        final StringBuilder prefix = new StringBuilder();
        final long[] lastTypedAt = {0L};
        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char ch = e.getKeyChar();
                if (e.isControlDown() || e.isAltDown() || Character.isISOControl(ch)) return;
                long now = System.currentTimeMillis();
                if (now - lastTypedAt[0] > 700L) {
                    prefix.setLength(0);
                }
                lastTypedAt[0] = now;
                prefix.append(Character.toLowerCase(ch));
                String query = prefix.toString();
                for (int r = 0; r < table.getRowCount(); r++) {
                    Object val = table.getValueAt(r, targetCol);
                    String text = (val instanceof BookSummaryDto b && b.getTitle() != null)
                        ? b.getTitle() : (val != null ? val.toString() : "");
                    if (text.toLowerCase().startsWith(query)) {
                        table.setRowSelectionInterval(r, r);
                        table.scrollRectToVisible(table.getCellRect(r, 0, true));
                        return;
                    }
                }
            }
        });
    }

    protected <T> void runAsync(Callable<T> task, Consumer<T> onSuccess, Consumer<Exception> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (Exception ex) {
                    if (onError != null) {
                        onError.accept(ex);
                    } else {
                        ex.printStackTrace();
                    }
                }
            }
        }.execute();
    }
}
