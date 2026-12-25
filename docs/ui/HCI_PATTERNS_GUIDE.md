# HƯỚNG DẪN TRA CỨU HCI DESIGN PATTERNS — DỰ ÁN XIMILIB

> Đối chiếu chuẩn 100% theo [hci_patterns_visual.html](HCI/hci_patterns_visual.html) (**62 Design Patterns — Chương 3 đến Chương 8**).
> Khi giảng viên chỉ vào bất kỳ màn hình nào và hỏi: *"Trong này có bao nhiêu pattern? Pattern nào? Dùng để làm gì? Vì sao phải dùng nó?"* — hãy tra mục màn hình tương ứng và **Lưu ý dễ gây bối rối** để trả lời chính xác tuyệt đối.

---

## I. TRA CỨU NHANH THEO TỪNG MÀN HÌNH UI

### 1. Khung Điều Hướng Chính (`MainDashboardFrame`, `SidebarPanel`, `TabbedViewPanel`)
Tổng số: **6 patterns**

| # | Pattern (Chuẩn `hci_patterns_visual.html`) | Chương | Vị trí trên UI | Dùng để làm gì & Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Visual Framework** | Ch.5 | Khung Sidebar trái + TopBar trên + bảng màu Pastel Pink (`UITheme`) xuyên suốt | Giữ cố định bố cục, màu, font để giảm chi phí học lại giao diện khi chuyển trang |
| 2 | **Global Navigation** | Ch.4 | Thanh `SidebarPanel` bên trái + ô tìm kiếm nhanh `Ctrl+F` trên TopBar | Cho phép nhảy trực tiếp giữa các phân hệ chính từ mọi màn hình *(Lưu ý: Sidebar trái cố định xuyên suốt vẫn là Global Navigation, không nhất thiết phải là header ngang)* |
| 3 | **Clear Entry Points** | Ch.4 | Các nút CTA trên TopBar (`+ Lập phiếu mượn`, `Thẻ Thư Viện`, `Đăng Nhập` / `Đăng Ký`) | Đưa 1–2 lối vào phổ biến nhất ra ngay trước mắt, tránh bày hàng trăm nút |
| 4 | **Card Stack (Tabs)** | Ch.5 | `TabBar` & `TabbedViewPanel` (`Kho sách \| Thể loại \| Thùng rác`; `Bàn lưu hành \| Trả sách`; `RBAC \| Cài đặt`) + phím `←` `→` | Chia nhóm nội dung trên cùng 1 vùng không gian, đổi nội dung bên trong mà không đổi ngữ cảnh/trang |
| 5 | **Escape Hatch** | Ch.4 | Nút `ESC` xóa `SearchField`, click ra ngoài đóng modal đọc (`CLOSE_MODAL`), nút `×` trên popup | Thoát khỏi trạng thái/modal bị giới hạn điều hướng để quay về an toàn |
| 6 | **Modal Panel** | Ch.4 | `UiModalHelper` khóa điều hướng ngoài khi cần xác nhận xóa/lưu hoặc xem chi tiết | Ép người dùng xử lý xong tác vụ quan trọng trước khi quay lại luồng chính |

---

### 2. Kho Sách (`BookCatalogView` & `BookDetailModalPanel`)
Tổng số: **10 patterns**

