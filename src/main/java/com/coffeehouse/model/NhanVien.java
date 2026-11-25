package com.coffeehouse.model;

import java.time.LocalDate;

public class NhanVien {
    private int maNV;
    private String hoTen, soDienThoai, diaChi, chucVu;
    private LocalDate ngayVaoLam;
    private boolean trangThai = true;

    public int getMaNV() { return maNV; }
    public void setMaNV(int v) { maNV = v; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String v) { soDienThoai = v; }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String v) { diaChi = v; }
    public String getChucVu() { return chucVu; }
    public void setChucVu(String v) { chucVu = v; }
    public LocalDate getNgayVaoLam() { return ngayVaoLam; }
    public void setNgayVaoLam(LocalDate v) { ngayVaoLam = v; }
    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean v) { trangThai = v; }

    /** Hiển thị trong JComboBox. */
    @Override public String toString() { return maNV + " - " + hoTen; }
}
