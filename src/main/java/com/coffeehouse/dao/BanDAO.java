package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.Ban;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BanDAO {

    private Ban map(ResultSet rs) throws SQLException {
        Ban b = new Ban();
        b.setMaBan(rs.getInt("MaBan"));
        b.setTenBan(rs.getString("TenBan"));
        b.setTrangThai(rs.getString("TrangThai"));
        return b;
    }

    public List<Ban> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM Ban WHERE TenBan LIKE ? OR TrangThai LIKE ? ORDER BY MaBan";
        List<Ban> list = new ArrayList<>();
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

    public List<Ban> getAll() throws SQLException {
        return search("");
    }

    public void insert(Ban b) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO Ban (TenBan, TrangThai) VALUES (?,?)")) {
            ps.setString(1, b.getTenBan());
            ps.setString(2, b.getTrangThai());
            ps.executeUpdate();
        }
    }

    public void update(Ban b) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE Ban SET TenBan=?, TrangThai=? WHERE MaBan=?")) {
            ps.setString(1, b.getTenBan());
            ps.setString(2, b.getTrangThai());
            ps.setInt(3, b.getMaBan());
            ps.executeUpdate();
        }
    }

    /** Xóa bàn; nếu bàn đã có hóa đơn, khóa ngoại sẽ chặn. */
    public void delete(int maBan) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Ban WHERE MaBan = ?")) {
            ps.setInt(1, maBan);
            ps.executeUpdate();
        }
    }

    /** Có hóa đơn chưa thanh toán đang gắn với bàn này không. */
    public boolean hasOpenInvoice(int maBan) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM HoaDon WHERE MaBan = ? AND TrangThai = N'Chưa thanh toán'")) {
            ps.setInt(1, maBan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
