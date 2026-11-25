# Thiết kế cơ sở dữ liệu - Coffee House Management

Hệ quản trị: Microsoft SQL Server. Database: `CoffeeHouseDB`. Script tạo: [`database/database.sql`](../database/database.sql).

## 1. Sơ đồ ERD

```mermaid
erDiagram
    NhanVien ||--o| TaiKhoan : "co"
    NhanVien ||--o{ HoaDon : "lap"
    KhachHang |o--o{ HoaDon : "mua"
    Ban |o--o{ HoaDon : "phuc_vu"
    DanhMuc ||--o{ SanPham : "chua"
    HoaDon ||--|{ ChiTietHoaDon : "gom"
    SanPham ||--o{ ChiTietHoaDon : "duoc_ban"

    NhanVien {
        int MaNV PK
        nvarchar HoTen
        varchar SoDienThoai UK
        nvarchar DiaChi
        nvarchar ChucVu
        date NgayVaoLam
        bit TrangThai
    }
    TaiKhoan {
        int MaTK PK
        varchar TenDangNhap UK
        varchar MatKhau
        nvarchar VaiTro
        bit TrangThai
        int MaNV FK
    }
    KhachHang {
        int MaKH PK
        nvarchar HoTen
        varchar SoDienThoai UK
        nvarchar DiaChi
    }
    DanhMuc {
        int MaDM PK
        nvarchar TenDM UK
        nvarchar MoTa
    }
    SanPham {
        int MaSP PK
        nvarchar TenSP UK
        decimal GiaBan
        int MaDM FK
        bit TrangThai
    }
    Ban {
        int MaBan PK
        nvarchar TenBan UK
        nvarchar TrangThai
    }
    HoaDon {
        int MaHD PK
        datetime NgayLap
        int MaNV FK
        int MaKH FK
        int MaBan FK
        decimal GiamGia
        decimal TongTien
        nvarchar PhuongThucTT
        nvarchar TrangThai
    }
    ChiTietHoaDon {
        int MaHD PK
        int MaSP PK
        int SoLuong
        decimal DonGia
        decimal ThanhTien
    }
```

Ảnh PNG của sơ đồ: [`docs/diagrams/erd.png`](diagrams/erd.png).

## 2. Quan hệ giữa các bảng

| Quan hệ | Loại | Ý nghĩa |
|---|---|---|
| NhanVien – TaiKhoan | 1 – 0..1 | Mỗi nhân viên có tối đa một tài khoản đăng nhập. |
| NhanVien – HoaDon | 1 – N | Một nhân viên lập nhiều hóa đơn. |
| KhachHang – HoaDon | 0..1 – N | Một khách có nhiều hóa đơn; hóa đơn có thể không có khách (vãng lai). |
| Ban – HoaDon | 0..1 – N | Một bàn phục vụ nhiều hóa đơn theo thời gian; hóa đơn mang đi không có bàn. |
| DanhMuc – SanPham | 1 – N | Một danh mục chứa nhiều sản phẩm. |
| HoaDon – ChiTietHoaDon | 1 – N | Một hóa đơn gồm nhiều dòng món. |
| SanPham – ChiTietHoaDon | 1 – N | Một sản phẩm xuất hiện trong nhiều hóa đơn (quan hệ N–N giữa HoaDon và SanPham được tách bằng bảng trung gian). |

## 3. Mô tả chi tiết từng bảng

### NhanVien

Lưu thông tin nhân sự. Không xóa cứng; nhân viên nghỉ việc được đặt TrangThai = 0 để giữ lịch sử hóa đơn.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaNV | INT IDENTITY(1,1) | PK | Mã nhân viên, tự tăng |
| HoTen | NVARCHAR(100) | NOT NULL | Họ và tên |
| SoDienThoai | VARCHAR(15) | NOT NULL, UNIQUE, CHECK 9-11 chữ số | Số điện thoại |
| DiaChi | NVARCHAR(200) | NULL | Địa chỉ |
| ChucVu | NVARCHAR(50) | NOT NULL, DEFAULT N'Nhân viên' | Chức vụ |
| NgayVaoLam | DATE | NOT NULL, DEFAULT ngày hiện tại | Ngày vào làm |
| TrangThai | BIT | NOT NULL, DEFAULT 1 | 1: đang làm, 0: đã nghỉ |

### TaiKhoan

Tài khoản đăng nhập và phân quyền. Mỗi nhân viên có tối đa một tài khoản.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaTK | INT IDENTITY(1,1) | PK | Mã tài khoản |
| TenDangNhap | VARCHAR(50) | NOT NULL, UNIQUE | Tên đăng nhập |
| MatKhau | VARCHAR(64) | NOT NULL | Mã băm SHA-256 (hex), không lưu mật khẩu thô |
| VaiTro | NVARCHAR(20) | NOT NULL, CHECK IN (N'Admin', N'Nhân viên') | Vai trò |
| TrangThai | BIT | NOT NULL, DEFAULT 1 | 1: hoạt động, 0: bị khóa |
| MaNV | INT | FK → NhanVien(MaNV), NOT NULL, UNIQUE | Nhân viên sở hữu tài khoản |

### KhachHang

Thông tin khách hàng thân thiết, dùng để tra cứu lịch sử mua hàng.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaKH | INT IDENTITY(1,1) | PK | Mã khách hàng |
| HoTen | NVARCHAR(100) | NOT NULL | Họ và tên |
| SoDienThoai | VARCHAR(15) | NOT NULL, UNIQUE, CHECK 9-11 chữ số | Số điện thoại |
| DiaChi | NVARCHAR(200) | NULL | Địa chỉ |

