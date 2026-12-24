-- Seed dữ liệu mẫu phong phú cho Dashboard, Thống kê 7 ngày, Bàn lưu hành, Hộp thư góp ý và Bình luận
-- An toàn idempotent theo mã demo, phù hợp ngày hiện tại (CURDATE() và NOW())

DELETE FROM thanhtoan WHERE Mathanhtoan LIKE 'TT-DEMO-%';
DELETE FROM phieuphat WHERE Maphieuphat LIKE 'PP-DEMO-%';
DELETE FROM chitietphieumuon WHERE Maphieumuon LIKE 'PM-DEMO-%' OR Maphieumuon LIKE 'PM-ONLINE-%';
DELETE FROM phieumuon WHERE Maphieumuon LIKE 'PM-DEMO-%' OR Maphieumuon LIKE 'PM-ONLINE-%';
DELETE FROM gopy WHERE tieude LIKE '[Demo]%';
DELETE FROM binhluan WHERE noidung LIKE '%[Demo]%';

-- 1. Phiếu quá hạn (Trạng thái 3)
INSERT INTO phieumuon (Maphieumuon, ID, Mathe, Hinhthuc, Ngaymuon, Ngaytra, Trangthai, Ghichuphieu)
VALUES
('PM-DEMO-01', 'ND004', 'LIB-2026-00001', 'VE_NHA', CURDATE() - INTERVAL 16 DAY, CURDATE() - INTERVAL 2 DAY, 3, 'Mượn về nhà - Quá hạn 2 ngày'),
('PM-DEMO-11', 'ND009', 'LIB-2026-00009', 'VE_NHA', CURDATE() - INTERVAL 18 DAY, CURDATE() - INTERVAL 4 DAY, 3, 'Mượn về nhà - Quá hạn 4 ngày');

INSERT INTO chitietphieumuon (Machitiet, Maphieumuon, Macuonsach, Tinhtrangkhimuon, Tienphat)
VALUES
('CT-DEMO-01', 'PM-DEMO-01', 'MS0001-C01', 'Mới 100%', 4000.00),
('CT-DEMO-11', 'PM-DEMO-11', 'MS0006-C01', 'Tốt', 8000.00);

UPDATE cuonsach SET Trangthaisach = 'DANG_MUON' WHERE Macuonsach IN ('MS0001-C01', 'MS0006-C01');

-- 2. Phiếu đang mượn (Trạng thái 1) trong 6 ngày gần nhất
INSERT INTO phieumuon (Maphieumuon, ID, Mathe, Hinhthuc, Ngaymuon, Ngaytra, Trangthai, Ghichuphieu)
VALUES
('PM-DEMO-02', 'ND005', 'LIB-2026-00005', 'VE_NHA', CURDATE() - INTERVAL 5 DAY, CURDATE(), 1, 'Mượn về nhà - Hạn hôm nay'),
('PM-DEMO-03', 'ND006', 'LIB-2026-00006', 'VE_NHA', CURDATE() - INTERVAL 3 DAY, CURDATE() + INTERVAL 1 DAY, 1, 'Mượn về nhà - Hạn ngày mai'),
('PM-DEMO-08', 'ND010', 'LIB-2026-00010', 'VE_NHA', CURDATE() - INTERVAL 1 DAY, CURDATE() + INTERVAL 13 DAY, 1, 'Mượn nghiên cứu môn học'),
('PM-DEMO-12', 'ND004', 'LIB-2026-00001', 'TAI_CHO', CURDATE(), CURDATE(), 1, 'Đọc tại chỗ buổi chiều');

INSERT INTO chitietphieumuon (Machitiet, Maphieumuon, Macuonsach, Tinhtrangkhimuon, Tienphat)
VALUES
('CT-DEMO-02', 'PM-DEMO-02', 'MS0003-C01', 'Mới 98%', 0.00),
('CT-DEMO-03', 'PM-DEMO-02', 'MS0003-C02', 'Tốt', 0.00),
('CT-DEMO-04', 'PM-DEMO-03', 'MS0004-C01', 'Tốt', 0.00),
('CT-DEMO-08', 'PM-DEMO-08', 'MS0007-C01', 'Mới 100%', 0.00),
('CT-DEMO-12', 'PM-DEMO-12', 'MS0008-C01', 'Mới 100%', 0.00);

