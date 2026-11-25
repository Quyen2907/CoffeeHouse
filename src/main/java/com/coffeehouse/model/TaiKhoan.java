package com.coffeehouse.model;

public class TaiKhoan {
    private int maTK, maNV;
    private String tenDangNhap, matKhau, vaiTro, hoTenNV;
    private boolean trangThai = true;

    public int getMaTK() { return maTK; }
    public void setMaTK(int v) { maTK = v; }
    public int getMaNV() { return maNV; }
    public void setMaNV(int v) { maNV = v; }
    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String v) { tenDangNhap = v; }
    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String v) { matKhau = v; }
    public String getVaiTro() { return vaiTro; }
    public void setVaiTro(String v) { vaiTro = v; }
    public String getHoTenNV() { return hoTenNV; }
    public void setHoTenNV(String v) { hoTenNV = v; }
    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean v) { trangThai = v; }
}
