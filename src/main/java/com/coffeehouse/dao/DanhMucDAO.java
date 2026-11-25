package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.DanhMuc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DanhMucDAO {

    private DanhMuc map(ResultSet rs) throws SQLException {
        DanhMuc d = new DanhMuc();
        d.setMaDM(rs.getInt("MaDM"));
        d.setTenDM(rs.getString("TenDM"));
        d.setMoTa(rs.getString("MoTa"));
        return d;
    }

    public List<DanhMuc> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM DanhMuc WHERE TenDM LIKE ? OR MoTa LIKE ? ORDER BY MaDM";
        List<DanhMuc> list = new ArrayList<>();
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

    public List<DanhMuc> getAll() throws SQLException {
        return search("");
    }

    public void insert(DanhMuc d) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO DanhMuc (TenDM, MoTa) VALUES (?,?)")) {
            ps.setString(1, d.getTenDM());
            ps.setString(2, d.getMoTa());
            ps.executeUpdate();
        }
    }

    public void update(DanhMuc d) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE DanhMuc SET TenDM=?, MoTa=? WHERE MaDM=?")) {
            ps.setString(1, d.getTenDM());
            ps.setString(2, d.getMoTa());
            ps.setInt(3, d.getMaDM());
            ps.executeUpdate();
        }
    }

    public int countProducts(int maDM) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM SanPham WHERE MaDM = ?")) {
            ps.setInt(1, maDM);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Chỉ xóa khi không còn sản phẩm thuộc danh mục. */
    public void delete(int maDM) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM DanhMuc WHERE MaDM = ?")) {
            ps.setInt(1, maDM);
            ps.executeUpdate();
        }
    }
}