| # | Pattern | Chương | Vị trí trên UI | Dùng để làm gì & Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | Ch.4 | `Trang chủ > Kho Sách` (click `Trang chủ` để quay về) | Thể hiện cấu trúc phân cấp cha → con của dữ liệu và lối quay về nhanh *(không phải lịch sử duyệt web)* |
| 2 | **Alternative Views** | Ch.3 | Nút icon `btnViewToggle` chuyển đổi qua lại giữa **Bảng** và **Lưới ảnh bìa** (`BookCoverTile`) | Giữ nguyên 100% tập dữ liệu, chỉ đổi hình thức trình bày phù hợp thủ thư (bảng) và độc giả (lưới bìa) |
| 3 | **Dynamic Queries** | Ch.7 | `SearchField` (debounce 300ms) + `cmbCategory` + `cmbAvailability` | Lọc kết quả ngay tức thì khi gõ/chọn mà không cần bấm nút Tìm |
| 4 | **Sortable Table** | Ch.7 | Header cột `bookTable` có mũi tên tam giác `▲`/`▼` (`TableRowSorter`) | Sắp xếp tăng/giảm theo tên sách, tác giả, mã sách, số cuốn và biết rõ đang sort theo cột nào |
| 5 | **Row Striping** | Ch.7 | Xen kẽ nền trắng / hồng nhạt `TINT_LIGHT` trên các hàng bảng | Bảng có 8 cột rộng ngang, sọc nhẹ giúp mắt dóng ngang không bị nhảy dòng |
| 6 | **Jump to Item** | Ch.7 | Gõ chữ cái đầu trực tiếp khi bảng đang focus (`enableJumpToItem`) | Nhảy thẳng con trỏ chọn và cuộn tới đầu sách khớp ký tự **mà không lọc ẩn** các dòng khác |
| 7 | **Hover Tools** | Ch.6 | Icon Sửa/Xóa ở cột Thao tác đậm rõ khi rê chuột vào hàng; overlay `Xem chi tiết` / `Mượn sách` trên `BookCoverTile` | Ẩn bớt nhiễu thị giác, chỉ hiện công cụ khi rê chuột *(chỉ dùng cho Desktop có chuột)* |
| 8 | **Overview Plus Detail** | Ch.7 | `PaginationBar` (`Hiển thị 1–50 / 220 mục`) + bấm sách mở `BookDetailModalPanel` | Nắm tổng quan số lượng đồng thời xem sâu chi tiết khi cần |
| 9 | **Intriguing Branches** | Ch.3 | Trong `BookDetailModalPanel`: dải `Khám phá thêm:` với nút `Cùng tác giả` & `Cùng thể loại` | Gợi ý nhánh khám phá liên quan gắn theo ngữ cảnh sách đang xem |
| 10 | **Cancelability** | Ch.6 | Hủy `SwingWorker` tìm kiếm cũ khi gõ/đổi trang liên tiếp | Ngắt ngang tác vụ nền đang chạy dở để tránh ghi đè dữ liệu lỗi thời |

---

### 3. Báo Cáo & Thống Kê Định Kỳ (`ReportsDashboardView` & `TrendChartPanel`)
Tổng số: **11 patterns**

| # | Pattern | Chương | Vị trí trên UI | Dùng để làm gì & Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | Ch.4 | `Trang chủ > Thống kê thư viện` | Định hướng vị trí và quay về trang chủ |
| 2 | **Center Stage** | Ch.5 | Bảng dữ liệu `reportTable` chiếm phần lớn nhất ở trung tâm | Tập trung sự chú ý vào số liệu báo cáo chính |
| 3 | **Extras on Demand** | Ch.3 | Nút toggle `Bộ lọc nâng cao` ẩn/hiện `advancedFilterCard` | Giấu bộ lọc phụ khi không cần để nhường diện tích cho bảng báo cáo *(khác Responsive Disclosure vì đây là tùy chọn phụ không bắt buộc)* |
| 4 | **Multi-Y Graph** | Ch.7 | `TrendChartPanel`: Trục Y trái (Lượt mượn) & Trục Y phải (Tiền phạt) chia sẻ trục X ngày | Đối chiếu tương quan 2 đại lượng khác đơn vị trên cùng trục thời gian |
| 5 | **Datatips** | Ch.7 | Hộp tooltip tối màu hiện Ngày, Lượt mượn, Tiền phạt khi rê chuột lên cột | Xem số liệu chính xác trên biểu đồ mà không làm rối mặt biểu đồ *(khác Tooltip giải thích nút)* |
| 6 | **Data Spotlight** | Ch.7 | Rê/chọn 1 ngày thì ngày đó sáng rõ, các ngày khác mờ đi (`alpha = 80`) | Tập trung vào 1 cột nhưng vẫn giữ bối cảnh tổng thể để so sánh |
| 7 | **Data Brushing** | Ch.7 | Click 1 cột ngày trên biểu đồ tự động lọc bảng báo cáo theo ngày đó | Liên kết trực tiếp lựa chọn từ biểu đồ sang bảng chi tiết bên dưới |
| 8 | **Dynamic Queries** | Ch.7 | 4 bộ lọc nâng cao debounce 300ms + `DatePicker` (**Dropdown Chooser**) | Lọc tức thời theo thời gian thực |
| 9 | **Sortable Table & Row Striping** | Ch.7 | `reportTable` có mũi tên sort và nền sọc xen kẽ | Đọc và xếp hạng dữ liệu nhiều cột chính xác |
| 10 | **Smart Menu Items** | Ch.6 | Nút cập nhật trạng thái chỉ bật khi chọn dòng và đổi tooltip thành `"Cập nhật trạng thái phiếu #<id>"` | Cập nhật nhãn/ngữ cảnh theo đúng đối tượng đang chọn |
| 11 | **Dropdown Chooser** | Ch.8 | `DatePicker` chọn khoảng ngày trên thanh lọc | Panel lịch trực quan thay cho gõ chuỗi ngày thủ công |

