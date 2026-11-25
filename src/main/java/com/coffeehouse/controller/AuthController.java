package com.coffeehouse.controller;

import com.coffeehouse.dao.TaiKhoanDAO;
import com.coffeehouse.model.TaiKhoan;
import com.coffeehouse.utils.Session;
import com.coffeehouse.utils.Validator;

import java.sql.SQLException;

/** Xử lý đăng nhập / đăng xuất / phân quyền. */
public class AuthController {
    private final TaiKhoanDAO dao = new TaiKhoanDAO();

    /** @return null nếu đăng nhập thành công, ngược lại là thông báo lỗi. */
    public String login(String user, String password) {
        if (Validator.isBlank(user) || Validator.isBlank(password)) {
            return "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.";
        }
        try {
            TaiKhoan tk = dao.login(user.trim(), password);
            if (tk == null) {
                return "Sai tên đăng nhập hoặc mật khẩu, hoặc tài khoản đã bị khóa.";
            }
            Session.login(tk);
            return null;
        } catch (SQLException e) {
            return "Không kết nối được cơ sở dữ liệu: " + e.getMessage();
        }
    }

    public void logout() {
        Session.logout();
    }
}
