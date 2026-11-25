package com.coffeehouse.model;

import java.math.BigDecimal;

public class ChiTietHoaDon {
    private int maHD, maSP, soLuong;
    private String tenSP;
    private BigDecimal donGia = BigDecimal.ZERO;

    public int getMaHD() { return maHD; }
    public void setMaHD(int v) { maHD = v; }
    public int getMaSP() { return maSP; }
    public void setMaSP(int v) { maSP = v; }
    public int getSoLuong() { return soLuong; }
    public void setSoLuong(int v) { soLuong = v; }
    public String getTenSP() { return tenSP; }
    public void setTenSP(String v) { tenSP = v; }
    public BigDecimal getDonGia() { return donGia; }
    public void setDonGia(BigDecimal v) { donGia = v; }
    public BigDecimal getThanhTien() { return donGia.multiply(BigDecimal.valueOf(soLuong)); }
}
