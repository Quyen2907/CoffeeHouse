/* =====================================================================
   ĐỒ ÁN JAVA: PHẦN MỀM QUẢN LÝ QUÁN CÀ PHÊ VÀ TRÀ SỮA
   File: database/database.sql
   Hệ quản trị: Microsoft SQL Server (chạy trực tiếp trên SSMS)
   Cách chạy: mở file này trong SSMS -> bấm Execute (F5) một lần.
   Lưu ý: script sẽ XÓA và TẠO LẠI database CoffeeHouseDB (an toàn khi chạy lại).
   Tài khoản mẫu:  admin / admin123   (Admin)
                   nv01  / 123456     (Nhân viên)
   ===================================================================== */

USE master;
GO

-- 1. TẠO DATABASE ------------------------------------------------------
IF DB_ID(N'CoffeeHouseDB') IS NOT NULL
BEGIN
    ALTER DATABASE CoffeeHouseDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE CoffeeHouseDB;
END
GO

CREATE DATABASE CoffeeHouseDB COLLATE Vietnamese_CI_AS;
GO

USE CoffeeHouseDB;
GO

-- 2. TẠO CÁC BẢNG ------------------------------------------------------

-- 2.1 NhanVien: thông tin nhân sự (không xóa cứng, chỉ đặt TrangThai = 0)
CREATE TABLE NhanVien (
    MaNV         INT IDENTITY(1,1) NOT NULL,
    HoTen        NVARCHAR(100)     NOT NULL,
    SoDienThoai  VARCHAR(15)       NOT NULL,
    DiaChi       NVARCHAR(200)     NULL,
    ChucVu       NVARCHAR(50)      NOT NULL CONSTRAINT DF_NhanVien_ChucVu DEFAULT N'Nhân viên',
    NgayVaoLam   DATE              NOT NULL CONSTRAINT DF_NhanVien_NgayVaoLam DEFAULT CAST(GETDATE() AS DATE),
    TrangThai    BIT               NOT NULL CONSTRAINT DF_NhanVien_TrangThai DEFAULT 1, -- 1: đang làm, 0: nghỉ
    CONSTRAINT PK_NhanVien PRIMARY KEY (MaNV),
    CONSTRAINT UQ_NhanVien_SDT UNIQUE (SoDienThoai),
    CONSTRAINT CK_NhanVien_SDT CHECK (SoDienThoai NOT LIKE '%[^0-9]%' AND LEN(SoDienThoai) BETWEEN 9 AND 11)
);
GO

-- 2.2 TaiKhoan: đăng nhập + phân quyền (mỗi nhân viên tối đa 1 tài khoản)
CREATE TABLE TaiKhoan (
    MaTK         INT IDENTITY(1,1) NOT NULL,
    TenDangNhap  VARCHAR(50)       NOT NULL,
    MatKhau      VARCHAR(64)       NOT NULL,  -- mã băm SHA-256 (hex 64 ký tự), KHÔNG lưu mật khẩu thô
    VaiTro       NVARCHAR(20)      NOT NULL,
    TrangThai    BIT               NOT NULL CONSTRAINT DF_TaiKhoan_TrangThai DEFAULT 1, -- 1: hoạt động, 0: khóa
    MaNV         INT               NOT NULL,
    CONSTRAINT PK_TaiKhoan PRIMARY KEY (MaTK),
    CONSTRAINT UQ_TaiKhoan_TenDN UNIQUE (TenDangNhap),
    CONSTRAINT UQ_TaiKhoan_MaNV UNIQUE (MaNV),
    CONSTRAINT CK_TaiKhoan_VaiTro CHECK (VaiTro IN (N'Admin', N'Nhân viên')),
    CONSTRAINT FK_TaiKhoan_NhanVien FOREIGN KEY (MaNV) REFERENCES NhanVien(MaNV)
);
GO

-- 2.3 KhachHang
CREATE TABLE KhachHang (
    MaKH         INT IDENTITY(1,1) NOT NULL,
    HoTen        NVARCHAR(100)     NOT NULL,
    SoDienThoai  VARCHAR(15)       NOT NULL,
    DiaChi       NVARCHAR(200)     NULL,
    CONSTRAINT PK_KhachHang PRIMARY KEY (MaKH),
    CONSTRAINT UQ_KhachHang_SDT UNIQUE (SoDienThoai),
    CONSTRAINT CK_KhachHang_SDT CHECK (SoDienThoai NOT LIKE '%[^0-9]%' AND LEN(SoDienThoai) BETWEEN 9 AND 11)
);
GO

