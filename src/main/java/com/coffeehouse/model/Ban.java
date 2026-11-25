package com.coffeehouse.model;

public class Ban {
    public static final String TRONG = "Trống";
    public static final String DANG_SU_DUNG = "Đang sử dụng";
    public static final String DA_DAT = "Đã đặt";

    private int maBan;
    private String tenBan, trangThai = TRONG;

    public int getMaBan() { return maBan; }
    public void setMaBan(int v) { maBan = v; }
    public String getTenBan() { return tenBan; }
    public void setTenBan(String v) { tenBan = v; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String v) { trangThai = v; }

    @Override public String toString() { return tenBan + " (" + trangThai + ")"; }
}
