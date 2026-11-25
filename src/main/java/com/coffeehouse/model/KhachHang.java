package com.coffeehouse.model;

public class KhachHang {
    private int maKH;
    private String hoTen, soDienThoai, diaChi;

    public int getMaKH() { return maKH; }
    public void setMaKH(int v) { maKH = v; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String v) { hoTen = v; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String v) { soDienThoai = v; }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String v) { diaChi = v; }

    @Override public String toString() { return hoTen + " - " + soDienThoai; }
}
