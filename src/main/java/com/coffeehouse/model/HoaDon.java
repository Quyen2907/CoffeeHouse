package com.coffeehouse.model;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class HoaDon {
    public static final String CHUA_THANH_TOAN = "Chưa thanh toán";
    public static final String DA_THANH_TOAN = "Đã thanh toán";

    private int maHD, maNV;
    private Integer maKH, maBan;
    private String tenNV, tenKH, tenBan, phuongThucTT, trangThai = CHUA_THANH_TOAN;
    private Timestamp ngayLap;
    private BigDecimal giamGia = BigDecimal.ZERO, tongTien = BigDecimal.ZERO;
    private List<ChiTietHoaDon> chiTiet = new ArrayList<>();

    public int getMaHD() { return maHD; }
    public void setMaHD(int v) { maHD = v; }
    public int getMaNV() { return maNV; }
    public void setMaNV(int v) { maNV = v; }
    public Integer getMaKH() { return maKH; }
    public void setMaKH(Integer v) { maKH = v; }
    public Integer getMaBan() { return maBan; }
    public void setMaBan(Integer v) { maBan = v; }
    public String getTenNV() { return tenNV; }
    public void setTenNV(String v) { tenNV = v; }
    public String getTenKH() { return tenKH; }
    public void setTenKH(String v) { tenKH = v; }
    public String getTenBan() { return tenBan; }
    public void setTenBan(String v) { tenBan = v; }
    public String getPhuongThucTT() { return phuongThucTT; }
    public void setPhuongThucTT(String v) { phuongThucTT = v; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String v) { trangThai = v; }
    public Timestamp getNgayLap() { return ngayLap; }
    public void setNgayLap(Timestamp v) { ngayLap = v; }
    public BigDecimal getGiamGia() { return giamGia; }
    public void setGiamGia(BigDecimal v) { giamGia = v; }
    public BigDecimal getTongTien() { return tongTien; }
    public void setTongTien(BigDecimal v) { tongTien = v; }
    public List<ChiTietHoaDon> getChiTiet() { return chiTiet; }
    public void setChiTiet(List<ChiTietHoaDon> v) { chiTiet = v; }

    /** Tổng tiền hàng trước giảm giá. */
    public BigDecimal getTongHang() {
        BigDecimal s = BigDecimal.ZERO;
        for (ChiTietHoaDon c : chiTiet) s = s.add(c.getThanhTien());
        return s;
    }
}