-- 2.4 DanhMuc: nhóm đồ uống
CREATE TABLE DanhMuc (
    MaDM   INT IDENTITY(1,1) NOT NULL,
    TenDM  NVARCHAR(100)     NOT NULL,
    MoTa   NVARCHAR(200)     NULL,
    CONSTRAINT PK_DanhMuc PRIMARY KEY (MaDM),
    CONSTRAINT UQ_DanhMuc_TenDM UNIQUE (TenDM)
);
GO

-- 2.5 SanPham: menu đồ uống (ngừng kinh doanh = TrangThai 0, không xóa để giữ lịch sử)
CREATE TABLE SanPham (
    MaSP       INT IDENTITY(1,1) NOT NULL,
    TenSP      NVARCHAR(100)     NOT NULL,
    GiaBan     DECIMAL(18,0)     NOT NULL,
    MaDM       INT               NOT NULL,
    TrangThai  BIT               NOT NULL CONSTRAINT DF_SanPham_TrangThai DEFAULT 1, -- 1: đang bán, 0: ngừng
    CONSTRAINT PK_SanPham PRIMARY KEY (MaSP),
    CONSTRAINT UQ_SanPham_TenSP UNIQUE (TenSP),
    CONSTRAINT CK_SanPham_GiaBan CHECK (GiaBan >= 0),
    CONSTRAINT FK_SanPham_DanhMuc FOREIGN KEY (MaDM) REFERENCES DanhMuc(MaDM)
);
GO

-- 2.6 Ban
CREATE TABLE Ban (
    MaBan      INT IDENTITY(1,1) NOT NULL,
    TenBan     NVARCHAR(50)      NOT NULL,
    TrangThai  NVARCHAR(20)      NOT NULL CONSTRAINT DF_Ban_TrangThai DEFAULT N'Trống',
    CONSTRAINT PK_Ban PRIMARY KEY (MaBan),
    CONSTRAINT UQ_Ban_TenBan UNIQUE (TenBan),
    CONSTRAINT CK_Ban_TrangThai CHECK (TrangThai IN (N'Trống', N'Đang sử dụng', N'Đã đặt'))
);
GO

-- 2.7 HoaDon: thông tin chung của một lần bán
--     MaKH NULL = khách vãng lai; MaBan NULL = mua mang đi
CREATE TABLE HoaDon (
    MaHD          INT IDENTITY(1,1) NOT NULL,
    NgayLap       DATETIME          NOT NULL CONSTRAINT DF_HoaDon_NgayLap DEFAULT GETDATE(),
    MaNV          INT               NOT NULL,
    MaKH          INT               NULL,
    MaBan         INT               NULL,
    GiamGia       DECIMAL(5,2)      NOT NULL CONSTRAINT DF_HoaDon_GiamGia DEFAULT 0,  -- phần trăm
    TongTien      DECIMAL(18,0)     NOT NULL CONSTRAINT DF_HoaDon_TongTien DEFAULT 0, -- đã trừ giảm giá
    PhuongThucTT  NVARCHAR(30)      NULL,
    TrangThai     NVARCHAR(20)      NOT NULL CONSTRAINT DF_HoaDon_TrangThai DEFAULT N'Chưa thanh toán',
    CONSTRAINT PK_HoaDon PRIMARY KEY (MaHD),
    CONSTRAINT CK_HoaDon_GiamGia CHECK (GiamGia BETWEEN 0 AND 100),
    CONSTRAINT CK_HoaDon_TongTien CHECK (TongTien >= 0),
    CONSTRAINT CK_HoaDon_PTTT CHECK (PhuongThucTT IS NULL OR PhuongThucTT IN (N'Tiền mặt', N'Chuyển khoản', N'Ví điện tử')),
    CONSTRAINT CK_HoaDon_TrangThai CHECK (TrangThai IN (N'Chưa thanh toán', N'Đã thanh toán')),
    CONSTRAINT FK_HoaDon_NhanVien FOREIGN KEY (MaNV)  REFERENCES NhanVien(MaNV),
    CONSTRAINT FK_HoaDon_KhachHang FOREIGN KEY (MaKH) REFERENCES KhachHang(MaKH),
    CONSTRAINT FK_HoaDon_Ban FOREIGN KEY (MaBan)      REFERENCES Ban(MaBan)
);
GO

