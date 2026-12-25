# Ghi chú ôn vấn đáp: Định hướng giao diện XimiLib

Tổng hợp định nghĩa theo slide bài giảng và vị trí đối chiếu trên ứng dụng XimiLib.


## 1. Khái niệm gốc và chi phí định hướng (Slide 2 đến 5)

> Biển chỉ đường (Signposts): Các đặc điểm trên giao diện giúp người dùng xác định vị trí của họ, ví dụ page and window titles, breadcrumbs, tabs.
> Tìm đường (Wayfinding): Bố trí nội dung, tác vụ ở các vị trí hợp lý và dùng nhãn hợp lý để người dùng biết đi đâu tiếp.
> Chi phí định hướng: Thời gian để người sử dụng tìm được chức năng mong muốn. Chi phí này gồm hai phần là chi phí nhận thức (suy nghĩ, đọc hiểu nhãn) và số lần chuyển ngữ cảnh (đổi trang, mở hộp thoại).
> Nguyên lý thiết kế: "Tập trung vào việc làm thỏa mãn số đông người dùng, hơn là tất cả người dùng." Trong XimiLib, các tác vụ dùng hằng ngày của thủ thư và độc giả được đưa ra ngay thanh TopBar và Trang chủ.


## 2. Chi phí định hướng của 3 chức năng quan trọng nhất

| Chức năng | Cách mở | Chuyển ngữ cảnh | Chi phí nhận thức | Thời gian tìm thấy |
|---|---|---|---|---|
| 1. Tìm và lọc sách | Bấm Ctrl + F từ bất kỳ đâu hoặc gõ vào ô tìm kiếm trên TopBar rồi Enter. | 0 đến 1 lần (nhảy thẳng sang Kho sách đã lọc). | Rất thấp vì ô tìm kiếm nằm cố định ở giữa TopBar. | Khoảng 1.5 giây |
| 2. Lập phiếu mượn tại quầy | Bấm nút + Lập phiếu mượn ở góc phải TopBar hoặc chọn Mượn - Trả ở Sidebar. | 0 lần trong lúc thao tác vì cả 3 bước và giỏ sách nằm trên 1 màn hình Split-View. | Thấp vì 3 bước được đánh số [1], [2], [3] kèm gợi ý thẻ tự động. | Khoảng 2 giây mở (5 giây xong) |
| 3. Trả sách và thu phạt VietQR | Vào Mượn - Trả, mở tab Xử lý trả & Bồi hoàn, quét mã rồi bấm Xác nhận mở QR. | 1 lần khi mở hộp thoại mã QR Napas247. | Rất thấp vì phần mềm tự tính tiền phạt trễ hạn và bồi thường. | Khoảng 3 giây |

![Hình 2.1: Tìm sách bằng Ctrl + F ở thanh TopBar](./screenshots_navigation/fig_2_1.png)
*Hình 2.1: Tìm sách bằng Ctrl + F ở thanh TopBar*

![Hình 2.2: Màn hình lập phiếu mượn chia 2 cột trên cùng 1 trang](./screenshots_navigation/fig_2_2.png)
*Hình 2.2: Màn hình lập phiếu mượn chia 2 cột trên cùng 1 trang*

![Hình 2.3: Màn hình trả sách và hộp thoại thanh toán VietQR](./screenshots_navigation/fig_2_3.png)
*Hình 2.3: Màn hình trả sách và hộp thoại thanh toán VietQR*


## 3. Bảy mô hình định hướng (Slide 5 đến 11)

### 3.1. Hub and Spoke (có, biến thể Dashboard)
Slide định nghĩa màn hình chính liệt kê các chức năng của phần mềm; khi đã vào một phần, muốn sang phần khác thì phải quay lại màn hình chính (như hệ điều hành PC, iOS, Android, máy ATM). Trong XimiLib, màn hình Trang chủ (StaffHomePanel, ReaderHomePanel) tập hợp các chỉ số KPI, danh sách sách mới và khung Thao tác nhanh để người dùng rẽ nhánh vào từng phân hệ. Vì giao diện Desktop có thêm thanh Sidebar thường trực bên trái, người dùng vẫn có thể nhảy thẳng sang trang khác mà không bị ép lùi về Trang chủ.

![Hình 3.1: Trang chủ Thủ thư với cụm Thao tác nhanh](./screenshots_navigation/fig_3_1.png)
*Hình 3.1: Trang chủ Thủ thư với cụm Thao tác nhanh*

