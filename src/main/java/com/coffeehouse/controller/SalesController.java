package com.coffeehouse.controller;

import com.coffeehouse.dao.HoaDonDAO;
import com.coffeehouse.model.Ban;
import com.coffeehouse.model.ChiTietHoaDon;
import com.coffeehouse.model.HoaDon;
import com.coffeehouse.model.SanPham;
import com.coffeehouse.utils.Session;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Nghiệp vụ bán hàng: giỏ hàng, tính tiền, lưu đơn / thanh toán. */
public class SalesController {
    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final Map<Integer, ChiTietHoaDon> cart = new LinkedHashMap<>();

    private Ban ban;               // bàn đang chọn (null = mua mang đi)
    private Integer maKH;          // khách hàng (null = khách vãng lai)
    private int maHD;              // > 0 nếu đang chỉnh một đơn đã lưu
    private BigDecimal giamGia = BigDecimal.ZERO;

    public List<ChiTietHoaDon> getItems() { return new ArrayList<>(cart.values()); }
    public Ban getBan() { return ban; }
    public Integer getMaKH() { return maKH; }
    public void setMaKH(Integer v) { maKH = v; }
    public int getMaHD() { return maHD; }
    public BigDecimal getGiamGia() { return giamGia; }
    public boolean isEmpty() { return cart.isEmpty(); }

    /** Đổi bàn đang chọn; nếu bàn có đơn đang mở thì nạp lại vào giỏ. @return đơn đã nạp hoặc null */
    public HoaDon selectBan(Ban b) throws SQLException {
        clear();
        ban = b;
        if (b == null || !Ban.DANG_SU_DUNG.equals(b.getTrangThai())) return null;
        HoaDon open = hoaDonDAO.getOpenByBan(b.getMaBan());
        if (open != null) {
            maHD = open.getMaHD();
            maKH = open.getMaKH();
            giamGia = open.getGiamGia();
            for (ChiTietHoaDon ct : open.getChiTiet()) cart.put(ct.getMaSP(), ct);
        }
        return open;
    }

    /** Thêm sản phẩm; nếu đã có thì cộng dồn số lượng (khớp khóa chính kép của ChiTietHoaDon). */
    public void addItem(SanPham sp, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        ChiTietHoaDon ct = cart.get(sp.getMaSP());
        if (ct == null) {
            ct = new ChiTietHoaDon();
            ct.setMaSP(sp.getMaSP());
            ct.setTenSP(sp.getTenSP());
            ct.setDonGia(sp.getGiaBan());
            ct.setSoLuong(qty);
            cart.put(sp.getMaSP(), ct);
        } else {
            ct.setSoLuong(ct.getSoLuong() + qty);
        }
    }

    /** Tăng/giảm số lượng; về 0 thì xóa dòng. */
    public void changeQuantity(int maSP, int delta) {
        ChiTietHoaDon ct = cart.get(maSP);
        if (ct == null) return;
        int n = ct.getSoLuong() + delta;
        if (n <= 0) cart.remove(maSP); else ct.setSoLuong(n);
    }

    public void removeItem(int maSP) { cart.remove(maSP); }

    public void clear() {
        cart.clear();
        maHD = 0;
        maKH = null;
        giamGia = BigDecimal.ZERO;
    }

    /** @throws IllegalArgumentException nếu ngoài 0..100 */
    public void setGiamGia(BigDecimal v) {
        if (v == null || v.signum() < 0 || v.compareTo(BigDecimal.valueOf(100)) > 0)
            throw new IllegalArgumentException("Giảm giá phải nằm trong khoảng 0 - 100 (%).");
        giamGia = v;
    }

    public BigDecimal getTongHang() {
        BigDecimal s = BigDecimal.ZERO;
        for (ChiTietHoaDon ct : cart.values()) s = s.add(ct.getThanhTien());
        return s;
    }

    public BigDecimal getTongThanhToan() {
        return HoaDonDAO.tinhTongTien(getTongHang(), giamGia);
    }

    private HoaDon build(String phuongThuc) {
        HoaDon hd = new HoaDon();
        hd.setMaHD(maHD);
        hd.setMaNV(Session.getCurrent().getMaNV());
        hd.setMaKH(maKH);
        hd.setMaBan(ban == null ? null : ban.getMaBan());
        hd.setGiamGia(giamGia);
        hd.setPhuongThucTT(phuongThuc);
        hd.setChiTiet(getItems());
        return hd;
    }

    /** Lưu đơn tạm (chỉ dùng khi có chọn bàn): bàn chuyển sang Đang sử dụng. */
    public int saveOrder() throws SQLException {
        if (ban == null) throw new SQLException("Chỉ lưu đơn tạm khi đã chọn bàn. Đơn mang đi hãy thanh toán ngay.");
        int id = hoaDonDAO.saveOrder(build(null), false);
        maHD = id;
        return id;
    }

    /** Thanh toán: lưu hóa đơn + chi tiết + trả bàn trong một transaction. @return mã hóa đơn */
    public int checkout(String phuongThuc) throws SQLException {
        return hoaDonDAO.saveOrder(build(phuongThuc), true);
    }

    /** Hủy đơn đã lưu (nếu có). */
    public void cancelOrder() throws SQLException {
        if (maHD > 0) hoaDonDAO.cancelOpen(maHD);
        clear();
    }
}
