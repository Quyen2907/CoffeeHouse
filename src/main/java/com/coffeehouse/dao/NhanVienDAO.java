package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.NhanVien;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class NhanVienDAO {

    private NhanVien map(ResultSet rs) throws SQLException {
        NhanVien n = new NhanVien();
        n.setMaNV(rs.getInt("MaNV"));
        n.setHoTen(rs.getString("HoTen"));
        n.setSoDienThoai(rs.getString("SoDienThoai"));
        n.setDiaChi(rs.getString("DiaChi"));
        n.setChucVu(rs.getString("ChucVu"));
        Date d = rs.getDate("NgayVaoLam");
        n.setNgayVaoLam(d == null ? null : d.toLocalDate());
        n.setTrangThai(rs.getBoolean("TrangThai"));
        return n;
    }

    public List<NhanVien> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM NhanVien WHERE HoTen LIKE ? OR SoDienThoai LIKE ? OR ChucVu LIKE ? ORDER BY MaNV";
        List<NhanVien> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String k = "%" + keyword.trim() + "%";
            ps.setString(1, k);
            ps.setString(2, k);
            ps.setString(3, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** Nhân viên đang làm việc (dùng cho combobox). */
    public List<NhanVien> getActive() throws SQLException {
        List<NhanVien> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM NhanVien WHERE TrangThai = 1 ORDER BY HoTen");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public void insert(NhanVien n) throws SQLException {
        String sql = "INSERT INTO NhanVien (HoTen, SoDienThoai, DiaChi, ChucVu, NgayVaoLam, TrangThai) VALUES (?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, n.getHoTen());
            ps.setString(2, n.getSoDienThoai());
            ps.setString(3, n.getDiaChi());
            ps.setString(4, n.getChucVu());
            ps.setDate(5, Date.valueOf(n.getNgayVaoLam()));
            ps.setBoolean(6, n.isTrangThai());
            ps.executeUpdate();
        }
    }

    public void update(NhanVien n) throws SQLException {
        String sql = "UPDATE NhanVien SET HoTen=?, SoDienThoai=?, DiaChi=?, ChucVu=?, NgayVaoLam=?, TrangThai=? WHERE MaNV=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, n.getHoTen());
            ps.setString(2, n.getSoDienThoai());
            ps.setString(3, n.getDiaChi());
            ps.setString(4, n.getChucVu());
            ps.setDate(5, Date.valueOf(n.getNgayVaoLam()));
            ps.setBoolean(6, n.isTrangThai());
            ps.setInt(7, n.getMaNV());
            ps.executeUpdate();
        }
    }

    /** Ngừng hoạt động / cho làm lại. Khi ngừng, khóa luôn tài khoản của nhân viên đó. */
    public void setTrangThai(int maNV, boolean active) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("UPDATE NhanVien SET TrangThai = ? WHERE MaNV = ?");
                 PreparedStatement ps2 = c.prepareStatement("UPDATE TaiKhoan SET TrangThai = 0 WHERE MaNV = ? AND ? = 0")) {
                ps.setBoolean(1, active);
                ps.setInt(2, maNV);
                ps.executeUpdate();
                ps2.setInt(1, maNV);
                ps2.setInt(2, active ? 1 : 0);
                ps2.executeUpdate();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