---

### 4. Bàn Lưu Hành (`CirculationDeskView`) & Xử Lý Trả (`ReturnAndCompensationView`)
Tổng số: **11 patterns**

| # | Pattern | Chương | Vị trí trên UI | Dùng để làm gì & Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Two-Panel Selector** | Ch.3 | Trái: Form 3 bước nhập liệu; Phải: Giỏ sách mượn / Chi tiết phiếu & nghĩa vụ tài chính | Vừa thao tác đầu vào vừa thấy ngay kết quả tổng hợp đồng thời |
| 2 | **Sequence Map** | Ch.4 | 3 huy hiệu số `1 - 2 - 3` đổi màu theo tiến độ (chưa tới → đang làm → dấu tích xanh) | Chỉ rõ thứ tự quy trình tuyến tính *(khác Breadcrumbs phân cấp cha-con)* |
| 3 | **Illustrated Choices** | Ch.8 | Cặp nút `Mang về nhà` (icon Sách) / `Đọc tại chỗ` (icon Đồng hồ) | Dùng biểu tượng trực quan kèm chữ giúp phân biệt tức thì 2 hình thức mượn |
| 4 | **Autocompletion** | Ch.8 | Popup gợi ý độc giả (Bước 1) và đầu sách khả dụng (Bước 3) | Dự đoán khi gõ vài ký tự đầu, người dùng vẫn có thể nhập mã vạch trực tiếp |
| 5 | **Input Prompt** | Ch.8 | Placeholder trong ô tìm thẻ bạn đọc, mã vạch | Gợi ý định dạng bên trong ô để tiết kiệm diện tích |
| 6 | **Same-Page Error Messages** | Ch.8 | Viền đỏ ô sai + `lblInlineError` ngay trên nút xác nhận | Giữ nguyên dữ liệu đã nhập và chỉ rõ lỗi tại chỗ |
| 7 | **Prominent "Done" Button** | Ch.6 | Nút `XÁC NHẬN CHO MƯỢN` / `XÁC NHẬN TRẢ SÁCH` nổi bật ở cuối luồng | Kết thúc quy trình rõ ràng theo dòng đọc |
| 8 | **Progress Indicator** | Ch.6 | Khóa nút & đổi chữ `"Đang xử lý..."` trong lúc ghi CSDL | Báo hiệu đang xử lý và chống bấm đúp |
| 9 | **Responsive Disclosure** | Ch.5 | `ReturnAndCompensationView`: chỉ mở khối tính tiền phạt khi tổng tiền > 0 | Mở phần tiếp theo dựa trên lựa chọn/trạng thái vừa phát sinh *(khác Extras on Demand)* |
| 10 | **Button Groups** | Ch.6 | Cụm `Làm mới` + `Xác nhận` đặt cạnh nhau | Gom các hành động kết thúc/đặt lại phiên thao tác |
| 11 | **Cancelability** | Ch.6 | Nút `Làm mới`, hộp thoại xác nhận trước khi báo mất sách | Ngăn thao tác nhầm gây thay đổi lớn |

---

### 5. Hộp Thư Góp Ý (`FeedbackManagementView`)
Tổng số: **7 patterns**

