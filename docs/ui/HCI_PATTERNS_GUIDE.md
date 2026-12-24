# HƯỚNG DẪN TRA CỨU HCI DESIGN PATTERNS — DỰ ÁN XIMILIB

> Tài liệu phục vụ vấn đáp cuối kỳ môn **Giao tiếp Người - Máy (HCI)** (theo bộ slide của Giảng viên Đặng Hoài Phương & sách *Designing Interfaces*, 2nd Edition — Jenifer Tidwell).
> Khi giảng viên chỉ vào bất kỳ màn hình nào, chỉ cần mở mục tương ứng bên dưới để trả lời đủ 4 ý: **Có bao nhiêu pattern → Pattern nào (ở đâu) → Dùng để làm gì → Vì sao phải dùng nó**.

---

## I. TRA CỨU NHANH THEO TỪNG MÀN HÌNH UI

### 1. Khung điều hướng chính (`MainDashboardFrame` & `SidebarPanel` & `TabbedViewPanel`)
Tổng số: **6 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Visual Framework** | Toàn bộ cửa sổ (`SidebarPanel` trái + TopBar trên + vùng nội dung `PAGE_BG`) | Giữ cố định khung điều hướng, bảng màu Pastel Pink (`UITheme`) và font `Segoe UI` trên mọi màn hình | Giảm chi phí học lại giao diện khi chuyển ngữ cảnh giữa các nghiệp vụ |
| 2 | **Global Navigation** | Thanh `SidebarPanel` bên trái + ô tìm kiếm nhanh `Ctrl+F` trên TopBar | Cho phép nhảy trực tiếp giữa các phân hệ chính bất kỳ lúc nào | Ứng dụng có nhiều chức năng quản lý (Kho sách, Mượn-Trả, Độc giả, Thống kê, Quản trị) |
| 3 | **Clear Entry Points** | Các nút CTA trên TopBar (`+ Lập phiếu mượn`, `Thẻ Thư Viện`, `Đăng Nhập` / `Đăng Ký`) | Đưa tác vụ thường dùng nhất ra vị trí dễ thấy ngay góc trên phải | Thỏa mãn tâm lý *Instant Gratification* — người dùng thực hiện được việc chính ngay |
| 4 | **Card Stack** | `TabBar` & `TabbedViewPanel` (Kho sách / Thể loại / Thùng rác; Bàn lưu hành / Trả sách; RBAC / Cài đặt) + hỗ trợ phím `←` / `→` | Gom các chức năng cùng nhóm vào tối đa 3 tab ngang trên cùng không gian | Tiết kiệm diện tích, quen thuộc với người dùng và tránh mở nhiều cửa sổ rời rạc |
| 5 | **Responsive Disclosure** | `SidebarPanel` lọc menu theo vai trò (`Admin`, `Librarian`, `Reader`, `Guest`) | Chỉ hiển thị các mục mà vai trò hiện tại được phép thao tác | Giảm nhiễu thị giác, tránh người dùng bấm vào tính năng không có quyền |
| 6 | **Escape Hatch** | Nút `ESC` xóa ô tìm kiếm `SearchField`, nút đóng `X` trên các popup/modal | Cho phép thoát nhanh khỏi trạng thái đang gõ hoặc popup mà không sợ mất dữ liệu | Thỏa mãn tâm lý *Safe Exploration* — người dùng tự tin khám phá ứng dụng |

---

