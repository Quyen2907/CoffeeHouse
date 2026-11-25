package com.coffeehouse.main;

import com.coffeehouse.view.LoginForm;
import com.coffeehouse.view.UIHelper;

import javax.swing.SwingUtilities;

/** Điểm khởi chạy chương trình. */
public class Main {
    public static void main(String[] args) {
        UIHelper.installLookAndFeel();
        SwingUtilities.invokeLater(() -> new LoginForm().showAfterConnectionCheck());
    }
}