-- 2.8 ChiTietHoaDon: từng món; DonGia là giá TẠI THỜI ĐIỂM BÁN (bảo toàn lịch sử khi đổi giá)
CREATE TABLE ChiTietHoaDon (
    MaHD       INT           NOT NULL,
    MaSP       INT           NOT NULL,
    SoLuong    INT           NOT NULL,
    DonGia     DECIMAL(18,0) NOT NULL,
    ThanhTien  AS (SoLuong * DonGia) PERSISTED,
    CONSTRAINT PK_ChiTietHoaDon PRIMARY KEY (MaHD, MaSP),
    CONSTRAINT CK_CTHD_SoLuong CHECK (SoLuong > 0),
    CONSTRAINT CK_CTHD_DonGia CHECK (DonGia >= 0),
    CONSTRAINT FK_CTHD_HoaDon FOREIGN KEY (MaHD) REFERENCES HoaDon(MaHD) ON DELETE CASCADE,
    CONSTRAINT FK_CTHD_SanPham FOREIGN KEY (MaSP) REFERENCES SanPham(MaSP)
);
GO

-- Chỉ mục hỗ trợ thống kê và tìm kiếm
CREATE INDEX IX_HoaDon_NgayLap ON HoaDon(NgayLap);
CREATE INDEX IX_HoaDon_MaBan   ON HoaDon(MaBan, TrangThai);
CREATE INDEX IX_SanPham_MaDM   ON SanPham(MaDM);
GO

-- 3. DỮ LIỆU MẪU ---------------------------------------------------------

-- 3.1 Nhân viên
INSERT INTO NhanVien (HoTen, SoDienThoai, DiaChi, ChucVu, NgayVaoLam) VALUES
(N'Nguyễn Văn Quản',  '0901000001', N'12 Lê Lợi, Hà Nội',         N'Quản lý',   '2024-01-10'),
(N'Trần Thị Mai',     '0901000002', N'45 Trần Phú, Hà Nội',       N'Thu ngân',  '2024-03-15'),
(N'Lê Hoàng Nam',     '0901000003', N'78 Nguyễn Trãi, Hà Nội',    N'Pha chế',   '2024-06-01'),
(N'Phạm Thu Hà',      '0901000004', N'9 Kim Mã, Hà Nội',          N'Phục vụ',   '2025-02-20');
GO

-- 3.2 Tài khoản (mật khẩu băm SHA-256, chữ hoa; khớp với PasswordUtil.java)
INSERT INTO TaiKhoan (TenDangNhap, MatKhau, VaiTro, MaNV) VALUES
('admin', CONVERT(VARCHAR(64), HASHBYTES('SHA2_256', 'admin123'), 2), N'Admin',     1),
('nv01',  CONVERT(VARCHAR(64), HASHBYTES('SHA2_256', '123456'),   2), N'Nhân viên', 2),
('nv02',  CONVERT(VARCHAR(64), HASHBYTES('SHA2_256', '123456'),   2), N'Nhân viên', 3);
GO

-- 3.3 Khách hàng
INSERT INTO KhachHang (HoTen, SoDienThoai, DiaChi) VALUES
(N'Đỗ Minh Anh',    '0912000001', N'Cầu Giấy, Hà Nội'),
(N'Vũ Thanh Bình',  '0912000002', N'Đống Đa, Hà Nội'),
(N'Hoàng Khánh Linh','0912000003', N'Thanh Xuân, Hà Nội'),
(N'Bùi Quốc Huy',   '0912000004', N'Hai Bà Trưng, Hà Nội'),
(N'Ngô Phương Thảo','0912000005', N'Ba Đình, Hà Nội');
GO

-- 3.4 Danh mục
INSERT INTO DanhMuc (TenDM, MoTa) VALUES
(N'Cà phê',            N'Các loại cà phê pha phin và pha máy'),
(N'Trà sữa',           N'Trà sữa truyền thống và các vị đặc biệt'),
(N'Trà trái cây',      N'Trà kết hợp trái cây tươi'),
(N'Sinh tố',           N'Sinh tố trái cây xay'),
(N'Nước ép',           N'Nước ép trái cây nguyên chất'),
(N'Cacao & Đá xay',    N'Cacao, matcha đá xay và đồ uống khác');
GO