### DanhMuc

Nhóm đồ uống (Cà phê, Trà sữa, Sinh tố...).

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaDM | INT IDENTITY(1,1) | PK | Mã danh mục |
| TenDM | NVARCHAR(100) | NOT NULL, UNIQUE | Tên danh mục |
| MoTa | NVARCHAR(200) | NULL | Mô tả |

### SanPham

Thực đơn đồ uống. Ngừng kinh doanh bằng TrangThai = 0 để không mất lịch sử hóa đơn.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaSP | INT IDENTITY(1,1) | PK | Mã sản phẩm |
| TenSP | NVARCHAR(100) | NOT NULL, UNIQUE | Tên sản phẩm |
| GiaBan | DECIMAL(18,0) | NOT NULL, CHECK >= 0 | Giá bán hiện tại (đồng) |
| MaDM | INT | FK → DanhMuc(MaDM), NOT NULL | Danh mục |
| TrangThai | BIT | NOT NULL, DEFAULT 1 | 1: đang bán, 0: ngừng kinh doanh |

### Ban

Danh sách bàn trong quán và trạng thái sử dụng.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaBan | INT IDENTITY(1,1) | PK | Mã bàn |
| TenBan | NVARCHAR(50) | NOT NULL, UNIQUE | Tên bàn |
| TrangThai | NVARCHAR(20) | NOT NULL, DEFAULT N'Trống', CHECK IN (Trống, Đang sử dụng, Đã đặt) | Trạng thái bàn |

### HoaDon

Thông tin chung của một lần bán. MaKH NULL là khách vãng lai, MaBan NULL là mua mang đi.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaHD | INT IDENTITY(1,1) | PK | Mã hóa đơn |
| NgayLap | DATETIME | NOT NULL, DEFAULT GETDATE() | Thời điểm lập (cập nhật khi thanh toán) |
| MaNV | INT | FK → NhanVien(MaNV), NOT NULL | Nhân viên lập hóa đơn |
| MaKH | INT | FK → KhachHang(MaKH), NULL | Khách hàng (nếu có) |
| MaBan | INT | FK → Ban(MaBan), NULL | Bàn phục vụ (NULL nếu mang đi) |
| GiamGia | DECIMAL(5,2) | NOT NULL, DEFAULT 0, CHECK 0-100 | Phần trăm giảm giá |
| TongTien | DECIMAL(18,0) | NOT NULL, DEFAULT 0, CHECK >= 0 | Tổng tiền sau giảm giá |
| PhuongThucTT | NVARCHAR(30) | NULL, CHECK IN (Tiền mặt, Chuyển khoản, Ví điện tử) | Phương thức thanh toán |
| TrangThai | NVARCHAR(20) | NOT NULL, DEFAULT N'Chưa thanh toán', CHECK IN (Chưa thanh toán, Đã thanh toán) | Trạng thái hóa đơn |

### ChiTietHoaDon

Từng món trong hóa đơn; DonGia là giá tại thời điểm bán để bảo toàn lịch sử khi đổi giá.

| Cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| MaHD | INT | PK (1/2), FK → HoaDon(MaHD), ON DELETE CASCADE | Mã hóa đơn |
| MaSP | INT | PK (2/2), FK → SanPham(MaSP) | Mã sản phẩm |
| SoLuong | INT | NOT NULL, CHECK > 0 | Số lượng |
| DonGia | DECIMAL(18,0) | NOT NULL, CHECK >= 0 | Đơn giá lúc bán |
| ThanhTien | Cột tính toán PERSISTED | = SoLuong * DonGia | Thành tiền |

## 4. Quyết định thiết kế

1. **Ngừng kinh doanh thay vì xóa** (`SanPham`, `NhanVien`, `TaiKhoan`): khóa ngoại từ hóa đơn cũ ngăn xóa cứng nên lịch sử bán hàng luôn nguyên vẹn.
2. **`DonGia` lưu trong `ChiTietHoaDon`**: khi quán đổi giá, hóa đơn cũ vẫn đúng giá lúc bán (phương án bảo toàn lịch sử hóa đơn).
3. **`MaKH` và `MaBan` cho phép NULL**: xử lý khách vãng lai và mua mang đi mà không cần dữ liệu giả.
4. **Không tạo bảng `ThanhToan`**: mỗi hóa đơn chỉ có một phương thức thanh toán nên đặt trong `HoaDon.PhuongThucTT`.
5. **`HoaDon.TrangThai`**: đơn chưa thanh toán giữ bàn ở trạng thái Đang sử dụng; thanh toán xong bàn về Trống.
6. **`TongTien` lưu sẵn** (phi chuẩn hóa có chủ ý): giữ đúng số tiền đã thu và thống kê nhanh. Giá trị được tính trong một transaction cùng chi tiết hóa đơn.
7. **`ThanhTien` là cột tính toán PERSISTED**: SQL Server tự tính, không thể nhập sai.
8. **Mật khẩu băm SHA-256**: Java (`PasswordUtil`) và SQL (`HASHBYTES('SHA2_256')`) cho cùng kết quả hex in hoa.
9. **`DECIMAL(18,0)` cho tiền**: tiền Việt Nam không có phần lẻ và tránh sai số của kiểu FLOAT.
10. **Chuẩn hóa**: các bảng đạt 3NF. Ngoại lệ có chủ ý là `TongTien` và `DonGia` (xem mục 2 và 6).
