# Coffee House Management

Phần mềm desktop **quản lý quán cà phê và trà sữa** - đồ án môn Java.
Công nghệ: **Java Swing**, **JDBC**, **Microsoft SQL Server**, **Maven**, kiến trúc MVC đơn giản.

## 1. Chức năng

| Nhóm | Chức năng | Admin | Nhân viên |
|---|---|:---:|:---:|
| Hệ thống | Đăng nhập, đăng xuất, phân quyền | ✔ | ✔ |
| Bán hàng | Chọn bàn / mang đi, chọn món, giỏ hàng (+, −, xóa), giảm giá %, thanh toán, lưu đơn giữ bàn, hủy đơn, in hóa đơn | ✔ | ✔ |
| Hóa đơn | Danh sách, tìm theo mã / khách / nhân viên / khoảng ngày, xem chi tiết, in | ✔ | ✔ |
| Khách hàng | Thêm, sửa, xóa (nếu chưa có hóa đơn), tìm kiếm, xem lịch sử mua hàng | ✔ | ✔ |
| Bàn | Xem, đổi Trống/Đã đặt, chuyển bàn | ✔ | ✔ |
| Bàn | Thêm, xóa bàn | ✔ | |
| Sản phẩm | Thêm, sửa, ngừng kinh doanh / bán lại, xóa (nếu chưa từng bán), tìm kiếm, lọc theo danh mục | ✔ | |
| Danh mục | Thêm, sửa, xóa (khi không còn sản phẩm), tìm kiếm | ✔ | |
| Nhân viên | Thêm, sửa, ngừng hoạt động / làm lại, tìm kiếm | ✔ | |
| Tài khoản | Thêm, sửa, đổi mật khẩu, khóa / mở khóa | ✔ | |
| Thống kê | Doanh thu hôm nay / theo ngày / theo tháng, tổng số hóa đơn, số ly bán, top bán chạy (bảng + biểu đồ) | ✔ | |

Điểm kỹ thuật chính:

- Thanh toán / lưu đơn dùng **một transaction** (hóa đơn + chi tiết + trạng thái bàn); lỗi ở bước nào cũng rollback.
- `ChiTietHoaDon.DonGia` lưu giá tại thời điểm bán nên đổi giá không làm sai hóa đơn cũ; sản phẩm và nhân viên chỉ "ngừng" chứ không xóa khi đã có lịch sử.
- Toàn bộ SQL dùng `PreparedStatement` + `try-with-resources`; SQL nằm trong lớp DAO, không nằm trong giao diện.
- Mật khẩu lưu dạng **SHA-256**; thông tin kết nối nằm trong `db.properties`, không đưa lên GitHub.

## 2. Yêu cầu cài đặt

| Thành phần | Phiên bản gợi ý |
|---|---|
| JDK | 17 trở lên (dự án biên dịch với `release 17`) |
| Maven | 3.8 trở lên |
| SQL Server | 2017 trở lên (bản Express đủ dùng) |
| SSMS | SQL Server Management Studio |
| IDE | Visual Studio Code + *Extension Pack for Java* |

Kiểm tra: mở Terminal gõ `java -version` và `mvn -version`.

## 3. Tạo cơ sở dữ liệu

1. Mở **SSMS**, kết nối vào SQL Server của bạn.
2. Chọn **File → Open → File...**, mở `database/database.sql`.
3. Bấm **Execute (F5)**. Script sẽ xóa và tạo lại database `CoffeeHouseDB` cùng dữ liệu mẫu (an toàn khi chạy lại).
4. Cuối cửa sổ Messages phải có dòng *Tạo database CoffeeHouseDB thành công.*
5. Chạy thử `SELECT * FROM SanPham;` để chắc chắn có dữ liệu.

## 4. Cấu hình kết nối JDBC

Chương trình đọc `db.properties` theo thứ tự: (1) file `db.properties` **nằm cạnh nơi chạy chương trình**; (2) nếu không có thì dùng `src/main/resources/config/db.properties`.

Mẫu có sẵn ở `src/main/resources/config/db.properties.example`. Sao chép thành `db.properties` rồi sửa:

```properties
db.host=localhost
db.port=1433
db.instance=
db.name=CoffeeHouseDB
db.auth=sql
db.user=sa
db.password=MAT_KHAU_SQL_SERVER_CUA_BAN
```

### Cách A - SQL Server Authentication (khuyên dùng, không cần cài thêm gì)

1. Trong SSMS: chuột phải tên server → **Properties → Security** → chọn **SQL Server and Windows Authentication mode** → OK → khởi động lại dịch vụ SQL Server.
2. Bật đăng nhập `sa`: **Security → Logins → sa → Properties**: đặt mật khẩu, tab *Status* chọn *Login: Enabled*.
3. Bật TCP/IP: mở **SQL Server Configuration Manager → SQL Server Network Configuration → Protocols for ...** → *TCP/IP* = **Enabled**, rồi khởi động lại dịch vụ SQL Server.
4. Điền `db.user=sa` và `db.password` như trên.

### Cách B - SQL Server Express có tên instance

Nếu server hiển thị dạng `MAYTINH\SQLEXPRESS`: đặt `db.host=MAYTINH` (hoặc `localhost`), `db.instance=SQLEXPRESS`, để trống `db.port`. Cần bật dịch vụ **SQL Server Browser**.

