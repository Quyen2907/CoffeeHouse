package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Các truy vấn thống kê; chỉ tính hóa đơn Đã thanh toán. Mỗi dòng kết quả là Object[]. */
public class ThongKeDAO {
    private static final String PAID = "hd.TrangThai = N'Đã thanh toán'";

    /** {số hóa đơn (Integer), doanh thu (BigDecimal), số ly bán (Integer)} trong khoảng ngày [from, to]. */
    public Object[] tongQuan(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT COUNT(*), ISNULL(SUM(hd.TongTien),0), " +
                     "ISNULL((SELECT SUM(ct.SoLuong) FROM ChiTietHoaDon ct JOIN HoaDon h2 ON h2.MaHD = ct.MaHD " +
                     "WHERE h2.TrangThai = N'Đã thanh toán' AND CAST(h2.NgayLap AS DATE) BETWEEN ? AND ?),0) " +
                     "FROM HoaDon hd WHERE " + PAID + " AND CAST(hd.NgayLap AS DATE) BETWEEN ? AND ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            ps.setDate(3, Date.valueOf(from));
            ps.setDate(4, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Object[]{rs.getInt(1), rs.getBigDecimal(2), rs.getInt(3)};
            }
        }
    }

    public BigDecimal doanhThuHomNay() throws SQLException {
        String sql = "SELECT ISNULL(SUM(hd.TongTien),0) FROM HoaDon hd WHERE " + PAID +
                     " AND CAST(hd.NgayLap AS DATE) = CAST(GETDATE() AS DATE)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    /** Mỗi dòng: {LocalDate ngày, Integer số hóa đơn, BigDecimal doanh thu}. */
    public List<Object[]> theoNgay(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT CAST(hd.NgayLap AS DATE) AS Ngay, COUNT(*), SUM(hd.TongTien) FROM HoaDon hd " +
                     "WHERE " + PAID + " AND CAST(hd.NgayLap AS DATE) BETWEEN ? AND ? " +
                     "GROUP BY CAST(hd.NgayLap AS DATE) ORDER BY Ngay";
        List<Object[]> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    list.add(new Object[]{rs.getDate(1).toLocalDate(), rs.getInt(2), rs.getBigDecimal(3)});
            }
        }
        return list;
    }

    /** Mỗi dòng: {Integer tháng, Integer số hóa đơn, BigDecimal doanh thu} của một năm. */
    public List<Object[]> theoThang(int year) throws SQLException {
        String sql = "SELECT MONTH(hd.NgayLap), COUNT(*), SUM(hd.TongTien) FROM HoaDon hd " +
                     "WHERE " + PAID + " AND YEAR(hd.NgayLap) = ? GROUP BY MONTH(hd.NgayLap) ORDER BY MONTH(hd.NgayLap)";
        List<Object[]> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Object[]{rs.getInt(1), rs.getInt(2), rs.getBigDecimal(3)});
            }
        }
        return list;
    }

    /** Mỗi dòng: {String tên sản phẩm, Integer số lượng bán, BigDecimal doanh thu}. */
    public List<Object[]> banChay(LocalDate from, LocalDate to, int limit) throws SQLException {
        String sql = "SELECT TOP (?) sp.TenSP, SUM(ct.SoLuong) AS SL, SUM(ct.ThanhTien) " +
                     "FROM ChiTietHoaDon ct JOIN HoaDon hd ON hd.MaHD = ct.MaHD " +
                     "JOIN SanPham sp ON sp.MaSP = ct.MaSP " +
                     "WHERE " + PAID + " AND CAST(hd.NgayLap AS DATE) BETWEEN ? AND ? " +
                     "GROUP BY sp.TenSP ORDER BY SL DESC, sp.TenSP";
        List<Object[]> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getBigDecimal(3)});
            }
        }
        return list;
    }
}