-- 3.5 Sản phẩm (MaDM: 1 Cà phê, 2 Trà sữa, 3 Trà trái cây, 4 Sinh tố, 5 Nước ép, 6 Cacao & Đá xay)
INSERT INTO SanPham (TenSP, GiaBan, MaDM) VALUES
(N'Cà phê đen',            25000, 1),
(N'Cà phê sữa',            29000, 1),
(N'Bạc xỉu',               32000, 1),
(N'Cappuccino',            45000, 1),
(N'Latte',                 45000, 1),
(N'Americano',             39000, 1),
(N'Trà sữa truyền thống',  35000, 2),
(N'Trà sữa matcha',        42000, 2),
(N'Trà sữa socola',        42000, 2),
(N'Trà sữa khoai môn',     42000, 2),
(N'Trà sữa trân châu đường đen', 45000, 2),
(N'Trà đào cam sả',        40000, 3),
(N'Trà vải',               38000, 3),
(N'Trà tắc',               25000, 3),
(N'Trà chanh',             22000, 3),
(N'Sinh tố bơ',            45000, 4),
(N'Sinh tố xoài',          42000, 4),
(N'Sinh tố dâu',           42000, 4),
(N'Nước ép cam',           38000, 5),
(N'Nước ép dưa hấu',       35000, 5),
(N'Nước ép ổi',            35000, 5),
(N'Cacao nóng',            40000, 6),
(N'Cacao đá',              42000, 6),
(N'Matcha đá xay',         48000, 6);
GO

-- 3.6 Bàn
INSERT INTO Ban (TenBan) VALUES
(N'Bàn 01'),(N'Bàn 02'),(N'Bàn 03'),(N'Bàn 04'),(N'Bàn 05'),(N'Bàn 06'),
(N'Bàn 07'),(N'Bàn 08'),(N'Bàn 09'),(N'Bàn 10');
UPDATE Ban SET TrangThai = N'Đã đặt' WHERE TenBan = N'Bàn 08';
GO

-- 3.7 Hóa đơn mẫu (đã thanh toán, nhiều ngày khác nhau để thống kê có dữ liệu)
INSERT INTO HoaDon (NgayLap, MaNV, MaKH, MaBan, GiamGia, PhuongThucTT, TrangThai) VALUES
(DATEADD(DAY, -6, GETDATE()), 2, 1,    1,    0,  N'Tiền mặt',    N'Đã thanh toán'),
(DATEADD(DAY, -5, GETDATE()), 2, NULL, 2,    0,  N'Chuyển khoản',N'Đã thanh toán'),
(DATEADD(DAY, -4, GETDATE()), 3, 2,    3,    10, N'Tiền mặt',    N'Đã thanh toán'),
(DATEADD(DAY, -3, GETDATE()), 2, NULL, NULL, 0,  N'Ví điện tử',  N'Đã thanh toán'),
(DATEADD(DAY, -2, GETDATE()), 3, 3,    4,    5,  N'Tiền mặt',    N'Đã thanh toán'),
(DATEADD(DAY, -1, GETDATE()), 2, NULL, 5,    0,  N'Chuyển khoản',N'Đã thanh toán'),
(GETDATE(),                   2, 4,    6,    0,  N'Tiền mặt',    N'Đã thanh toán');
GO

-- 3.8 Chi tiết hóa đơn mẫu (DonGia lấy từ giá bán hiện tại của SanPham)
-- Hóa đơn 1..7 theo thứ tự INSERT ở trên (MaHD tự tăng từ 1).
INSERT INTO ChiTietHoaDon (MaHD, MaSP, SoLuong, DonGia)
SELECT v.MaHD, v.MaSP, v.SoLuong, sp.GiaBan
FROM (VALUES
    (1, 2, 2), (1, 7, 1),
    (2, 3, 1), (2, 12, 2), (2, 4, 1),
    (3, 7, 3), (3, 8, 2),
    (4, 1, 2), (4, 14, 2),
    (5, 16, 1), (5, 19, 2), (5, 2, 1),
    (6, 7, 2), (6, 11, 1), (6, 2, 2),
    (7, 2, 3), (7, 3, 1), (7, 12, 1)
) AS v(MaHD, MaSP, SoLuong)
JOIN SanPham sp ON sp.MaSP = v.MaSP;
GO

-- Tính lại TongTien = tổng thành tiền * (100 - giảm giá) / 100, làm tròn đến đồng
UPDATE hd
SET TongTien = ROUND(t.Tong * (100 - hd.GiamGia) / 100, 0)
FROM HoaDon hd
JOIN (SELECT MaHD, SUM(ThanhTien) AS Tong FROM ChiTietHoaDon GROUP BY MaHD) t ON t.MaHD = hd.MaHD;
GO

