# Bảng kiểm thử - Coffee House Management

> **Cách dùng:** chạy phần mềm thật trên máy bạn, thực hiện từng test case rồi điền cột *Kết quả thực tế* và *Đánh giá* (Đạt / Không đạt). Chưa chạy thì để trống, **không ghi Đạt khi chưa kiểm tra**.

| Mã | Chức năng | Dữ liệu đầu vào | Kết quả mong muốn | Kết quả thực tế | Đánh giá |
|---|---|---|---|---|---|
| TC01 | Đăng nhập | admin / admin123 | Vào khung chính, hiển thị đủ 9 mục menu |  |  |
| TC02 | Đăng nhập | nv01 / 123456 | Vào khung chính, chỉ thấy Bán hàng, Hóa đơn, Khách hàng, Bàn |  |  |
| TC03 | Đăng nhập | admin / sai_mat_khau | Báo sai tên đăng nhập hoặc mật khẩu, không vào được |  |  |
| TC04 | Đăng nhập | Để trống tên và mật khẩu | Báo nhập đầy đủ thông tin |  |  |
| TC05 | Đăng nhập | Tài khoản đã bị khóa | Không đăng nhập được |  |  |
| TC06 | Đăng xuất | Bấm Đăng xuất rồi xác nhận | Về màn hình đăng nhập |  |  |
| TC07 | Sản phẩm - thêm | Tên: Trà ô long, giá 38000, danh mục Trà trái cây | Thêm thành công, xuất hiện trong bảng |  |  |
| TC08 | Sản phẩm - thêm lỗi | Giá bán: abc | Báo giá bán phải là số không âm |  |  |
| TC09 | Sản phẩm - thêm trùng | Tên trùng sản phẩm đã có | Báo dữ liệu bị trùng |  |  |
| TC10 | Sản phẩm - sửa | Đổi giá Cà phê đen thành 27000 | Bảng cập nhật giá mới; hóa đơn cũ vẫn giữ giá cũ |  |  |
| TC11 | Sản phẩm - ngừng kinh doanh | Chọn sản phẩm, bấm Ngừng / Bán lại | Trạng thái Ngừng kinh doanh; không còn trong danh sách Bán hàng |  |  |
| TC12 | Sản phẩm - xóa đã bán | Xóa sản phẩm đã có trong hóa đơn | Báo không thể xóa, gợi ý ngừng kinh doanh |  |  |
| TC13 | Sản phẩm - tìm kiếm / lọc | Từ khóa: trà; lọc danh mục Trà sữa | Bảng chỉ hiện sản phẩm phù hợp |  |  |
| TC14 | Danh mục - thêm / sửa | Thêm Bánh ngọt; sửa mô tả | Dữ liệu được lưu và hiển thị |  |  |
| TC15 | Danh mục - xóa còn sản phẩm | Xóa danh mục Cà phê | Báo còn sản phẩm, không xóa |  |  |
| TC16 | Danh mục - xóa rỗng | Xóa danh mục không có sản phẩm | Xóa thành công |  |  |
| TC17 | Nhân viên - thêm | Họ tên, SĐT 0905123456, chức vụ, ngày dd/MM/yyyy | Thêm thành công |  |  |
| TC18 | Nhân viên - SĐT sai | SĐT: 12ab | Báo số điện thoại phải gồm 9-11 chữ số |  |  |
| TC19 | Nhân viên - ngày sai | Ngày vào làm: 31/02/2026 | Báo ngày không hợp lệ |  |  |
| TC20 | Nhân viên - ngừng hoạt động | Chọn nhân viên có tài khoản, bấm Ngừng / Làm lại | Trạng thái Đã nghỉ; tài khoản của nhân viên bị khóa |  |  |
| TC21 | Khách hàng - thêm / sửa / tìm | Thêm khách; sửa địa chỉ; tìm theo SĐT | Kết quả đúng |  |  |
| TC22 | Khách hàng - lịch sử | Chọn khách đã có hóa đơn | Bảng lịch sử hiển thị đúng các hóa đơn của khách |  |  |
| TC23 | Khách hàng - xóa có hóa đơn | Xóa khách đã mua hàng | Báo không thể xóa |  |  |
| TC24 | Bàn - thêm | Tên bàn: Bàn 11 | Thêm thành công, trạng thái Trống |  |  |
| TC25 | Bàn - đổi trạng thái | Bàn Trống đổi sang Đã đặt | Cập nhật thành công |  |  |
| TC26 | Bàn - chuyển bàn | Bàn đang sử dụng chuyển sang bàn Trống | Bàn mới Đang sử dụng, bàn cũ Trống, hóa đơn đổi bàn |  |  |
| TC27 | Bán hàng - giỏ hàng | Thêm 2 Cà phê sữa, thêm tiếp 1 Cà phê sữa | Một dòng số lượng 3, thành tiền đúng |  |  |
| TC28 | Bán hàng - tăng / giảm / xóa | Dùng nút +, −, Xóa món | Số lượng và tổng tiền cập nhật đúng; SL về 0 thì mất dòng |  |  |
| TC29 | Bán hàng - giảm giá | Giảm giá 10% cho tổng hàng 104.000 đ | Thành tiền 93.600 đ |  |  |
| TC30 | Bán hàng - giảm giá sai | Nhập giảm giá 101 | Không chấp nhận, báo khoảng 0-100 |  |  |
| TC31 | Thanh toán tại bàn | Chọn Bàn 01, thêm món, thanh toán Tiền mặt | Hiện hóa đơn; bàn về Trống; hóa đơn có trong mục Hóa đơn |  |  |
| TC32 | Thanh toán mang đi | Không chọn bàn, thêm món, thanh toán Chuyển khoản | Hóa đơn không có bàn, lưu thành công |  |  |
| TC33 | Lưu đơn giữ bàn | Chọn Bàn 02, thêm món, bấm Lưu đơn | Bàn 02 Đang sử dụng; chọn lại bàn thì nạp lại giỏ hàng |  |  |
| TC34 | Hủy đơn đã lưu | Mở lại Bàn 02, bấm Hủy đơn | Hóa đơn bị xóa, bàn về Trống |  |  |
| TC35 | Bàn đang có khách | Chọn bàn Đang sử dụng và thao tác lưu đơn mới | Không tạo hóa đơn trùng bàn |  |  |
| TC36 | Giỏ hàng trống | Bấm Thanh toán khi chưa có món | Báo giỏ hàng trống |  |  |
| TC37 | Hóa đơn - tìm kiếm | Tìm theo mã; theo khoảng ngày | Danh sách đúng điều kiện |  |  |
| TC38 | Hóa đơn - chi tiết và in | Chọn hóa đơn, bấm Xem / In | Hiện đủ nhân viên, khách, bàn, món, tổng tiền, phương thức |  |  |
| TC39 | Thống kê | Chọn khoảng ngày có dữ liệu mẫu | Doanh thu, số hóa đơn, biểu đồ và top bán chạy khớp truy vấn trong database.sql |  |  |
| TC40 | Phân quyền | Đăng nhập nhân viên | Không có các mục Sản phẩm, Danh mục, Nhân viên, Tài khoản, Thống kê |  |  |
| TC41 | Tài khoản - thêm | Tên đăng nhập mới, mật khẩu 6 ký tự, chọn nhân viên | Đăng nhập được bằng tài khoản mới |  |  |
| TC42 | Tài khoản - khóa Admin cuối | Khóa Admin hoạt động duy nhất | Bị chặn |  |  |
