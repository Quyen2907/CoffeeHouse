package com.coffeehouse.dao;

import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.Ban;
import com.coffeehouse.model.ChiTietHoaDon;
import com.coffeehouse.model.HoaDon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HoaDonDAO {

    private static final String BASE =
        "SELECT hd.MaHD, hd.NgayLap, hd.MaNV, nv.HoTen AS TenNV, hd.MaKH, kh.HoTen AS TenKH, " +
        "hd.MaBan, b.TenBan, hd.GiamGia, hd.TongTien, hd.PhuongThucTT, hd.TrangThai " +
        "FROM HoaDon hd JOIN NhanVien nv ON nv.MaNV = hd.MaNV " +
        "LEFT JOIN KhachHang kh ON kh.MaKH = hd.MaKH " +
        "LEFT JOIN Ban b ON b.MaBan = hd.MaBan ";

    private HoaDon map(ResultSet rs) throws SQLException {
        HoaDon h = new HoaDon();
        h.setMaHD(rs.getInt("MaHD"));
        h.setNgayLap(rs.getTimestamp("NgayLap"));
        h.setMaNV(rs.getInt("MaNV"));
        h.setTenNV(rs.getString("TenNV"));
        int maKH = rs.getInt("MaKH");
        h.setMaKH(rs.wasNull() ? null : maKH);
        h.setTenKH(rs.getString("TenKH"));
        int maBan = rs.getInt("MaBan");
        h.setMaBan(rs.wasNull() ? null : maBan);
        h.setTenBan(rs.getString("TenBan"));
        h.setGiamGia(rs.getBigDecimal("GiamGia"));
        h.setTongTien(rs.getBigDecimal("TongTien"));
        h.setPhuongThucTT(rs.getString("PhuongThucTT"));
        h.setTrangThai(rs.getString("TrangThai"));
        return h;
    }

    /** Tổng tiền sau giảm giá, làm tròn đến đồng (khớp công thức trong database.sql). */
    public static BigDecimal tinhTongTien(BigDecimal tongHang, BigDecimal giamGia) {
        return tongHang.multiply(BigDecimal.valueOf(100).subtract(giamGia))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    /**
     * Lưu đơn hàng bằng MỘT transaction: hóa đơn + chi tiết + trạng thái bàn.
     * - hd.maHD == 0: tạo mới; ngược lại cập nhật đơn đang mở (chưa thanh toán).
     * - pay == true: chốt thanh toán (bàn về Trống); pay == false: lưu đơn, bàn thành Đang sử dụng.
     * Bất kỳ lỗi nào cũng rollback, không để lại hóa đơn thiếu chi tiết.
     * @return mã hóa đơn
     */
    public int saveOrder(HoaDon hd, boolean pay) throws SQLException {
        if (hd.getChiTiet().isEmpty()) throw new SQLException("Hóa đơn chưa có sản phẩm nào.");
        if (pay && (hd.getPhuongThucTT() == null || hd.getPhuongThucTT().isEmpty()))
            throw new SQLException("Chưa chọn phương thức thanh toán.");

        BigDecimal tongTien = tinhTongTien(hd.getTongHang(), hd.getGiamGia());
        String trangThai = pay ? HoaDon.DA_THANH_TOAN : HoaDon.CHUA_THANH_TOAN;

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                // 1. Kiểm tra trạng thái bàn (khóa dòng để tránh hai máy cùng mở một bàn)
                if (hd.getMaBan() != null) {
                    String status = null;
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT TrangThai FROM Ban WITH (UPDLOCK, ROWLOCK) WHERE MaBan = ?")) {
                        ps.setInt(1, hd.getMaBan());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) status = rs.getString(1);
                        }
                    }
                    if (status == null) throw new SQLException("Bàn không tồn tại.");
                    if (hd.getMaHD() == 0 && Ban.DANG_SU_DUNG.equals(status))
                        throw new SQLException("Bàn đang có khách (đơn khác chưa thanh toán). Hãy chọn bàn khác.");
                }

                // 2. Tạo mới hoặc cập nhật hóa đơn
                int maHD = hd.getMaHD();
                if (maHD == 0) {
                    String sql = "INSERT INTO HoaDon (MaNV, MaKH, MaBan, GiamGia, TongTien, PhuongThucTT, TrangThai) " +
                                 "VALUES (?,?,?,?,?,?,?)";
                    try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, hd.getMaNV());
                        setNullableInt(ps, 2, hd.getMaKH());
                        setNullableInt(ps, 3, hd.getMaBan());
                        ps.setBigDecimal(4, hd.getGiamGia());
                        ps.setBigDecimal(5, tongTien);
                        ps.setString(6, pay ? hd.getPhuongThucTT() : null);
                        ps.setString(7, trangThai);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Không lấy được mã hóa đơn mới.");
                            maHD = keys.getInt(1);
                        }
                    }
                } else {
                    String sql = "UPDATE HoaDon SET MaKH=?, GiamGia=?, TongTien=?, PhuongThucTT=?, TrangThai=?" +
                                 (pay ? ", NgayLap=GETDATE()" : "") +
                                 " WHERE MaHD=? AND TrangThai = N'Chưa thanh toán'";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        setNullableInt(ps, 1, hd.getMaKH());
                        ps.setBigDecimal(2, hd.getGiamGia());
                        ps.setBigDecimal(3, tongTien);
                        ps.setString(4, pay ? hd.getPhuongThucTT() : null);
                        ps.setString(5, trangThai);
                        ps.setInt(6, maHD);
                        if (ps.executeUpdate() == 0)
                            throw new SQLException("Hóa đơn không còn ở trạng thái chưa thanh toán.");
                    }
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM ChiTietHoaDon WHERE MaHD = ?")) {
                        ps.setInt(1, maHD);
                        ps.executeUpdate();
                    }
                }

                // 3. Lưu chi tiết (DonGia = giá tại thời điểm bán)
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO ChiTietHoaDon (MaHD, MaSP, SoLuong, DonGia) VALUES (?,?,?,?)")) {
                    for (ChiTietHoaDon ct : hd.getChiTiet()) {
                        ps.setInt(1, maHD);
                        ps.setInt(2, ct.getMaSP());
                        ps.setInt(3, ct.getSoLuong());
                        ps.setBigDecimal(4, ct.getDonGia());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // 4. Cập nhật trạng thái bàn
                if (hd.getMaBan() != null) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE Ban SET TrangThai = ? WHERE MaBan = ?")) {
                        ps.setString(1, pay ? Ban.TRONG : Ban.DANG_SU_DUNG);
                        ps.setInt(2, hd.getMaBan());
                        ps.executeUpdate();
                    }
                }

                c.commit();
                return maHD;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static void setNullableInt(PreparedStatement ps, int idx, Integer v) throws SQLException {
        if (v == null) ps.setNull(idx, Types.INTEGER); else ps.setInt(idx, v);
    }

    /** Hóa đơn chưa thanh toán của một bàn (kèm chi tiết), null nếu không có. */
    public HoaDon getOpenByBan(int maBan) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     BASE + "WHERE hd.MaBan = ? AND hd.TrangThai = N'Chưa thanh toán' ORDER BY hd.MaHD DESC")) {
            ps.setInt(1, maBan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                HoaDon h = map(rs);
                h.setChiTiet(getDetails(h.getMaHD()));
                return h;
            }
        }
    }

    public List<ChiTietHoaDon> getDetails(int maHD) throws SQLException {
        String sql = "SELECT ct.MaHD, ct.MaSP, sp.TenSP, ct.SoLuong, ct.DonGia " +
                     "FROM ChiTietHoaDon ct JOIN SanPham sp ON sp.MaSP = ct.MaSP WHERE ct.MaHD = ? ORDER BY sp.TenSP";
        List<ChiTietHoaDon> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, maHD);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietHoaDon ct = new ChiTietHoaDon();
                    ct.setMaHD(rs.getInt("MaHD"));
                    ct.setMaSP(rs.getInt("MaSP"));
                    ct.setTenSP(rs.getString("TenSP"));
                    ct.setSoLuong(rs.getInt("SoLuong"));
                    ct.setDonGia(rs.getBigDecimal("DonGia"));
                    list.add(ct);
                }
            }
        }
        return list;
    }

    public HoaDon getById(int maHD) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE hd.MaHD = ?")) {
            ps.setInt(1, maHD);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                HoaDon h = map(rs);
                h.setChiTiet(getDetails(maHD));
                return h;
            }
        }
    }

    /** Tìm hóa đơn theo mã / tên khách / tên nhân viên và khoảng ngày (from, to có thể null). */
    public List<HoaDon> search(String keyword, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE +
            "WHERE (CAST(hd.MaHD AS VARCHAR(10)) = ? OR kh.HoTen LIKE ? OR nv.HoTen LIKE ?) ");
        if (from != null) sql.append("AND hd.NgayLap >= ? ");
        if (to != null) sql.append("AND hd.NgayLap < DATEADD(DAY, 1, CAST(? AS DATETIME)) ");
        sql.append("ORDER BY hd.MaHD DESC");

        List<HoaDon> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            String kw = keyword == null ? "" : keyword.trim();
            int i = 1;
            ps.setString(i++, kw);
            ps.setString(i++, "%" + kw + "%");
            ps.setString(i++, "%" + kw + "%");
            if (from != null) ps.setDate(i++, Date.valueOf(from));
            if (to != null) ps.setDate(i++, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** Lịch sử mua hàng của một khách. */
    public List<HoaDon> getByKhachHang(int maKH) throws SQLException {
        List<HoaDon> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + "WHERE hd.MaKH = ? ORDER BY hd.MaHD DESC")) {
            ps.setInt(1, maKH);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** Chuyển hóa đơn đang mở sang bàn trống khác (một transaction). */
    public void changeTable(int maHD, int newBan) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                Integer oldBan = null;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT MaBan FROM HoaDon WHERE MaHD = ? AND TrangThai = N'Chưa thanh toán'")) {
                    ps.setInt(1, maHD);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Không tìm thấy hóa đơn đang mở.");
                        int v = rs.getInt(1);
                        oldBan = rs.wasNull() ? null : v;
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT TrangThai FROM Ban WITH (UPDLOCK, ROWLOCK) WHERE MaBan = ?")) {
                    ps.setInt(1, newBan);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !Ban.TRONG.equals(rs.getString(1)))
                            throw new SQLException("Bàn mới phải đang ở trạng thái Trống.");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE HoaDon SET MaBan = ? WHERE MaHD = ?")) {
                    ps.setInt(1, newBan);
                    ps.setInt(2, maHD);
                    ps.executeUpdate();
                }
                setBanStatus(c, newBan, Ban.DANG_SU_DUNG);
                if (oldBan != null) setBanStatus(c, oldBan, Ban.TRONG);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Hủy hóa đơn chưa thanh toán và trả bàn về Trống. */
    public void cancelOpen(int maHD) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                Integer maBan = null;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT MaBan FROM HoaDon WHERE MaHD = ? AND TrangThai = N'Chưa thanh toán'")) {
                    ps.setInt(1, maHD);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Không tìm thấy hóa đơn đang mở.");
                        int v = rs.getInt(1);
                        maBan = rs.wasNull() ? null : v;
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM HoaDon WHERE MaHD = ?")) {
                    ps.setInt(1, maHD); // ChiTietHoaDon xóa theo ON DELETE CASCADE
                    ps.executeUpdate();
                }
                if (maBan != null) setBanStatus(c, maBan, Ban.TRONG);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private void setBanStatus(Connection c, int maBan, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Ban SET TrangThai = ? WHERE MaBan = ?")) {
            ps.setString(1, status);
            ps.setInt(2, maBan);
            ps.executeUpdate();
        }
    }
}
