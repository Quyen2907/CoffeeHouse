package com.coffeehouse.model;

public class DanhMuc {
    private int maDM;
    private String tenDM, moTa;

    public DanhMuc() {}
    public DanhMuc(int maDM, String tenDM) { this.maDM = maDM; this.tenDM = tenDM; }

    public int getMaDM() { return maDM; }
    public void setMaDM(int v) { maDM = v; }
    public String getTenDM() { return tenDM; }
    public void setTenDM(String v) { tenDM = v; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String v) { moTa = v; }

    @Override public String toString() { return tenDM; }
}