### 2. Kho Sách (`BookCatalogView`)
Tổng số: **9 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | Thanh `Trang chủ > Kho Sách` góc trên trái (nhấn vào `Trang chủ` để quay về) | Cho biết vị trí hiện tại trong cấu trúc phân cấp và lối quay về nhanh | Giảm chi phí định hướng (*wayfinding*) |
| 2 | **Alternative Views** | Nút icon chuyển đổi qua lại giữa 2 chế độ xem (`btnViewToggle`) kèm tooltip chỉ rõ chế độ đang bật | Xem danh mục dạng bảng chi tiết 8 cột hoặc dạng lưới ảnh bìa trực quan (`BookCoverTile`) | Phục vụ cả thủ thư (cần đối chiếu mã, tồn kho dạng bảng) và độc giả (duyệt bìa sách) |
| 3 | **Button Groups** | Cụm nút phân trang `PaginationBar` & nhóm lọc trạng thái/thể loại đặt liền kề | Nhóm các điều khiển có tác dụng liên quan lại gần nhau | Dễ tìm kiếm chức năng và suy luận hành vi lọc dữ liệu |
| 4 | **Dynamic Queries** | `SearchField` (debounce 300ms) + `cmbCategory` + `cmbAvailability` | Lọc danh sách sách tức thời khi gõ hoặc chọn điều kiện, không cần bấm nút Tìm | Kết quả cập nhật ngay khuyến khích người dùng tinh chỉnh truy vấn linh hoạt |
| 5 | **Sortable Table** | Tiêu đề cột `bookTable` có mũi tên chỉ hướng sort (`TableRowSorter` + `TableHeaderRenderer`) | Sắp xếp theo tên sách, tác giả, mã sách, số cuốn tồn | Bảng có nhiều cột dữ liệu, người dùng cần sắp xếp lại theo tiêu chí quan tâm |
| 6 | **Row Striping** | Xen kẽ nền trắng / hồng nhạt `TINT_LIGHT` trên các hàng bảng | Giúp mắt gióng ngang qua 8 cột dữ liệu mà không bị nhảy dòng | Bảng nhiều cột (8 cột), cần giữ đúng hàng khi đọc từ trái sang phải |
| 7 | **Hover Tools** | Icon Sửa/Xóa ở cột `Thao tác` đậm rõ khi rê chuột vào dòng; overlay `Xem chi tiết` / `Mượn sách` (hoặc `Đặt trước` khi hết sách) trên `BookCoverTile` | Ẩn bớt độ nổi của công cụ phụ khi không thao tác, chỉ hiện rõ tại đối tượng đang rê chuột | Giao diện danh sách sạch sẽ, tập trung vào nội dung sách |
| 8 | **Overview Plus Detail** | Thanh `PaginationBar` hiển thị `Hiển thị 1–50 / N mục` + bấm vào sách mở `BookDetailModalPanel` | Nắm quy mô tập kết quả tổng thể đồng thời xem chi tiết 1 đầu sách khi cần | Tách thông tin tóm tắt khỏi thông tin chi tiết (vị trí kệ, tóm tắt, đánh giá) |
| 9 | **Cancelability** | Hủy `SwingWorker` tìm kiếm cũ khi người dùng gõ tiếp hoặc đổi trang nhanh | Ngắt tác vụ nền lỗi thời để không ghi đè dữ liệu mới | Tránh giật lag và hiển thị sai kết quả khi thao tác nhanh |

---

### 3. Báo Cáo & Thống Kê Định Kỳ (`ReportsDashboardView`)
Tổng số: **10 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | Thanh `Trang chủ > Thống kê thư viện` | Định hướng vị trí và quay về trang chủ bằng 1 cú click | Người dùng luôn biết mình đang ở phân hệ nào |
| 2 | **Center Stage** | Bảng dữ liệu `reportTable` chiếm phần trung tâm lớn nhất, phía trên là KPI & Biểu đồ | Đặt dữ liệu báo cáo chi tiết làm trọng tâm chính để đọc và đối soát | Chiếm diện tích lớn nhất (>2x) giúp người dùng tập trung vào số liệu chính |
| 3 | **Multi-Y Graph** | `TrendChartPanel`: Trục Y trái (Lượt mượn - hồng) & Trục Y phải (Tiền phạt - vàng cam) cùng chia sẻ trục X ngày | So sánh tương quan giữa lượt mượn và doanh thu phạt theo từng ngày trên 1 biểu đồ | Hai đại lượng khác đơn vị (lượt vs VNĐ) nhưng cần đối chiếu theo cùng trục thời gian |
| 4 | **Datatips** | Hộp tooltip nổi màu tối khi rê chuột vào từng cột trên `TrendChartPanel` | Hiện chính xác Ngày, Lượt mượn và Tiền phạt (định dạng VNĐ) | Tránh làm rối biểu đồ bằng quá nhiều chữ nhưng vẫn xem được số liệu chính xác |
| 5 | **Data Spotlight** | Khi rê/chọn 1 ngày trên biểu đồ, ngày đó sáng rõ với nền `TINT_LIGHT`, các ngày khác làm mờ | Làm nổi bật điểm dữ liệu đang quan tâm giữa nhiều cột | Giúp mắt tập trung ngay vào cột/điểm đang kiểm tra |
| 6 | **Data Brushing** | Click vào 1 cột ngày trên `TrendChartPanel` tự động lọc bảng báo cáo theo ngày đó (click lại để bỏ) | Liên kết tương tác trực tiếp giữa biểu đồ tổng quan và bảng chi tiết bên dưới | Chọn ngày trên biểu đồ trực quan hơn nhập ngày bằng tay |
| 7 | **Dynamic Queries** | 4 thanh bộ lọc nâng cao (`CardLayout`) theo từng loại báo cáo + debounce 300ms | Lọc tức thời theo độc giả, hình thức, trạng thái, khoảng ngày | Tập dữ liệu thống kê lớn, cần lọc nhanh để tìm đúng nhóm bản ghi |
| 8 | **Sortable Table** | Bảng `reportTable` (`TableRowSorter`) ở cả 4 loại báo cáo | Sắp xếp theo mã phiếu, hạn trả, số tiền nợ phạt hoặc lượt mượn | Hỗ trợ phân tích xếp hạng và tìm phiếu quá hạn lâu nhất |
| 9 | **Row Striping** | Áp dụng qua `styleStandardTable` cho bảng báo cáo | Phân tách các dòng dữ liệu dày đặc cột | Tránh đọc nhầm dòng khi đối chiếu số tiền phạt hay ngày trả |
| 10 | **Smart Menu Items** | Nút `Cập nhật trạng thái` chỉ hiện ở báo cáo Lượt mượn và chỉ bật (`setEnabled`) khi đã chọn 1 dòng | Ngăn thao tác sai ngữ cảnh và dẫn hướng đúng quy trình | Tránh người dùng bấm nút rồi mới nhận thông báo lỗi |