-- 4. TRUY VẤN KIỂM TRA DỮ LIỆU -------------------------------------------
-- (Bôi đen từng câu và Execute để xem kết quả khi cần chụp ảnh báo cáo)

-- 4.1 Số dòng của từng bảng
SELECT N'NhanVien' AS Bang, COUNT(*) AS SoDong FROM NhanVien UNION ALL
SELECT N'TaiKhoan', COUNT(*) FROM TaiKhoan UNION ALL
SELECT N'KhachHang', COUNT(*) FROM KhachHang UNION ALL
SELECT N'DanhMuc', COUNT(*) FROM DanhMuc UNION ALL
SELECT N'SanPham', COUNT(*) FROM SanPham UNION ALL
SELECT N'Ban', COUNT(*) FROM Ban UNION ALL
SELECT N'HoaDon', COUNT(*) FROM HoaDon UNION ALL
SELECT N'ChiTietHoaDon', COUNT(*) FROM ChiTietHoaDon;
GO

-- 4.2 Sản phẩm kèm danh mục
SELECT sp.MaSP, sp.TenSP, sp.GiaBan, dm.TenDM, sp.TrangThai
FROM SanPham sp JOIN DanhMuc dm ON dm.MaDM = sp.MaDM
ORDER BY dm.TenDM, sp.TenSP;
GO

-- 4.3 Hóa đơn kèm nhân viên, khách hàng, bàn
SELECT hd.MaHD, hd.NgayLap, nv.HoTen AS NhanVien, ISNULL(kh.HoTen, N'Khách vãng lai') AS KhachHang,
       ISNULL(b.TenBan, N'Mang đi') AS Ban, hd.GiamGia, hd.TongTien, hd.PhuongThucTT, hd.TrangThai
FROM HoaDon hd
JOIN NhanVien nv ON nv.MaNV = hd.MaNV
LEFT JOIN KhachHang kh ON kh.MaKH = hd.MaKH
LEFT JOIN Ban b ON b.MaBan = hd.MaBan
ORDER BY hd.MaHD;
GO

-- 4.4 Kiểm tra tổng tiền hóa đơn khớp chi tiết (kết quả phải rỗng)
SELECT hd.MaHD, hd.TongTien, ROUND(SUM(ct.ThanhTien) * (100 - hd.GiamGia) / 100, 0) AS TinhLai
FROM HoaDon hd JOIN ChiTietHoaDon ct ON ct.MaHD = hd.MaHD
GROUP BY hd.MaHD, hd.TongTien, hd.GiamGia
HAVING hd.TongTien <> ROUND(SUM(ct.ThanhTien) * (100 - hd.GiamGia) / 100, 0);
GO

-- 5. TRUY VẤN THỐNG KÊ ----------------------------------------------------

-- 5.1 Doanh thu hôm nay
SELECT ISNULL(SUM(TongTien), 0) AS DoanhThuHomNay, COUNT(*) AS SoHoaDon
FROM HoaDon
WHERE TrangThai = N'Đã thanh toán' AND CAST(NgayLap AS DATE) = CAST(GETDATE() AS DATE);
GO

-- 5.2 Doanh thu theo ngày
SELECT CAST(NgayLap AS DATE) AS Ngay, COUNT(*) AS SoHoaDon, SUM(TongTien) AS DoanhThu
FROM HoaDon
WHERE TrangThai = N'Đã thanh toán'
GROUP BY CAST(NgayLap AS DATE)
ORDER BY Ngay DESC;
GO

-- 5.3 Doanh thu theo tháng
SELECT YEAR(NgayLap) AS Nam, MONTH(NgayLap) AS Thang, COUNT(*) AS SoHoaDon, SUM(TongTien) AS DoanhThu
FROM HoaDon
WHERE TrangThai = N'Đã thanh toán'
GROUP BY YEAR(NgayLap), MONTH(NgayLap)
ORDER BY Nam DESC, Thang DESC;
GO

-- 5.4 Sản phẩm bán chạy (top 10)
SELECT TOP 10 sp.TenSP, SUM(ct.SoLuong) AS SoLuongBan, SUM(ct.ThanhTien) AS DoanhThu
FROM ChiTietHoaDon ct
JOIN HoaDon hd ON hd.MaHD = ct.MaHD AND hd.TrangThai = N'Đã thanh toán'
JOIN SanPham sp ON sp.MaSP = ct.MaSP
GROUP BY sp.TenSP
ORDER BY SoLuongBan DESC;
GO

PRINT N'Tạo database CoffeeHouseDB thành công.';
GO