UPDATE cuonsach SET Trangthaisach = 'DANG_MUON' WHERE Macuonsach IN ('MS0003-C01', 'MS0003-C02', 'MS0004-C01', 'MS0007-C01', 'MS0008-C01');

-- 3. Phiếu đã trả (Trạng thái 2) rải đều trong 7 ngày gần nhất để lên biểu đồ & Top 10 sách
INSERT INTO phieumuon (Maphieumuon, ID, Mathe, Hinhthuc, Ngaymuon, Ngaytra, Trangthai, Ghichuphieu)
VALUES
('PM-DEMO-04', 'ND005', 'LIB-2026-00005', 'VE_NHA', CURDATE() - INTERVAL 6 DAY, CURDATE() + INTERVAL 8 DAY, 2, 'Đã hoàn trả đúng hạn'),
('PM-DEMO-05', 'ND006', 'LIB-2026-00006', 'VE_NHA', CURDATE() - INTERVAL 6 DAY, CURDATE() + INTERVAL 8 DAY, 2, 'Đã hoàn trả đúng hạn'),
('PM-DEMO-06', 'ND007', 'LIB-2026-00007', 'VE_NHA', CURDATE() - INTERVAL 4 DAY, CURDATE() + INTERVAL 10 DAY, 2, 'Đã hoàn trả sớm'),
('PM-DEMO-07', 'ND008', 'LIB-2026-00008', 'TAI_CHO', CURDATE() - INTERVAL 4 DAY, CURDATE() - INTERVAL 4 DAY, 2, 'Đọc tại chỗ đã trả'),
('PM-DEMO-09', 'ND009', 'LIB-2026-00009', 'VE_NHA', CURDATE() - INTERVAL 2 DAY, CURDATE() + INTERVAL 12 DAY, 2, 'Đã hoàn trả đầy đủ'),
('PM-DEMO-10', 'ND010', 'LIB-2026-00010', 'VE_NHA', CURDATE() - INTERVAL 2 DAY, CURDATE() + INTERVAL 12 DAY, 2, 'Đã hoàn trả hôm nay'),
('PM-DEMO-13', 'ND007', 'LIB-2026-00007', 'VE_NHA', CURDATE() - INTERVAL 1 DAY, CURDATE() + INTERVAL 13 DAY, 2, 'Đã trả tại quầy'),
('PM-DEMO-14', 'ND008', 'LIB-2026-00008', 'TAI_CHO', CURDATE(), CURDATE(), 2, 'Đọc tại chỗ hoàn tất');

INSERT INTO chitietphieumuon (Machitiet, Maphieumuon, Macuonsach, Ngaytra, Tinhtrangkhimuon, Tinhtrangkhitra, Tienphat)
VALUES
('CT-DEMO-05', 'PM-DEMO-04', 'MS0001-C02', NOW() - INTERVAL 4 DAY, 'Tốt', 'Tốt', 0.00),
('CT-DEMO-06', 'PM-DEMO-05', 'MS0002-C01', NOW() - INTERVAL 2 DAY, 'Mới', 'Mới', 0.00),
('CT-DEMO-07', 'PM-DEMO-06', 'MS0002-C02', NOW() - INTERVAL 1 DAY, 'Tốt', 'Tốt', 0.00),
('CT-DEMO-09', 'PM-DEMO-07', 'MS0005-C02', NOW() - INTERVAL 4 DAY, 'Mới', 'Mới', 0.00),
('CT-DEMO-10', 'PM-DEMO-09', 'MS0009-C01', NOW() - INTERVAL 1 DAY, 'Tốt', 'Tốt', 0.00),
('CT-DEMO-13', 'PM-DEMO-10', 'MS0003-C01', NOW(), 'Tốt', 'Tốt', 0.00),
('CT-DEMO-14', 'PM-DEMO-13', 'MS0004-C02', NOW(), 'Tốt', 'Tốt', 0.00),
('CT-DEMO-15', 'PM-DEMO-14', 'MS0002-C01', NOW(), 'Tốt', 'Tốt', 0.00);