### Cách C - Windows Authentication

Đặt `db.auth=windows` (không cần `db.user`, `db.password`). Cách này cần thêm file `mssql-jdbc_auth-<phiên bản>-x64.dll` (có trong gói tải của Microsoft JDBC Driver) đặt trong thư mục có trong `PATH` hoặc thư mục `bin` của JDK. Nếu bị lỗi *"This driver is not configured for integrated authentication"* thì dùng Cách A.

> **Không commit mật khẩu.** `db.properties` đã nằm trong `.gitignore`; chỉ commit file `db.properties.example`.

## 5. Chạy chương trình

**Cách 1 - Maven (cần Internet lần đầu để tải JDBC driver):**

```bash
mvn compile
mvn exec:java
```

**Cách 2 - đóng gói file jar chạy được:**

```bash
mvn package
# đặt db.properties cạnh file jar rồi chạy:
java -jar target/coffee-house-management-1.0.0-jar-with-dependencies.jar
```

**Cách 3 - VS Code:** mở thư mục dự án, đợi Java Extension nạp Maven xong, mở `src/main/java/com/coffeehouse/main/Main.java` rồi bấm **Run**.

Khi mở, chương trình tự kiểm tra kết nối; nếu lỗi sẽ hiện thông báo kèm nội dung lỗi của driver (sai mật khẩu, chưa bật TCP/IP, sai tên server...).

### Tài khoản mẫu

| Tên đăng nhập | Mật khẩu | Vai trò |
|---|---|---|
| `admin` | `admin123` | Admin |
| `nv01` | `123456` | Nhân viên |
| `nv02` | `123456` | Nhân viên |

Hãy đổi mật khẩu mẫu trước khi dùng thật (mục *Tài khoản*, dành cho Admin).

## 6. Cấu trúc thư mục

```
CoffeeHouse/
├── pom.xml
├── README.md
├── database/
│   └── database.sql              # tạo DB, bảng, ràng buộc, dữ liệu mẫu, truy vấn kiểm tra & thống kê
├── docs/
│   ├── ERD.md                    # thiết kế CSDL + sơ đồ ERD (Mermaid)
│   ├── TEST_CASES.md             # bảng kiểm thử (điền kết quả thực tế sau khi chạy)
│   └── diagrams/                 # erd / fdd / usecase (.mmd và .png)
└── src/main/
    ├── java/com/coffeehouse/
    │   ├── main/        Main.java
    │   ├── database/    DBConnection.java
    │   ├── model/       NhanVien, TaiKhoan, KhachHang, DanhMuc, SanPham, Ban, HoaDon, ChiTietHoaDon
    │   ├── dao/         TaiKhoanDAO, NhanVienDAO, KhachHangDAO, DanhMucDAO, SanPhamDAO, BanDAO, HoaDonDAO, ThongKeDAO
    │   ├── controller/  AuthController, SalesController
    │   ├── view/        LoginForm, MainForm, SalesForm, InvoiceForm, ProductForm, CategoryForm,
    │   │                EmployeeForm, CustomerForm, TableForm, AccountForm, StatisticsForm,
    │   │                InvoiceDialog, BarChartPanel, UIHelper, Refreshable
    │   └── utils/       PasswordUtil, Validator, Session
    └── resources/config/ db.properties.example, db.properties
```

## 7. Đưa mã nguồn lên GitHub

1. Tạo repository trống trên GitHub (ví dụ `coffee-house-management`).
2. Trong thư mục dự án:

```bash
git init
git add .
git status          # kiểm tra KHÔNG có db.properties trong danh sách
git commit -m "Coffee House Management - do an Java Swing"
git branch -M main
git remote add origin https://github.com/<ten-tai-khoan>/coffee-house-management.git
git push -u origin main
```

3. Gửi đường dẫn repository cho giảng viên (hạn nộp link phần mềm: **19/11/2026**).

## 8. Báo cáo, kiểm thử và trạng thái thực tế

- Báo cáo Word: `BaoCao_CoffeeHouse.docx` (3 chương theo yêu cầu giảng viên). Mở bằng Word, bấm **Yes** khi Word hỏi cập nhật mục lục; chèn ảnh chụp giao diện vào các khung có chú thích `[CHÈN ẢNH ...]`.
- Bảng kiểm thử: `docs/TEST_CASES.md` (cũng có trong báo cáo mục 3.13).

Đã làm được trong môi trường phát triển (không có SQL Server): biên dịch toàn bộ 38 file Java bằng `javac` không lỗi; kiểm tra tự động 17 phép tính (giỏ hàng, giảm giá và làm tròn, kiểm tra dữ liệu nhập, mã băm SHA-256 khớp `HASHBYTES`); dựng màn hình đăng nhập và kiểm tra thông báo khi thiếu cấu hình.

**Chưa chạy trên SQL Server thật:** `database.sql` và toàn bộ thao tác CSDL của các form. Bạn cần chạy theo mục 3-5 và điền kết quả vào bảng kiểm thử. Nếu SSMS báo lỗi khi chạy script hoặc phần mềm báo lỗi SQL, hãy gửi nguyên văn thông báo lỗi và ảnh chụp để được sửa đúng vị trí.