---

### 4. Bàn Lưu Hành Sách (`CirculationDeskView`) & Xử Lý Trả & Bồi Hoàn (`ReturnAndCompensationView`)
Tổng số: **9 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Two-Panel Selector** | Chia 2 cột: Trái là form nhập 3 bước, Phải là giỏ sách chuẩn bị mượn / chi tiết phiếu & nghĩa vụ tài chính | Vừa thao tác chọn đầu vào bên trái, vừa thấy ngay kết quả tổng hợp bên phải | Giảm chi phí nhận thức, không cần chuyển trang qua lại |
| 2 | **Sequence Map** | 3 huy hiệu số `1 - 2 - 3` tự động chuyển trạng thái (chưa tới → đang làm → dấu tích xanh hoàn thành) | Chỉ rõ tiến độ hiện tại trong quy trình 3 bước lập phiếu / trả sách | Thủ thư thao tác nhanh tại quầy nhìn vào biết ngay còn thiếu bước nào |
| 3 | **Autocompletion** | Popup gợi ý độc giả (Bước 1) và gợi ý đầu sách khả dụng (Bước 3 `CirculationDeskView`) | Dự đoán và liệt kê gợi ý khi gõ tên/mã | Giảm thao tác gõ phím, hạn chế sai chính tả mã thẻ/mã sách |
| 4 | **Input Prompt** | Placeholder trong ô nhập mã thẻ, mã vạch cuốn sách | Hướng dẫn định dạng nhập liệu ngay trong ô trống mà không tốn diện tích nhãn | Tiết kiệm không gian cho cột trái 380px |
| 5 | **Same-Page Error Messages** | `lblInlineError` ngay trên nút xác nhận + viền đỏ ô bị lỗi (`UITheme.setFieldError`) | Hiển thị lỗi thiếu thẻ, thẻ khóa, giỏ rỗng ngay tại form | Lỗi không tự biến mất như Toast, giúp thủ thư biết chính xác cần sửa ô nào |
| 6 | **Prominent "Done" Button** | Nút `XÁC NHẬN CHO MƯỢN` / `XÁC NHẬN TRẢ SÁCH` màu `PRIMARY` đặt ở cuối dòng trực quan | Kết thúc luồng nghiệp vụ nổi bật nhất | Dẫn mắt người dùng từ trên xuống dưới, từ trái sang phải tới hành động chốt |
| 7 | **Progress Indicator** | Khóa nút xác nhận và đổi nhãn `"Đang xử lý..."` khi đang lưu CSDL | Báo hệ thống đang xử lý, chống bấm đúp tạo trùng phiếu mượn | Giao dịch CSDL cần đảm bảo không bị gửi 2 lần |
| 8 | **Responsive Disclosure** | `ReturnAndCompensationView`: chỉ mở `financeCard` (chi tiết phạt/bồi thường) khi tổng tiền > 0 | Ẩn khối tính tiền phức tạp khi trả sách bình thường đúng hạn | Giảm rối mắt cho trường hợp phổ biến nhất (trả đúng hạn không phạt) |
| 9 | **Cancelability & Button Groups** | Nút `Làm mới` đặt cạnh nút xác nhận; hộp thoại xác nhận khi chọn `Báo mất sách` | Hủy phiên nhập hiện tại hoặc ngăn thao tác báo mất nhầm | An toàn cho nghiệp vụ tài chính & trạng thái sách |

