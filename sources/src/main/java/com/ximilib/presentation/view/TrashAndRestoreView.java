package com.ximilib.presentation.view;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.application.service.BookCatalogService;
import com.ximilib.domain.event.BookStockChangedEvent;
import com.ximilib.domain.event.DomainEventPublisher;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.component.EmptyStatePanel;
import com.ximilib.presentation.component.SearchField;
import com.ximilib.presentation.util.IconFactory;
import com.ximilib.presentation.util.Illustrations;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;

import javax.swing.*;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class TrashAndRestoreView extends BaseViewPanel {

    private final BookCatalogService bookCatalogService;
    private final TrashTableModel tableModel = new TrashTableModel();
    private final List<BookSummaryDto> allDeletedBooks = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private JPanel centerCardPanel;
    private JTable trashTable;
    private JLabel lblStatus;
    private SearchField txtSearch;

    public TrashAndRestoreView() {
        this(AppContainer.getInstance().getBookCatalogService());
    }

    public TrashAndRestoreView(BookCatalogService service) {
        this.bookCatalogService = service != null ? service : AppContainer.getInstance().getBookCatalogService();

        initUI();
        loadTrashDataAsync();

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                loadTrashDataAsync();
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {}

            @Override
            public void ancestorMoved(AncestorEvent event) {}
        });

        DomainEventPublisher.subscribe(BookStockChangedEvent.class, event -> {
            SwingUtilities.invokeLater(this::loadTrashDataAsync);
        });
    }

    private void initUI() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("Thùng rác & Khôi phục");
        lblTitle.setFont(UITheme.FONT_TITLE_LARGE);
        lblTitle.setForeground(UITheme.TEXT_MAIN);

        lblStatus = new JLabel("Danh sách các đầu sách đã được chuyển vào thùng rác");
        lblStatus.setFont(UITheme.FONT_SMALL);
        lblStatus.setForeground(UITheme.TEXT_MUTED);

        JPanel crumb = createBreadcrumbBar("Trang chủ", "Thùng rác & Khôi phục", null);
        crumb.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleBox.add(crumb);
        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(lblStatus);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBox.setOpaque(false);
        txtSearch = new SearchField("Tìm sách đã xóa...");
        txtSearch.setPreferredSize(new Dimension(220, 38));
        bindDebouncedSearch(txtSearch, 200, this::applyTrashFilter);

        JButton btnRefresh = new JButton(IconFactory.createRefreshIcon(UITheme.ON_TINT, 16));
        btnRefresh.setPreferredSize(new Dimension(38, 38));
        btnRefresh.setBackground(UITheme.TINT);
        btnRefresh.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setToolTipText("Làm mới");
        btnRefresh.addActionListener(e -> loadTrashDataAsync());

        rightBox.add(txtSearch);
        rightBox.add(btnRefresh);

        headerPanel.add(titleBox, BorderLayout.WEST);
        headerPanel.add(rightBox, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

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

        trashTable = new JTable(tableModel);
        trashTable.setFont(UITheme.FONT_REGULAR);
        JScrollPane scroll = styleStandardTable(trashTable, 48, 3);

        trashTable.getColumnModel().getColumn(0).setPreferredWidth(380);
        trashTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        trashTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        trashTable.getColumnModel().getColumn(3).setPreferredWidth(100);

        trashTable.getColumnModel().getColumn(3).setCellRenderer(new ActionCell());
        trashTable.getColumnModel().getColumn(3).setCellEditor(new ActionCell());

        centerCardPanel = new JPanel(cardLayout);
        centerCardPanel.setOpaque(false);
        centerCardPanel.add(scroll, "TABLE");
        centerCardPanel.add(new EmptyStatePanel(
            Illustrations.EMPTY_TRASH,
            150,
            "Thùng rác đang trống",
            "Không có đầu sách nào bị xóa trong hệ thống."
        ), "EMPTY");

        card.add(centerCardPanel, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        main.add(card, BorderLayout.CENTER);

        add(main, BorderLayout.CENTER);
    }

    private void loadTrashDataAsync() {
        SwingWorker<List<BookSummaryDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<BookSummaryDto> doInBackground() {
                return bookCatalogService.getDeletedBooks();
            }

            @Override
            protected void done() {
                try {
                    List<BookSummaryDto> list = get();
                    allDeletedBooks.clear();
                    if (list != null) allDeletedBooks.addAll(list);
                    SwingUtilities.invokeLater(() -> applyTrashFilter());
                } catch (Exception ex) {
                    UiModalHelper.showToastError(TrashAndRestoreView.this, "Lỗi tải thùng rác: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void applyTrashFilter() {
        String kw = (txtSearch != null) ? txtSearch.getText().trim().toLowerCase() : "";
        List<BookSummaryDto> filtered = new ArrayList<>();
        for (BookSummaryDto b : allDeletedBooks) {
            String title = b.getTitle() != null ? b.getTitle().toLowerCase() : "";
            String author = b.getAuthor() != null ? b.getAuthor().toLowerCase() : "";
            if (kw.isEmpty() || title.contains(kw) || author.contains(kw)) {
                filtered.add(b);
            }
        }
        tableModel.setBooks(filtered);
        if (filtered.isEmpty()) {
            cardLayout.show(centerCardPanel, "EMPTY");
            lblStatus.setText(allDeletedBooks.isEmpty() ? "Thùng rác hiện đang trống." : "Không tìm thấy sách khớp từ khóa.");
        } else {
            cardLayout.show(centerCardPanel, "TABLE");
            lblStatus.setText("Tổng cộng có " + filtered.size() + " đầu sách trong thùng rác.");
        }
    }

    private void handleRestore(BookSummaryDto book) {
        UiModalHelper.showConfirm(this, "Khôi phục sách", "Khôi phục đầu sách \"" + book.getTitle() + "\" về Kho sách hoạt động?", "Hủy", "Khôi phục", () -> {
            try {
                bookCatalogService.restoreBook(book.getBookId());
                loadTrashDataAsync();
                UiModalHelper.showToastSuccess(this, "Đã khôi phục thành công đầu sách: " + book.getTitle());
            } catch (Exception ex) {
                UiModalHelper.showToastError(this, "Lỗi khôi phục sách: " + ex.getMessage());
            }
        });
    }

    private class TrashTableModel extends AbstractTableModel {
        private final String[] cols = {"Tên sách", "Tác giả", "Thể loại", "Thao tác"};
        private final List<BookSummaryDto> books = new ArrayList<>();

        public void setBooks(List<BookSummaryDto> list) {
            books.clear();
            if (list != null) books.addAll(list);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return books.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public boolean isCellEditable(int r, int c) { return c == 3; }

        @Override
        public Object getValueAt(int r, int c) {
            BookSummaryDto b = books.get(r);
            return switch (c) {
                case 0 -> b.getTitle();
                case 1 -> b.getAuthor();
                case 2 -> b.getCategoryName();
                case 3 -> b;
                default -> null;
            };
        }
    }

    private class ActionCell extends AbstractCellEditor implements javax.swing.table.TableCellRenderer, javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        private final JButton btnRestore = new JButton();
        private BookSummaryDto currentBook;

        ActionCell() {
            panel.setOpaque(false);
            btnRestore.setIcon(IconFactory.createRestoreIcon(UITheme.SUCCESS_TEXT, 14));
            btnRestore.setBackground(UITheme.SUCCESS_BG);
            btnRestore.setPreferredSize(new Dimension(32, 32));
            btnRestore.setFocusPainted(false);
            btnRestore.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnRestore.setToolTipText("Khôi phục");
            btnRestore.setBorder(new UITheme.RoundedBorder(UITheme.BORDER, 8));
            btnRestore.addActionListener(e -> {
                BookSummaryDto target = currentBook;
                fireEditingStopped();
                if (target != null) handleRestore(target);
            });
            panel.add(btnRestore);
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            panel.setOpaque(true);
            panel.setBackground(UITheme.getStripedRowBg(s, r));
            return panel;
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            if (v instanceof BookSummaryDto b) currentBook = b;
            return panel;
        }
        @Override public Object getCellEditorValue() { return currentBook; }
    }
}
