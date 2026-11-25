package com.coffeehouse.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Lớp kết nối SQL Server tập trung. Cấu hình đọc từ db.properties:
 *  1. file db.properties nằm cạnh chương trình (thư mục chạy) nếu có;
 *  2. nếu không có thì đọc /config/db.properties trong resources.
 * Không hard-code thông tin kết nối ở bất kỳ file nào khác.
 */
public final class DBConnection {
    private static Properties props;

    private DBConnection() {}

    private static synchronized Properties loadProps() {
        if (props != null) return props;
        Properties p = new Properties();
        File external = new File("db.properties");
        try {
            if (external.isFile()) {
                try (InputStream in = new FileInputStream(external)) { p.load(in); }
            } else {
                try (InputStream in = DBConnection.class.getResourceAsStream("/config/db.properties")) {
                    if (in == null) {
                        throw new IllegalStateException("Không tìm thấy file cấu hình db.properties");
                    }
                    p.load(in);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được db.properties: " + e.getMessage(), e);
        }
        props = p;
        return props;
    }

    private static String buildUrl(Properties p) {
        String host = p.getProperty("db.host", "localhost").trim();
        String port = p.getProperty("db.port", "").trim();
        String instance = p.getProperty("db.instance", "").trim();
        String db = p.getProperty("db.name", "CoffeeHouseDB").trim();
        boolean windows = "windows".equalsIgnoreCase(p.getProperty("db.auth", "sql").trim());

        StringBuilder url = new StringBuilder("jdbc:sqlserver://").append(host);
        if (!instance.isEmpty()) url.append("\\").append(instance);
        if (!port.isEmpty() && instance.isEmpty()) url.append(":").append(port);
        url.append(";databaseName=").append(db);
        url.append(";encrypt=true;trustServerCertificate=true");
        if (windows) url.append(";integratedSecurity=true");
        return url.toString();
    }

    /** Mở kết nối mới. Người gọi phải đóng bằng try-with-resources. */
    public static Connection getConnection() throws SQLException {
        Properties p;
        try {
            p = loadProps();
        } catch (IllegalStateException e) {
            // Lỗi cấu hình được báo như lỗi kết nối để mọi form xử lý thống nhất
            throw new SQLException(e.getMessage(), e);
        }
        String url = buildUrl(p);
        if ("windows".equalsIgnoreCase(p.getProperty("db.auth", "sql").trim())) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, p.getProperty("db.user", ""), p.getProperty("db.password", ""));
    }

    /** Kiểm tra kết nối; trả về null nếu OK, ngược lại trả về thông báo lỗi. */
    public static String testConnection() {
        try (Connection c = getConnection()) {
            return c.isValid(3) ? null : "Kết nối không hợp lệ";
        } catch (SQLException | RuntimeException e) {
            return e.getMessage();
        }
    }

    /** Chuyển lỗi SQL thành thông báo dễ hiểu cho người dùng. */
    public static String friendlyError(SQLException e) {
        int code = e.getErrorCode();
        if (code == 2627 || code == 2601) return "Dữ liệu bị trùng (số điện thoại, tên hoặc mã đã tồn tại).";
        if (code == 547) return "Dữ liệu đang được sử dụng ở nơi khác hoặc vi phạm ràng buộc, không thể thực hiện.";
        return "Lỗi cơ sở dữ liệu: " + e.getMessage();
    }
}