---

### 5. Hộp Thư Góp Ý (`FeedbackManagementView`)
Tổng số: **6 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Breadcrumbs** | `Trang chủ > Hộp Thư Góp Ý` | Định hướng vị trí và quay về trang chủ | Thống nhất định hướng toàn ứng dụng |
| 2 | **Two-Panel Selector** | Giao diện Thủ thư/Admin: Trái là bảng góp ý, Phải là `SectionCard` xem toàn bộ nội dung | Chọn 1 dòng bên trái để đọc đầy đủ nội dung dài bên phải mà không cần mở modal | Nội dung góp ý thường dài, bị cắt ngắn trong ô bảng 38px |
| 3 | **Dynamic Queries** | `SearchField` + `JComboBox` lọc `Chưa xử lý` / `Đã xử lý` | Lọc nhanh các góp ý cần xử lý | Giúp nhân viên không bỏ sót góp ý mới |
| 4 | **Sortable Table & Row Striping** | `feedbackTable` dùng `styleStandardTable` | Sắp xếp theo thời gian, trạng thái và giữ thẳng hàng khi đọc | Tăng tốc độ quét bảng dữ liệu |
| 5 | **Input Prompt** | Placeholder trong ô tiêu đề và nội dung (giao diện Độc giả) | Gợi ý cách viết tiêu đề và mô tả sự cố | Giúp độc giả nhập đúng trọng tâm |
| 6 | **Same-Page Error Messages & Progress Indicator** | `lblReaderError` + khóa nút `Đang gửi...` khi submit | Báo lỗi bỏ trống tại chỗ và chống gửi trùng | Trải nghiệm phản hồi rõ ràng, không mất ngữ cảnh |

---

### 6. Đăng Nhập (`LoginForm` & `LoginFormPanel`), Đăng Ký (`RegisterForm`), Đổi Mật Khẩu (`UserProfileModalPanel`), Biểu Mẫu Sách (`BookFormModalPanel`)
Tổng số: **8 patterns**