-- 4. Phiếu chờ nhận sách online (Trạng thái 0)
INSERT INTO phieumuon (Maphieumuon, ID, Mathe, Hinhthuc, Ngaymuon, Hantranhan, Trangthai, Ghichuphieu)
VALUES
('PM-ONLINE-01', 'ND007', 'LIB-2026-00007', 'VE_NHA', CURDATE(), NOW() + INTERVAL 18 HOUR, 0, 'Đăng ký giữ sách trực tuyến'),
('PM-ONLINE-02', 'ND008', 'LIB-2026-00008', 'VE_NHA', CURDATE(), NOW() + INTERVAL 26 HOUR, 0, 'Đăng ký nhận tại quầy');

INSERT INTO chitietphieumuon (Machitiet, Maphieumuon, Macuonsach, Tinhtrangkhimuon, Tienphat)
VALUES
('CT-ONLINE-01', 'PM-ONLINE-01', 'MS0012-C01', 'Mới', 0.00),
('CT-ONLINE-02', 'PM-ONLINE-02', 'MS0005-C01', 'Tốt', 0.00);

UPDATE cuonsach SET Trangthaisach = 'DANG_MUON' WHERE Macuonsach IN ('MS0012-C01', 'MS0005-C01');

-- 5. Phiếu chờ bồi thường (Trạng thái 4) & Sách hỏng/mất cho báo cáo thanh lý
INSERT INTO phieumuon (Maphieumuon, ID, Mathe, Hinhthuc, Ngaymuon, Ngaytra, Trangthai, Ghichuphieu)
VALUES
('PM-DEMO-15', 'ND006', 'LIB-2026-00006', 'VE_NHA', CURDATE() - INTERVAL 10 DAY, CURDATE() + INTERVAL 4 DAY, 4, 'Báo mất sách chờ thanh toán');

INSERT INTO chitietphieumuon (Machitiet, Maphieumuon, Macuonsach, Tinhtrangkhimuon, Tinhtrangkhitra, Tienphat)
VALUES
('CT-DEMO-16', 'PM-DEMO-15', 'MS0011-C02', 'Tốt', 'Mất sách', 120000.00);

UPDATE cuonsach SET Trangthaisach = 'HONG', Tinhtrangsach = 'Rách bìa, long gáy' WHERE Macuonsach = 'MS0010-C02';
UPDATE cuonsach SET Trangthaisach = 'DA_MAT', Tinhtrangsach = 'Độc giả báo mất' WHERE Macuonsach = 'MS0011-C02';

-- 6. Phiếu phạt & Thanh toán trong 7 ngày gần nhất (hiển thị đường tiền phạt trên biểu đồ)
INSERT INTO phieuphat (Maphieuphat, ID, Machitiet, Lydophat, Sotienphat, Ngayphat, Trangthai, Ghichuphat)
VALUES
('PP-DEMO-01', 'ND005', 'CT-DEMO-05', 'Trả sách trễ hạn 3 ngày', 6000.00, NOW() - INTERVAL 5 DAY, 1, 'Đã thu qua VietQR'),
('PP-DEMO-02', 'ND007', 'CT-DEMO-07', 'Làm quăn góc trang sách', 20000.00, NOW() - INTERVAL 3 DAY, 1, 'Phí xử lý kỹ thuật'),
('PP-DEMO-03', 'ND009', 'CT-DEMO-10', 'Trả sách trễ hạn 5 ngày', 10000.00, NOW() - INTERVAL 1 DAY, 1, 'Đã thu tiền mặt tại quầy'),
('PP-DEMO-04', 'ND010', 'CT-DEMO-13', 'Hư hại bìa nhẹ + trễ 2 ngày', 24000.00, NOW(), 1, 'Đã thanh toán VietQR'),
('PP-DEMO-05', 'ND004', 'CT-DEMO-01', 'Phạt quá hạn 2 ngày (chưa nộp)', 4000.00, NOW(), 0, 'Chờ bạn đọc thanh toán');