![Hình 3.2: Trang chủ Độc giả với cảnh báo quá hạn và sách mới](./screenshots_navigation/fig_3_2.png)
*Hình 3.2: Trang chủ Độc giả với cảnh báo quá hạn và sách mới*

### 3.2. Fully Connected (có)
Theo slide, mọi page hoặc window đều được liên kết với nhau (thường gặp ở các website quy mô vừa). XimiLib thể hiện mô hình này ở hai chỗ: thanh Sidebar bên trái luôn giữ cố định giúp nhảy thẳng tới bất kỳ phân hệ chính nào chỉ bằng một cú click, và trong cửa sổ Chi tiết sách có sẵn link Tác giả và Thể loại (kèm mũi tên ↗) để nhảy thẳng sang trang Kho sách đã lọc sẵn.

![Hình 3.3: Thanh Sidebar cố định bên trái](./screenshots_navigation/fig_3_3.png)
*Hình 3.3: Thanh Sidebar cố định bên trái*

![Hình 3.4: Link Tác giả và Thể loại trong Chi tiết sách](./screenshots_navigation/fig_3_4.png)
*Hình 3.4: Link Tác giả và Thể loại trong Chi tiết sách*

### 3.3. Multi-Level (có)
Các page chính liên kết lẫn nhau, còn các subpage chỉ liên kết nội bộ trong từng nhánh (thường dùng cho website lớn). XimiLib chia làm hai tầng rõ ràng: tầng 1 là thanh Sidebar nối các phân hệ lớn; tầng 2 dùng TabbedViewPanel tạo các tab ngang chuyển đổi nội bộ bên trong phân hệ đó, chẳng hạn Kho sách có 3 tab con (Kho sách, Quản lý thể loại, Thùng rác & Khôi phục) và Mượn - Trả có 2 tab con.

![Hình 3.5: Các tab con tầng 2 trong Kho sách](./screenshots_navigation/fig_3_5.png)
*Hình 3.5: Các tab con tầng 2 trong Kho sách*

![Hình 3.6: Các tab con tầng 2 trong mục Mượn - Trả](./screenshots_navigation/fig_3_6.png)
*Hình 3.6: Các tab con tầng 2 trong mục Mượn - Trả*

### 3.4. Stepwise (có, gom lên một màn hình)
Các page hoặc window liên kết theo một trật tự xác định trước, giống slideshow, wizard cài đặt, bài thi trắc nghiệm hay khảo sát. Ở Bàn lưu hành và Xử lý trả sách, thủ thư phải đi đúng 3 bước tuần tự: [1] quét thẻ kiểm tra độc giả, [2] chọn hình thức mượn hoặc tình trạng sách, [3] quét mã vạch sách. Điểm khác biệt kỹ thuật là nhóm gom cả 3 bước này lên cùng một màn hình Split-View để giữ số lần chuyển ngữ cảnh bằng 0, thay vì tách thành 3 hộp thoại rời rạc.

![Hình 3.7: Quy trình 3 bước tuần tự tại Bàn lưu hành](./screenshots_navigation/fig_3_7.png)
*Hình 3.7: Quy trình 3 bước tuần tự tại Bàn lưu hành*

![Hình 3.8: Quy trình 3 bước tuần tự tại màn hình Trả sách](./screenshots_navigation/fig_3_8.png)
*Hình 3.8: Quy trình 3 bước tuần tự tại màn hình Trả sách*

### 3.5. Pyramid (không dùng)
Mô hình này giống Stepwise ở chỗ đi tuần tự qua nút Back và Next, nhưng có thêm một trang trung tâm (mục lục) cho phép nhảy thẳng đến trang bất kỳ (ví dụ sách điện tử Ebook). XimiLib là phần mềm quản lý cơ sở dữ liệu thư viện nên không có nội dung đọc tuần tự kiểu Ebook.

### 3.6. Pan-and-Zoom (không dùng)
Slide mô tả đây là mô hình cung cấp thao tác kéo (pan), phóng to (zoom in) và thu nhỏ (zoom out), như Google Map hay phần mềm xem ảnh lớn. XimiLib hiển thị sách và bạn đọc dạng bảng JTable kết hợp phân trang (PaginationBar) và bộ lọc, không có bản đồ hay vùng vẽ cần phóng to thu nhỏ.

