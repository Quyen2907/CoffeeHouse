package com.coffeehouse.utils;

import com.coffeehouse.model.TaiKhoan;

/** Lưu thông tin người dùng đang đăng nhập. */
public final class Session {
    private static TaiKhoan current;

    private Session() {}

    public static void login(TaiKhoan tk) { current = tk; }
    public static void logout() { current = null; }
    public static TaiKhoan getCurrent() { return current; }
    public static boolean isAdmin() { return current != null && "Admin".equals(current.getVaiTro()); }
}