| # | Pattern | Vị trí trên UI | Dùng để làm gì | Vì sao phải sử dụng |
|---|---|---|---|---|
| 1 | **Titled Sections** | `RegisterForm` chia 3 khối: `1. Thông tin cá nhân`, `2. Thông tin liên hệ`, `3. Tài khoản & Bảo mật` | Gom 9 trường nhập liệu thành 3 nhóm logic | Form dài sẽ rất ngợp nếu không phân nhóm rõ ràng |
| 2 | **Good Defaults** | `LoginFormPanel` nhớ tên đăng nhập & tick `Ghi nhớ`; `BookFormModalPanel` điền sẵn `"978-604-"`, `150000`, `3` cuốn, ngày hôm nay | Giảm số trường người dùng phải gõ tay | Nguyên tắc nhập liệu: cung cấp giá trị mặc định hợp lý bất cứ khi nào có thể |
| 3 | **Forgiving Format** | `RegisterForm` tự loại bỏ khoảng trắng, dấu `.`, `-` ở SĐT và CCCD trước khi kiểm tra | Chấp nhận các cách gõ quen thuộc như `0905 123 456` | Máy tính nên tự chuẩn hóa dữ liệu thay vì bắt lỗi gò bó người dùng |
| 4 | **Input Hints** | `PasswordPolicyChecklist` (4 tiêu chí mật khẩu xanh/xám theo thời gian thực) ở `RegisterForm`, `UserProfileModalPanel`, `UserRoleManagementView` | Cho biết ngay mật khẩu đã đủ mạnh chưa trong lúc gõ | Nhãn "Mật khẩu" không đủ nói rõ quy tắc phức tạp (chữ hoa, số, ký tự đặc biệt) |
| 5 | **Input Prompt** | Placeholder trên toàn bộ các ô nhập liệu | Hiển thị ví dụ dữ liệu ngay trong ô | Tiết kiệm diện tích form và làm rõ định dạng mong muốn |
| 6 | **Same-Page Error Messages** | Banner lỗi ở `LoginFormPanel`; viền đỏ + nhãn lỗi inline dưới ô/cuối form ở `RegisterForm`, `BookFormModalPanel`, `UserProfileModalPanel` | Báo chính xác trường nào sai ngay trên cùng trang | Người dùng thấy ngay lỗi và sửa tại chỗ mà không phải đóng hộp thoại |
| 7 | **Prominent "Done" Button & Keyboard Only** | Nút `ĐĂNG NHẬP` / `TẠO TÀI KHOẢN` nổi bật cuối form + `getRootPane().setDefaultButton(...)` | Nhấn `Enter` ở bất kỳ ô nào để gửi form ngay | Hỗ trợ người dùng quen thao tác bàn phím (`Keyboard Only`) |
| 8 | **Liquid Layout** | `RegisterForm` bọc trong `JScrollPane` và cho phép thay đổi kích thước | Tự cuộn khi màn hình laptop độ phân giải thấp (768p) | Không bị che mất nút `TẠO TÀI KHOẢN` ở đáy cửa sổ |

---

### 7. Quản Trị & Trang Chủ (`PatronManagementView`, `UserRoleManagementView`, `SystemSettingsView`, `CategoryManagementView`, `TrashAndRestoreView`, `ReaderMyLoansView`, `ReaderBorrowRegistrationView`, `StaffHomePanel`, `ReaderHomePanel`)

- **Property Sheet (`SystemSettingsView`)**: Bảng 2 cột `Mã Tham Số | Giá Trị Quy Định` cho phép sửa nhiều dòng cùng lúc, lưu hàng loạt các dòng thay đổi hoặc bấm `Hủy Thay Đổi` (**Cancelability**) để hoàn tác về giá trị gốc, kèm kiểm tra rỗng bằng **Same-Page Error Messages**.
- **Two-Panel Selector (`ReaderBorrowRegistrationView`)**: Cột trái tìm/chọn sách (có `EmptyStatePanel`), cột phải xem trước bìa, chọn mã vạch, hình thức mượn, xem trước hạn trả và xác nhận (tự đổi nút sang `ĐẶT TRƯỚC` khi hết sách — **Smart Menu Items**).
- **Dynamic Queries + Sortable Table + Row Striping**: Đồng bộ trên toàn bộ các bảng quản lý (`PatronManagementView`, `UserRoleManagementView`, `CategoryManagementView`, `TrashAndRestoreView`, `ReaderMyLoansView`).
- **Clear Entry Points + Datatips + Cancelability (`StaffHomePanel`, `ReaderHomePanel`)**: 4 thẻ KPI có tooltip giải thích và click để mở thẳng phân hệ; carousel sách mới có nút `<` `>` điều khiển và tự dừng auto-slide khi rê chuột hoặc rời màn hình.

---

## II. BẢNG TRA CỨU NGƯỢC THEO 6 CHƯƠNG SLIDE HCI