### 3.7. Flat Navigation (không áp dụng ở cấp hệ thống)
Trang nội dung chính luôn giữ nguyên ở giữa và các công cụ khác đặt xung quanh (ví dụ Photoshop, PowerPoint). XimiLib có nhiều phân hệ nghiệp vụ khác nhau nên dùng CardLayout để chuyển màn hình, chỉ mượn ý tưởng giữ nguyên một khung nhìn tại màn hình Split-View ở Bàn lưu hành.


## 4. Năm mẫu thiết kế cấu trúc định hướng (Slide 12 đến 20)

### 4.1. Global Navigation (có)
Mẫu này dùng một phần nhỏ cố định của page hoặc window để đặt các liên kết tới chức năng chính, áp dụng cho hầu hết ứng dụng có nhiều chức năng. Trong XimiLib, phần này là thanh TopBar ở mép trên (ô tìm kiếm Ctrl + F, nút + Lập phiếu mượn, chuông thông báo) và thanh Sidebar bên trái.

![Hình 4.1: Global Navigation gồm thanh TopBar và Sidebar cố định](./screenshots_navigation/fig_4_1.png)
*Hình 4.1: Global Navigation gồm thanh TopBar và Sidebar cố định*

### 4.2. Clear Entry Points (có)
Mẫu này chỉ đặt một vài chức năng chính thường xuyên sử dụng lên giao diện (giống màn hình chào Welcome trong slide). XimiLib áp dụng ở ba chỗ: màn hình Đăng nhập chỉ mở 2 lối là Đăng nhập và Vào làm Khách; Trang chủ Thủ thư có khung Thao tác nhanh gom 4 nút hay dùng nhất (Hình 3.1); thanh Sidebar áp dụng phân quyền RBAC để ẩn bớt menu theo vai trò (Khách 1 mục, Độc giả 4 mục, Thủ thư 6 mục, Admin 7 mục).

![Hình 4.2: Giao diện Khách chỉ có Kho sách và nút Đăng ký, Đăng nhập](./screenshots_navigation/fig_4_2.png)
*Hình 4.2: Giao diện Khách chỉ có Kho sách và nút Đăng ký, Đăng nhập*

![Hình 4.3: Sidebar của Độc giả (4 mục)](./screenshots_navigation/fig_4_3.png)
*Hình 4.3: Sidebar của Độc giả (4 mục)*

![Hình 4.4: Sidebar của Thủ thư (6 mục)](./screenshots_navigation/fig_4_4.png)
*Hình 4.4: Sidebar của Thủ thư (6 mục)*

![Hình 4.5: Sidebar của Admin (7 mục)](./screenshots_navigation/fig_4_5.png)
*Hình 4.5: Sidebar của Admin (7 mục)*

### 4.3. Menu Page (không dùng thuần túy)
Menu Page dùng một page hoặc window riêng chỉ để hiển thị liên kết tới các page khác như trang mục lục, khi giao diện không đủ chỗ cho nội dung khác (như Craigslist, Chợ Tốt, Raovat.vn, MIT, MoMA). XimiLib đã có đủ chỗ đặt thanh Global Navigation (Sidebar và TopBar) nên không cần tạo một trang mục lục riêng. Màn hình gần nhất với ý tưởng này là Trang chủ (chứa các nút dẫn sang từng phân hệ), còn Quản lý Thể loại và Hồ sơ Độc giả là trang bảng dữ liệu CRUD.

![Hình 4.6: Quản lý Thể loại sách (bảng danh mục CRUD)](./screenshots_navigation/fig_4_6.png)
*Hình 4.6: Quản lý Thể loại sách (bảng danh mục CRUD)*

![Hình 4.7: Hồ sơ Độc giả & Quản lý thẻ](./screenshots_navigation/fig_4_7.png)
*Hình 4.7: Hồ sơ Độc giả & Quản lý thẻ*

### 4.4. Fat Menus (không dùng)
Fat Menus hiển thị danh sách liên kết lớn theo nhiều cột khi menu có quá nhiều phân cấp và nội dung (như trang Microsoft.com). Giao diện XimiLib chỉ có tối đa 7 mục ở Sidebar và 2 tầng phân cấp qua TabbedViewPanel nên không cần menu xổ xuống nhiều cột.