| # | Pattern | Chương | Vị trí trên UI | Dùng để làm gì & Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | Ch.4 | `Trang chủ > Hộp Thư Góp Ý & Đánh Giá Dịch Vụ` | Định hướng vị trí trong ứng dụng |
| 2 | **Two-Panel Selector** | Ch.3 | Staff: Trái là bảng danh sách góp ý, Phải là `SectionCard` đọc chi tiết toàn văn | Đọc nội dung dài mà không cần mở modal rời |
| 3 | **Dynamic Queries** | Ch.7 | Staff: `SearchField` + `JComboBox` trạng thái lọc tức thì | Tìm nhanh góp ý chưa xử lý |
| 4 | **Sortable Table & Row Striping** | Ch.7 | Staff: `feedbackTable` | Dễ quét hàng và sắp xếp theo thời gian/trạng thái |
| 5 | **Smart Menu Items** | Ch.6 | Nút đổi nhãn thành `"Đánh Dấu Đã Xử Lý #<id>"` đúng theo dòng đang chọn | Phản hồi rõ ràng thao tác sẽ áp dụng cho góp ý nào |
| 6 | **Diagonal Balance** | Ch.5 | Reader: Tiêu đề ở **Trên-Trái**, nút `Gửi Góp Ý` đặt ở **Dưới-Phải** | Cân bằng trọng lượng thị giác theo dòng đọc tự nhiên Trên-Trái → Dưới-Phải |
| 7 | **Input Prompt & Same-Page Error Messages** | Ch.8 | Reader: Placeholder hướng dẫn + `lblReaderError` báo lỗi tại chỗ | Giữ nguyên form khi thiếu dữ liệu và báo lỗi ngay tại ô thiếu |

---

### 6. Form Nhập Liệu & Quản Lý (`LoginForm`, `RegisterForm`, `BookFormModalPanel`, `UserProfileModalPanel`, `SystemSettingsView`, `PatronManagementView`, `UserRoleManagementView`, `CategoryManagementView`, `TrashAndRestoreView`, `ReaderMyLoansView`, `ReaderBorrowRegistrationView`)

- **Titled Sections (Ch.5):** `RegisterForm` chia 3 nhóm đánh số `1. Thông tin cá nhân`, `2. Thông tin liên hệ`, `3. Tài khoản & Bảo mật`.
- **Right/Left Alignment (Ch.5):** `BookFormModalPanel` và `UserProfileModalPanel` canh lề phải cho nhãn (`SwingConstants.RIGHT`) đối diện ô nhập canh trái tạo trục dọc thẳng tắp dễ quét mắt.
- **Property Sheet (Ch.5):** `SystemSettingsView` bảng 2 cột `Mã Tham Số | Giá Trị Quy Định` cho phép sửa trực tiếp nhiều thuộc tính và `Lưu Thay Đổi` / `Hủy Thay Đổi`.
- **Liquid Layout (Ch.5):** `RegisterForm` bọc `JScrollPane` + cho phép resize; lưới `BookCatalogView` tự tính số cột theo chiều rộng cửa sổ.
- **Good Defaults (Ch.8):** `LoginFormPanel` nhớ tài khoản, `BookFormModalPanel` điền sẵn giá bìa `150000`, `3` cuốn, ISBN `"978-604-"`, ngày hôm nay *(là giá trị thật gửi được ngay, khác Input Prompt)*.
- **Forgiving Format (Ch.8):** `RegisterForm` tự chuẩn hóa khoảng trắng/dấu gạch ngang ở SĐT và CCCD.
- **Input Hints (Ch.8):** `PasswordPolicyChecklist` đặt bên ngoài ô mật khẩu (không biến mất khi gõ như Input Prompt) ở `RegisterForm`, `UserProfileModalPanel`, `UserRoleManagementView`.
- **Preview (Ch.6):** `ReaderBorrowRegistrationView` xem trước ảnh bìa, vị trí kệ và ngày hết hạn trả dự kiến ngay khi chọn sách/hình thức mượn.
- **Jump to Item (Ch.7):** `BookCatalogView`, `CategoryManagementView`, `PatronManagementView` hỗ trợ gõ chữ cái đầu để nhảy chọn nhanh dòng trên bảng.

