package com.coffeehouse.model;

import java.math.BigDecimal;

public class SanPham {
    private int maSP, maDM;
    private String tenSP, tenDM;
    private BigDecimal giaBan = BigDecimal.ZERO;
    private boolean trangThai = true;

    public int getMaSP() { return maSP; }
    public void setMaSP(int v) { maSP = v; }
    public int getMaDM() { return maDM; }
    public void setMaDM(int v) { maDM = v; }
    public String getTenSP() { return tenSP; }
    public void setTenSP(String v) { tenSP = v; }
    public String getTenDM() { return tenDM; }
    public void setTenDM(String v) { tenDM = v; }
    public BigDecimal getGiaBan() { return giaBan; }
    public void setGiaBan(BigDecimal v) { giaBan = v; }
    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean v) { trangThai = v; }
}