### 4.5. Modal Panel (có)
Modal Panel chỉ hiển thị một cửa sổ duy nhất và khóa các tùy chọn định hướng khác khi ứng dụng cần người dùng can thiệp để tiếp tục (ví dụ hộp thoại Add Bookmark). XimiLib dùng Modal Panel cho 5 hộp thoại: Thêm sách mới, Chi tiết sách, Thanh toán VietQR, Cẩm nang bạn đọc và Thông tin tài khoản. Khi mở, nền phía sau bị làm tối và chặn click (BackgroundClickType.BLOCK).

![Hình 4.8: Modal Thêm sách mới](./screenshots_navigation/fig_4_8.png)
*Hình 4.8: Modal Thêm sách mới*

![Hình 4.9: Modal Chi tiết sách](./screenshots_navigation/fig_4_9.png)
*Hình 4.9: Modal Chi tiết sách*

![Hình 4.10: Modal Thanh toán VietQR](./screenshots_navigation/fig_4_10.png)
*Hình 4.10: Modal Thanh toán VietQR*

![Hình 4.11: Modal Cẩm nang bạn đọc](./screenshots_navigation/fig_4_11.png)
*Hình 4.11: Modal Cẩm nang bạn đọc*

![Hình 4.12: Modal Thông tin tài khoản và đổi mật khẩu](./screenshots_navigation/fig_4_12.png)
*Hình 4.12: Modal Thông tin tài khoản và đổi mật khẩu*


## 5. Các biển chỉ đường (Slide 2 và Slide 21 đến 26)

### 5.0. Các biển chỉ đường cơ bản theo Slide 2 (có)
Slide 2 nêu rõ các dấu hiệu nhận biết vị trí gồm page and window titles, breadcrumbs và tabs. Trên XimiLib, thanh tiêu đề cửa sổ luôn ghi "XimiLib – Quản lý Thư viện", đầu mỗi trang có tiêu đề lớn, mục đang chọn trên Sidebar tô nền hồng đậm, tab đang mở có gạch chân hồng, và TopBar ghi rõ vai trò người đang đăng nhập.

![Hình 5.1: Window Title, Sidebar tô hồng và vai trò trên TopBar](./screenshots_navigation/fig_5_1.png)
*Hình 5.1: Window Title, Sidebar tô hồng và vai trò trên TopBar*

### 5.1. Sequence Map (có)
Mỗi page hiển thị trình tự của các page trong chuỗi tiến trình và đánh dấu page hiện tại (dùng cho slideshow, ebook, wizard hoặc thanh số trang Prev | 7 of 15 | Next ở Slide 22). Trong XimiLib, minh chứng sát với ví dụ slide nhất là thanh phân trang PaginationBar (< 1 2 3 4 5 >) tô hồng trang đang xem; ngoài ra ở Bàn lưu hành còn có 3 huy hiệu bước [1], [2], [3].

![Hình 5.2: Huy hiệu bước [1], [2], [3] ở Bàn lưu hành](./screenshots_navigation/fig_5_2.png)
*Hình 5.2: Huy hiệu bước [1], [2], [3] ở Bàn lưu hành*

![Hình 5.3: Thanh phân trang PaginationBar dưới đáy bảng Kho sách](./screenshots_navigation/fig_5_3.png)
*Hình 5.3: Thanh phân trang PaginationBar dưới đáy bảng Kho sách*

### 5.2. Breadcrumbs (có)
Hiển thị bản đồ đường dẫn của tất cả các page/window cha dẫn đến page/window hiện tại, dùng cho ứng dụng phân cấp kiểu cây (như Windows Explorer). XimiLib đặt dòng chữ này ngay phía trên tiêu đề ở 4 màn hình quản trị và thống kê: Cài đặt quy định, Thống kê thư viện, Góp ý & Phản hồi, Quản lý tài khoản & Phân quyền.

![Hình 5.4: Breadcrumb "Trang chủ / Cài đặt quy định"](./screenshots_navigation/fig_5_4.png)
*Hình 5.4: Breadcrumb "Trang chủ / Cài đặt quy định"*

![Hình 5.5: Breadcrumb "Trang chủ / Thống kê thư viện"](./screenshots_navigation/fig_5_5.png)
*Hình 5.5: Breadcrumb "Trang chủ / Thống kê thư viện"*