INSERT INTO thanhtoan (Mathanhtoan, Maphieuphat, Ngaythanhtoan, Sotien, Phuongthuc, Trangthai)
VALUES
('TT-DEMO-01', 'PP-DEMO-01', NOW() - INTERVAL 5 DAY, 6000.00, 'VIETQR', 1),
('TT-DEMO-02', 'PP-DEMO-02', NOW() - INTERVAL 3 DAY, 20000.00, 'Tiền mặt', 1),
('TT-DEMO-03', 'PP-DEMO-03', NOW() - INTERVAL 1 DAY, 10000.00, 'Tiền mặt', 1),
('TT-DEMO-04', 'PP-DEMO-04', NOW(), 24000.00, 'VIETQR', 1);

-- 7. Hộp thư góp ý mẫu (Chưa xử lý & Đã xử lý)
INSERT INTO gopy (id_nguoidung, tieude, noidung, ngaytao, trangthai)
VALUES
('ND004', '[Demo] Đề xuất bổ sung thêm sách Clean Architecture', 'Hiện số lượng bản sao của đầu sách Clean Architecture thường xuyên hết trên kệ. Kính mong thư viện nhập thêm 3-5 bản để sinh viên mượn ôn thi đồ án.', NOW() - INTERVAL 3 DAY, 'CHO_TIEP_NHAN'),
('ND005', '[Demo] Kéo dài giờ mở cửa phòng đọc mùa thi', 'Gần tới kỳ thi cuối kỳ, mong thư viện cân nhắc mở cửa phòng đọc khu C đến 19:00 vào các ngày trong tuần để sinh viên có thêm không gian tự học.', NOW() - INTERVAL 2 DAY, 'CHO_TIEP_NHAN'),
('ND006', '[Demo] Góp ý đèn chiếu sáng khu B2 hơi tối', 'Một số bóng đèn ở dãy kệ B2 (Kỹ năng sống & Tâm lý) bị nhấp nháy vào buổi chiều, nhờ bộ phận kỹ thuật kiểm tra và thay thế giúp bạn đọc.', NOW() - INTERVAL 1 DAY, 'CHO_TIEP_NHAN'),
('ND007', '[Demo] Cảm ơn tính năng thanh toán VietQR rất tiện lợi', 'Mình vừa thanh toán khoản phạt trễ hạn bằng mã QR ngay trên ứng dụng chỉ mất 5 giây, không cần chờ xếp hàng ở quầy.', NOW() - INTERVAL 5 DAY, 'DA_XU_LY'),
('ND008', '[Demo] Đề nghị cập nhật nhãn vị trí trên Kệ C1', 'Nhãn phân khu ở kệ C1 bị mờ do sử dụng lâu ngày, mong thủ thư in lại nhãn mới cho dễ tìm sách.', NOW() - INTERVAL 4 DAY, 'DA_XU_LY');

-- 8. Đánh giá & Bình luận sách nổi bật
INSERT INTO binhluan (Masach, id_nguoidung, noidung, diemsao, ngaytao)
VALUES
('MS0001', 'ND004', '[Demo] Sách trình bày mạch lạc, ví dụ thực tế dễ áp dụng vào đồ án PBL3.', 5, NOW() - INTERVAL 4 DAY),
('MS0001', 'ND005', '[Demo] Rất đáng đọc cho sinh viên năm 2-3 ngành CNTT.', 5, NOW() - INTERVAL 2 DAY),
('MS0002', 'ND006', '[Demo] Nội dung sâu sắc, bản in rõ nét và sách còn rất mới.', 4, NOW() - INTERVAL 3 DAY),
('MS0003', 'ND007', '[Demo] Tài liệu tham khảo chuẩn mực, giúp nắm vững kiến thức nền tảng.', 5, NOW() - INTERVAL 1 DAY);
