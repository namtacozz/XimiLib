package com.ximilib.presentation.component;

import com.ximilib.application.dto.BookSummaryDto;
import com.ximilib.infrastructure.config.AppContainer;
import com.ximilib.presentation.util.UITheme;
import com.ximilib.presentation.util.UiModalHelper;
import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import raven.datetime.DatePicker;
import raven.modal.ModalDialog;
import raven.modal.component.SimpleModalBorder;
import raven.modal.option.Option;

public class BookFormModalPanel extends JPanel {

    private final BookSummaryDto existingBook;
    private JTextField txtTitle;
    private JTextField txtIsbn;
    private JTextField txtAuthor;
    private JComboBox<String> cmbCategory;
    private JComboBox<String> cmbPublisher;
    private JComboBox<String> cmbShelf;
    private JTextField txtPrice;
    private JSpinner spnCopies;
    private JFormattedTextField txtImportDate;
    private DatePicker importDatePicker;
    private JLabel lblInlineError;

    public BookFormModalPanel(BookSummaryDto book) {
        this.existingBook = book;
        setLayout(new BorderLayout());
        setOpaque(false);
        initUI();
    }

    public static void show(Component parent, BookSummaryDto book, Runnable onSaveSuccess) {
        BookFormModalPanel panel = new BookFormModalPanel(book);
        String title = (book == null) ? "Thêm Sách Mới" : "Chỉnh Sửa Thông Tin Sách";

        SimpleModalBorder border = new SimpleModalBorder(
            panel,
            title,
            UiModalHelper.cancelConfirmOptions("Hủy", (book == null) ? "Thêm sách" : "Lưu thay đổi"),
            (controller, action) -> {
                if (action == SimpleModalBorder.OK_OPTION) {
                    if (panel.validateForm()) {
                        try {
                            String t = panel.txtTitle.getText().trim();
                            String a = panel.txtAuthor.getText().trim();
                            String cat = (String) panel.cmbCategory.getSelectedItem();
                            String pub = (String) panel.cmbPublisher.getSelectedItem();
                            String shelf = (String) panel.cmbShelf.getSelectedItem();
                            String isbn = panel.txtIsbn.getText().trim();
                            int copies = (Integer) panel.spnCopies.getValue();
                            double price = 150000;
                            try {
                                String cleanPrice = panel.txtPrice.getText().trim().replace(".", "").replace(",", "");
                                price = Double.parseDouble(cleanPrice);
                            } catch (Exception ignored) {}

                            if (book == null) {
                                AppContainer.getInstance().getBookCatalogService().saveNewBook(t, a, cat, pub, shelf, isbn, price, copies);
                                controller.close();
                                UiModalHelper.showToastSuccess(parent, "Thêm sách thành công!");
                            } else {
                                AppContainer.getInstance().getBookCatalogService().updateBook(book.getBookId(), t, a, cat, pub, isbn, price);
                                controller.close();
                                UiModalHelper.showToastSuccess(parent, "Cập nhật thông tin sách thành công!");
                            }
                            if (onSaveSuccess != null) onSaveSuccess.run();
                        } catch (Exception ex) {
                            controller.consume();
                            UiModalHelper.showToastError(parent, "Lỗi lưu sách: " + ex.getMessage());
                        }
                    } else {
                        controller.consume();
                    }
                } else if (action == SimpleModalBorder.CANCEL_OPTION || action == SimpleModalBorder.CLOSE_OPTION) {
                    controller.close();
                }
            }
        );
        Option option = ModalDialog.createOption();
        option.setBackgroundClickType(Option.BackgroundClickType.BLOCK);
        option.getLayoutOption().setSize(520, 560);
        ModalDialog.showModal(parent, border, option, "BOOK_FORM_MODAL");
    }