![Hình 5.6: Breadcrumb "Trang chủ / Góp ý & Phản hồi (F-10)"](./screenshots_navigation/fig_5_6.png)
*Hình 5.6: Breadcrumb "Trang chủ / Góp ý & Phản hồi (F-10)"*

![Hình 5.7: Breadcrumb "Trang chủ / Quản lý tài khoản & Phân quyền"](./screenshots_navigation/fig_5_7.png)
*Hình 5.7: Breadcrumb "Trang chủ / Quản lý tài khoản & Phân quyền"*

### 5.3. Annotated Scrollbar (không dùng)
Mẫu này đặt ghi chú hoặc vạch đánh dấu ngay trên thanh cuộn để chỉ vị trí hiện tại khi không gian cuộn lớn (như tooltip số trang trong MS Word hay vạch vàng khi bấm Ctrl + F trên Chrome). XimiLib chia danh sách sách theo từng trang qua PaginationBar và bộ lọc bảng nên không cần vẽ chú giải trên thanh cuộn.

### 5.4. Escape Hatch (có)
Trên các page hoặc window bị giới hạn tùy chọn định hướng, mẫu này đặt một nút để người dùng thoát ra ngoài (như nút Cancel trên hộp thoại AutoFormat). Trong XimiLib, mọi Modal Panel đều có nút Cancel hoặc Đóng, dấu X ở góc trên phải và phím ESC; màn hình Đăng nhập cũng có nút "Đăng nhập với tư cách Khách" để thoát vào xem kho sách mà không cần tài khoản.

![Hình 5.8: Nút Cancel và dấu X trên hộp thoại Modal](./screenshots_navigation/fig_5_8.png)
*Hình 5.8: Nút Cancel và dấu X trên hộp thoại Modal*

![Hình 5.9: Nút "Đăng nhập với tư cách Khách" ở màn hình Đăng nhập](./screenshots_navigation/fig_5_9.png)
*Hình 5.9: Nút "Đăng nhập với tư cách Khách" ở màn hình Đăng nhập*


## 6. Bảng tra nhanh khi vấn đáp

| Nhóm | Tên mẫu / mô hình | Có hay không | Chỗ chỉ tay trên XimiLib |
|---|---|---|---|
| Model | Hub and Spoke | Có (biến thể) | Trang chủ (KPI, Thao tác nhanh) tỏa ra các phân hệ; có Sidebar bổ trợ. |
| Model | Fully Connected | Có | Sidebar cố định (1 click chuyển trang) và link Tác giả/Thể loại ↗. |
| Model | Multi-Level | Có | Sidebar (tầng 1) nối với tab ngang TabbedViewPanel (tầng 2). |
| Model | Stepwise | Có (trên 1 view) | Bàn lưu hành và Trả sách theo 3 bước [1], [2], [3] trên Split-View. |
| Model | Pyramid, Pan-and-Zoom, Flat | Không | App quản trị CSDL theo bảng phân trang, không phải Ebook/Map/Photoshop. |
| Pattern | Global Navigation | Có | Thanh TopBar (Ctrl + F, + Lập phiếu) và thanh Sidebar cố định. |
| Pattern | Clear Entry Points | Có | Login (2 nút), Thao tác nhanh (4 nút), RBAC ẩn menu theo vai trò. |
| Pattern | Menu Page | Không thuần túy | Đã đủ chỗ cho Global Navigation; gần nhất là Dashboard. |
| Pattern | Fat Menus | Không | Chỉ có 2 tầng gọn nhẹ nên không cần menu xổ nhiều cột. |
| Pattern | Modal Panel | Có | Thêm sách, Chi tiết sách, VietQR, Cẩm nang, Hồ sơ cá nhân. |
| Signpost | Titles và Active Tabs | Có | Window Title, tiêu đề trang, Sidebar tô hồng, Tab gạch chân hồng. |
| Signpost | Sequence Map | Có | Thanh phân trang PaginationBar (< 1 2 3 4 5 >) và Step Badge [1][2][3]. |
| Signpost | Breadcrumbs | Có | Dòng "Trang chủ / ..." ở 4 màn hình thống kê và quản trị. |
| Signpost | Annotated Scrollbar | Không | Dữ liệu chia bảng phân trang và lọc thay cho cuộn dài. |
| Signpost | Escape Hatch | Có | Nút Cancel/Đóng, dấu X, phím ESC trên Modal; nút Khách ở Login. |
