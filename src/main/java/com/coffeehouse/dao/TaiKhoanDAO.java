package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.TaiKhoan;
import com.coffeehouse.utils.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TaiKhoanDAO {

    private TaiKhoan map(ResultSet rs) throws SQLException {
        TaiKhoan t = new TaiKhoan();
        t.setMaTK(rs.getInt("MaTK"));
        t.setTenDangNhap(rs.getString("TenDangNhap"));
        t.setMatKhau(rs.getString("MatKhau"));
        t.setVaiTro(rs.getString("VaiTro"));
        t.setTrangThai(rs.getBoolean("TrangThai"));
        t.setMaNV(rs.getInt("MaNV"));
        t.setHoTenNV(rs.getString("HoTen"));
        return t;
    }

    private static final String BASE =
        "SELECT tk.MaTK, tk.TenDangNhap, tk.MatKhau, tk.VaiTro, tk.TrangThai, tk.MaNV, nv.HoTen " +
        "FROM TaiKhoan tk JOIN NhanVien nv ON nv.MaNV = tk.MaNV ";

    /** Đăng nhập: trả về null nếu sai thông tin, tài khoản bị khóa hoặc nhân viên đã nghỉ. */
    public TaiKhoan login(String user, String rawPassword) throws SQLException {
        String sql = BASE + "WHERE tk.TenDangNhap = ? AND tk.MatKhau = ? AND tk.TrangThai = 1 AND nv.TrangThai = 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, PasswordUtil.hash(rawPassword));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<TaiKhoan> search(String keyword) throws SQLException {
        String sql = BASE + "WHERE tk.TenDangNhap LIKE ? OR nv.HoTen LIKE ? ORDER BY tk.MaTK";
        List<TaiKhoan> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String k = "%" + keyword.trim() + "%";
            ps.setString(1, k);
            ps.setString(2, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public void insert(TaiKhoan t, String rawPassword) throws SQLException {
        String sql = "INSERT INTO TaiKhoan (TenDangNhap, MatKhau, VaiTro, TrangThai, MaNV) VALUES (?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getTenDangNhap());
            ps.setString(2, PasswordUtil.hash(rawPassword));
            ps.setString(3, t.getVaiTro());
            ps.setBoolean(4, t.isTrangThai());
            ps.setInt(5, t.getMaNV());
            ps.executeUpdate();
        }
    }

    /** Sửa vai trò, trạng thái, nhân viên; nếu newPassword không rỗng thì đổi luôn mật khẩu. */
    public void update(TaiKhoan t, String newPassword) throws SQLException {
        boolean changePw = newPassword != null && !newPassword.isEmpty();
        String sql = "UPDATE TaiKhoan SET TenDangNhap = ?, VaiTro = ?, TrangThai = ?, MaNV = ?"
                + (changePw ? ", MatKhau = ?" : "") + " WHERE MaTK = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, t.getTenDangNhap());
            ps.setString(i++, t.getVaiTro());
            ps.setBoolean(i++, t.isTrangThai());
            ps.setInt(i++, t.getMaNV());
            if (changePw) ps.setString(i++, PasswordUtil.hash(newPassword));
            ps.setInt(i, t.getMaTK());
            ps.executeUpdate();
        }
    }

    public void setTrangThai(int maTK, boolean active) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE TaiKhoan SET TrangThai = ? WHERE MaTK = ?")) {
            ps.setBoolean(1, active);
            ps.setInt(2, maTK);
            ps.executeUpdate();
        }
    }

    /** Số tài khoản Admin đang hoạt động (để không khóa nhầm Admin cuối cùng). */
    public int countActiveAdmins() throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM TaiKhoan WHERE VaiTro = N'Admin' AND TrangThai = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
