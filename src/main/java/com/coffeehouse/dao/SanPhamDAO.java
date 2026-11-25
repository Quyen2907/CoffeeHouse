package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.SanPham;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class SanPhamDAO {

    private SanPham map(ResultSet rs) throws SQLException {
        SanPham s = new SanPham();
        s.setMaSP(rs.getInt("MaSP"));
        s.setTenSP(rs.getString("TenSP"));
        s.setGiaBan(rs.getBigDecimal("GiaBan"));
        s.setMaDM(rs.getInt("MaDM"));
        s.setTenDM(rs.getString("TenDM"));
        s.setTrangThai(rs.getBoolean("TrangThai"));
        return s;
    }

    /**
     * Tìm sản phẩm theo từ khóa (tên hoặc mã), lọc theo danh mục (null = tất cả), và chỉ lấy đang bán nếu onlyActive.
     */
    public List<SanPham> search(String keyword, Integer maDM, boolean onlyActive) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT sp.MaSP, sp.TenSP, sp.GiaBan, sp.MaDM, dm.TenDM, sp.TrangThai " +
            "FROM SanPham sp JOIN DanhMuc dm ON dm.MaDM = sp.MaDM " +
            "WHERE (sp.TenSP LIKE ? OR CAST(sp.MaSP AS VARCHAR(10)) = ?) ");
        if (maDM != null) sql.append("AND sp.MaDM = ? ");
        if (onlyActive) sql.append("AND sp.TrangThai = 1 ");
        sql.append("ORDER BY dm.TenDM, sp.TenSP");

        List<SanPham> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            String kw = keyword == null ? "" : keyword.trim();
            int i = 1;
            ps.setString(i++, "%" + kw + "%");
            ps.setString(i++, kw);
            if (maDM != null) ps.setInt(i++, maDM);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public void insert(SanPham s) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO SanPham (TenSP, GiaBan, MaDM, TrangThai) VALUES (?,?,?,?)")) {
            ps.setString(1, s.getTenSP());
            ps.setBigDecimal(2, s.getGiaBan());
            ps.setInt(3, s.getMaDM());
            ps.setBoolean(4, s.isTrangThai());
            ps.executeUpdate();
        }
    }

    public void update(SanPham s) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE SanPham SET TenSP=?, GiaBan=?, MaDM=?, TrangThai=? WHERE MaSP=?")) {
            ps.setString(1, s.getTenSP());
            ps.setBigDecimal(2, s.getGiaBan());
            ps.setInt(3, s.getMaDM());
            ps.setBoolean(4, s.isTrangThai());
            ps.setInt(5, s.getMaSP());
            ps.executeUpdate();
        }
    }

    /** Ngừng kinh doanh / bán lại: giữ nguyên dữ liệu để bảo toàn lịch sử hóa đơn. */
    public void setTrangThai(int maSP, boolean active) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE SanPham SET TrangThai = ? WHERE MaSP = ?")) {
            ps.setBoolean(1, active);
            ps.setInt(2, maSP);
            ps.executeUpdate();
        }
    }

    /** Xóa hẳn: chỉ thành công nếu sản phẩm chưa từng được bán (khóa ngoại chặn nếu đã có trong hóa đơn). */
    public void delete(int maSP) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM SanPham WHERE MaSP = ?")) {
            ps.setInt(1, maSP);
            ps.executeUpdate();
        }
    }
}