---

## II. BẢNG TRA CỨU NHANH THEO 6 CHƯƠNG CỦA `hci_patterns_visual.html`

| Chương | Số Pattern trong tài liệu | Các Pattern XimiLib đã áp dụng thực tế |
|---|---|---|
| **Ch.3: Tổ chức nội dung (IA)** | 7 | `Two-Panel Selector`, `Alternative Views`, `Extras on Demand`, `Intriguing Branches` |
| **Ch.4: Định hướng (Navigation)** | 10 | `Global Navigation`, `Clear Entry Points`, `Modal Panel`, `Sequence Map`, `Breadcrumbs`, `Escape Hatch` |
| **Ch.5: Bố cục (Page Layout)** | 11 | `Visual Framework`, `Center Stage`, `Titled Sections`, `Card Stack (Tabs)`, `Right/Left Alignment`, `Diagonal Balance`, `Property Sheet`, `Responsive Disclosure`, `Liquid Layout` |
| **Ch.6: Tổ chức tác vụ (Actions)** | 11 | `Button Groups`, `Hover Tools`, `Prominent "Done" Button`, `Smart Menu Items`, `Preview`, `Progress Indicator`, `Cancelability` |
| **Ch.7: Đồ họa thông tin (Info Graphics)** | 13 | `Overview Plus Detail`, `Datatips`, `Data Spotlight`, `Dynamic Queries`, `Data Brushing`, `Row Striping`, `Sortable Table`, `Jump to Item`, `Multi-Y Graph` |
| **Ch.8: Giao diện nhập liệu (Forms)** | 10 | `Forgiving Format`, `Input Hints`, `Input Prompt`, `Autocompletion`, `Dropdown Chooser`, `Illustrated Choices`, `Good Defaults`, `Same-Page Error Messages` |

---

## III. BỘ CÂU TRẢ LỜI NHANH CÁC ĐIỂM DỄ GÂY BỐI RỐI KHI VẤN ĐÁP

1. **Two-Panel Selector vs Master-Detail:** Không nhất thiết Trái–Phải; Trên–Dưới vẫn là Two-Panel Selector miễn danh sách và chi tiết hiện **đồng thời**.
2. **Card Stack:** Dù tên là "Card Stack", thanh Tab ngang/dọc chính là Card Stack — miễn bấm tab chỉ **đổi nội dung bên trong**, không đổi ngữ cảnh/trang.
3. **Sequence Map vs Breadcrumbs:** `Sequence Map` là **thứ tự bước thời gian** (`1 → 2 → 3` ở Bàn lưu hành); `Breadcrumbs` là **cây phân cấp cha → con** (`Trang chủ > Kho Sách`), không phải lịch sử bấm.
4. **Extras on Demand vs Responsive Disclosure:** `Extras on Demand` giấu **tùy chọn phụ không bắt buộc** (`Bộ lọc nâng cao`); `Responsive Disclosure` mở phần **bắt buộc tiếp theo** tùy lựa chọn (`khối tiền phạt` khi tổng tiền > 0).
5. **Input Prompt vs Input Hints vs Good Defaults:** `Input Prompt` nằm **trong ô** và biến mất khi gõ; `Input Hints` nằm **ngoài ô** và giữ nguyên khi gõ (`PasswordPolicyChecklist`); `Good Defaults` là **giá trị thật** gửi được ngay.
6. **Jump to Item vs Dynamic Queries:** `Jump to Item` giữ nguyên toàn bộ bảng và chỉ **nhảy chọn + bôi sáng** dòng khớp chữ cái đầu; `Dynamic Queries` **lọc ẩn** các dòng không khớp.
7. **Datatips vs Tooltip:** `Datatips` hiện **số liệu chi tiết** của điểm/cột trên biểu đồ (`TrendChartPanel`); Tooltip giải thích chức năng của nút bấm.
8. **Data Spotlight vs Data Brushing:** `Data Spotlight` làm mờ các cột khác trên cùng biểu đồ; `Data Brushing` chọn trên biểu đồ để tô sáng/lọc đồng bộ sang bảng khác.
