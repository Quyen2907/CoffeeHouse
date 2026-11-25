package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.KhachHang;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class KhachHangDAO {

    private KhachHang map(ResultSet rs) throws SQLException {
        KhachHang k = new KhachHang();
        k.setMaKH(rs.getInt("MaKH"));
        k.setHoTen(rs.getString("HoTen"));
        k.setSoDienThoai(rs.getString("SoDienThoai"));
        k.setDiaChi(rs.getString("DiaChi"));
        return k;
    }

    public List<KhachHang> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM KhachHang WHERE HoTen LIKE ? OR SoDienThoai LIKE ? ORDER BY MaKH";
        List<KhachHang> list = new ArrayList<>();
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

    public void insert(KhachHang k) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO KhachHang (HoTen, SoDienThoai, DiaChi) VALUES (?,?,?)")) {
            ps.setString(1, k.getHoTen());
            ps.setString(2, k.getSoDienThoai());
            ps.setString(3, k.getDiaChi());
            ps.executeUpdate();
        }
    }

    public void update(KhachHang k) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE KhachHang SET HoTen=?, SoDienThoai=?, DiaChi=? WHERE MaKH=?")) {
            ps.setString(1, k.getHoTen());
            ps.setString(2, k.getSoDienThoai());
            ps.setString(3, k.getDiaChi());
            ps.setInt(4, k.getMaKH());
            ps.executeUpdate();
        }
    }

    /** Xóa khách hàng; nếu đã có hóa đơn, khóa ngoại sẽ chặn (lỗi 547). */
    public void delete(int maKH) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM KhachHang WHERE MaKH = ?")) {
            ps.setInt(1, maKH);
            ps.executeUpdate();
        }
    }
}