    private void initUI() {
        JPanel form = new JPanel(new GridLayout(9, 2, 8, 8));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        form.setPreferredSize(new Dimension(460, 360));

        txtTitle = new JTextField(existingBook != null ? existingBook.getTitle() : "");
        txtTitle.putClientProperty("JTextField.placeholderText", "VD: Lập trình Java căn bản");
        String initIsbn = (existingBook != null && existingBook.getIsbn() != null && !existingBook.getIsbn().isBlank())
            ? existingBook.getIsbn() : "978-604-";
        txtIsbn = new JTextField(initIsbn);
        txtIsbn.putClientProperty("JTextField.placeholderText", "VD: 978-604-123456-7");
        txtAuthor = new JTextField(existingBook != null ? existingBook.getAuthor() : "");
        txtAuthor.putClientProperty("JTextField.placeholderText", "Tên tác giả chính");

        java.util.List<String> catList = new java.util.ArrayList<>();
        try {
            java.util.Map<Integer, String> catMap = AppContainer.getInstance().getBookCatalogService().getCategories();
            if (catMap != null && !catMap.isEmpty()) {
                catList.addAll(catMap.values());
            }
        } catch (Exception ignored) {}
        if (catList.isEmpty()) {
            catList.add("Công nghệ thông tin");
            catList.add("Khoa học tự nhiên");
            catList.add("Kinh tế - Quản trị");
            catList.add("Văn học & Nghệ thuật");
            catList.add("Ngoại ngữ");
            catList.add("Kỹ năng sống");
            catList.add("Tâm lý học");
        }
        cmbCategory = new JComboBox<>(catList.toArray(new String[0]));
        if (existingBook != null && existingBook.getCategoryName() != null) {
            cmbCategory.setSelectedItem(existingBook.getCategoryName());
        }

        String[] publishers = {"NXB Bách Khoa", "NXB Trẻ", "NXB Giáo Dục", "NXB Kim Đồng", "NXB Tri Thức", "NXB Khoa Học & Kỹ Thuật", "O'Reilly Media", "Addison-Wesley"};
        cmbPublisher = new JComboBox<>(publishers);
        cmbPublisher.setEditable(true);
        if (existingBook != null && existingBook.getPublisherName() != null) {
            cmbPublisher.setSelectedItem(existingBook.getPublisherName());
        }

        String[] shelves = {"Kệ IT-01 (Khu A)", "Kệ A1 - Toán & Lý luận (Khu A)", "Kệ A2 - Cơ khí & Kỹ thuật (Khu A)", "Kệ B1 - Văn học kinh điển (Khu B)", "Kệ B2 - Kỹ năng sống & Tâm lý (Khu B)", "Kệ C1 - Lập trình & Phần mềm (Khu C)", "Kệ C2 - Ngoại ngữ & Từ điển (Khu C)"};
        cmbShelf = new JComboBox<>(shelves);
        cmbShelf.setEditable(true);

        String initPrice = "150000";
        if (existingBook != null && existingBook.getPrice() > 0) {
            initPrice = String.valueOf((long) existingBook.getPrice());
        }
        txtPrice = new JTextField(initPrice);
        txtPrice.putClientProperty("JTextField.placeholderText", "VD: 150000");

        int initCopies = (existingBook != null && existingBook.getTotalCopies() > 0) ? existingBook.getTotalCopies() : 3;
        spnCopies = new JSpinner(new SpinnerNumberModel(initCopies, 1, 100, 1));
        if (existingBook != null) {
            spnCopies.setEnabled(false);
            cmbShelf.setEnabled(false);
        }

        txtImportDate = new JFormattedTextField();
        importDatePicker = UiModalHelper.createDatePicker(txtImportDate, false);
        importDatePicker.setSelectedDate(LocalDate.now());
        if (existingBook != null) {
            txtImportDate.setEnabled(false);
        }

        form.add(createRightLabel("Tên đầu sách (*):"));
        form.add(txtTitle);

        form.add(createRightLabel("Thể loại:"));
        form.add(cmbCategory);

        form.add(createRightLabel("Tác giả (*):"));
        form.add(txtAuthor);

        form.add(createRightLabel("Nhà xuất bản:"));
        form.add(cmbPublisher);

        form.add(createRightLabel("Vị trí kệ:"));
        form.add(cmbShelf);

        form.add(createRightLabel("Giá bìa (VNĐ):"));
        form.add(txtPrice);

        form.add(createRightLabel("Số lượng nhập kho:"));
        form.add(spnCopies);

        form.add(createRightLabel("Mã ISBN:"));
        form.add(txtIsbn);

        form.add(createRightLabel("Ngày nhập kho:"));
        form.add(txtImportDate);

        lblInlineError = UITheme.createInlineErrorLabel();
        lblInlineError.setBorder(BorderFactory.createEmptyBorder(8, 16, 0, 16));

        add(lblInlineError, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
    }

    private JLabel createRightLabel(String text) {
        JLabel lbl = new JLabel(text, SwingConstants.RIGHT);
        lbl.setFont(UITheme.FONT_SMALL.deriveFont(Font.BOLD));
        lbl.setForeground(UITheme.TEXT_MAIN);
        return lbl;
    }

    public boolean validateForm() {
        UITheme.setFieldError(txtTitle, lblInlineError, null);
        UITheme.setFieldError(txtAuthor, null, null);
        UITheme.setFieldError(txtPrice, null, null);

        if (txtTitle.getText().trim().isEmpty()) {
            UITheme.setFieldError(txtTitle, lblInlineError, "Vui lòng nhập tên đầu sách.");
            txtTitle.requestFocus();
            return false;
        }
        if (txtAuthor.getText().trim().isEmpty()) {
            UITheme.setFieldError(txtAuthor, lblInlineError, "Vui lòng nhập tên tác giả.");
            txtAuthor.requestFocus();
            return false;
        }
        String cleanPrice = txtPrice.getText().trim().replace(".", "").replace(",", "");
        try {
            if (Double.parseDouble(cleanPrice) <= 0) {
                UITheme.setFieldError(txtPrice, lblInlineError, "Giá bìa phải lớn hơn 0 VNĐ.");
                txtPrice.requestFocus();
                return false;
            }
        } catch (NumberFormatException ex) {
            UITheme.setFieldError(txtPrice, lblInlineError, "Giá bìa không hợp lệ.");
            txtPrice.requestFocus();
            return false;
        }
        return true;
    }
}