| Chương Slide | Tên Pattern trong Slide | Màn hình áp dụng trong XimiLib |
|---|---|---|
| **Ch. 3: Tổ chức nội dung** | Two-Panel Selector | `CirculationDeskView`, `ReturnAndCompensationView`, `FeedbackManagementView` (Staff), `ReaderBorrowRegistrationView` |
| | Alternative Views | `BookCatalogView` (Bảng / Lưới ảnh bìa) |
| | Responsive Disclosure | `SidebarPanel`, `BookCatalogView` (nút Xóa đã chọn), `ReturnAndCompensationView` (khối tiền phạt) |
| **Ch. 4: Định hướng** | Global Navigation | `SidebarPanel` + TopBar Search (`MainDashboardFrame`) |
| | Clear Entry Points | TopBar CTA, `StaffHomePanel` KPI Cards & Thao tác nhanh, `UserRoleManagementView` (`+ Thêm nhân viên`) |
| | Breadcrumbs | `BookCatalogView`, `ReportsDashboardView`, `FeedbackManagementView`, `PatronManagementView`, `UserRoleManagementView`, `SystemSettingsView`, `CategoryManagementView`, `TrashAndRestoreView`, `ReaderMyLoansView` |
| | Sequence Map | `CirculationDeskView` (Bước 1-2-3), `ReturnAndCompensationView` (Bước 1-2-3) |
| | Modal Panel & Escape Hatch | `UiModalHelper` (`CLOSE_MODAL` cho popup đọc), `SearchField` (`ESC`), nút `X` đóng popup |
| **Ch. 5: Bố cục** | Visual Framework | `MainDashboardFrame` + `UITheme` + `BaseViewPanel` |
| | Center Stage | `ReportsDashboardView`, `BookCatalogView` |
| | Titled Sections | `RegisterForm` (3 nhóm), `UserProfileModalPanel` |
| | Card Stack | `TabbedViewPanel` + `TabBar` |
| | Property Sheet | `SystemSettingsView` |
| | Liquid Layout | `RegisterForm` (`JScrollPane`), `BookCatalogView` lưới co giãn theo chiều rộng |
| **Ch. 6: Tác vụ** | Button Groups | `PaginationBar`, `ReturnAndCompensationView` (`Làm mới | Xác nhận`), `SystemSettingsView` (`Hủy | Tải lại | Lưu`) |
| | Hover Tools | `BookCatalogView` (icon Sửa/Xóa khi hover hàng), `BookCoverTile` (nút hành động khi rê chuột) |
| | Prominent "Done" Button | `LoginFormPanel`, `RegisterForm`, `CirculationDeskView`, `ReturnAndCompensationView` |
| | Smart Menu Items | `ReportsDashboardView` (`btnUpdateStatus`), `BookCoverTile` (`Mượn sách`/`Đặt trước`), `PatronManagementView` (khóa gia hạn khi chưa cấp thẻ), `ReaderMyLoansView` (tooltip lý do khóa gia hạn) |
| | Progress Indicator & Cancelability | `CirculationDeskView` (khóa nút đang xử lý), `BookCatalogView` (hủy `SwingWorker` cũ), `SystemSettingsView` (Hủy thay đổi), `ReaderHomePanel` (dừng auto-slide) |
| **Ch. 7: Nhập liệu** | Good Defaults | `LoginFormPanel`, `BookFormModalPanel`, `ReaderMyLoansView` |
| | Forgiving Format | `RegisterForm` (SĐT, CCCD) |
| | Autocompletion | `CirculationDeskView` (Bước 1 độc giả & Bước 3 sách), `ReturnAndCompensationView` (Bước 1 độc giả) |
| | Input Hints & Input Prompt | `PasswordPolicyChecklist`, `SearchField`, các ô nhập trong form & modal |
| | Same-Page Error Messages | `LoginFormPanel`, `RegisterForm`, `BookFormModalPanel`, `UserProfileModalPanel`, `CirculationDeskView`, `ReturnAndCompensationView`, `FeedbackManagementView`, `SystemSettingsView`, `CategoryManagementView`, `UserRoleManagementView` |
| **Ch. 8: Đồ họa thông tin** | Multi-Y Graph | `TrendChartPanel` (Lượt mượn + Tiền phạt) |
| | Datatips | `TrendChartPanel` (tooltip hover), `StaffHomePanel` (KPI tooltips), `BookTitleCellRenderer` |
| | Data Spotlight | `TrendChartPanel` (làm nổi cột đang rê/chọn, làm mờ cột khác) |
| | Data Brushing | `TrendChartPanel` click ngày lọc bảng trong `ReportsDashboardView` |
| | Overview Plus Detail | `PaginationBar` (Hiển thị X–Y / Tổng), `BookCatalogView` → `BookDetailModalPanel` |
| | Dynamic Queries | `BookCatalogView`, `ReportsDashboardView`, `FeedbackManagementView`, `PatronManagementView`, `UserRoleManagementView`, `CategoryManagementView`, `TrashAndRestoreView`, `ReaderMyLoansView`, `ReaderBorrowRegistrationView` |
| | Row Striping & Sortable Table | `BaseViewPanel.styleStandardTable`, `BookCatalogView`, `TableHeaderRenderer` |
