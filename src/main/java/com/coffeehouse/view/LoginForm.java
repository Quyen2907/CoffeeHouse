package com.coffeehouse.view;

import com.coffeehouse.controller.AuthController;
import com.coffeehouse.database.DBConnection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Màn hình đăng nhập. */
public class LoginForm extends JFrame {
    private final AuthController auth = new AuthController();
    private final JTextField tfUser = new JTextField();
    private final JPasswordField pfPass = new JPasswordField();
    private final JLabel lbMsg = new JLabel(" ");

    public LoginForm() {
        super("Coffee House Management - Đăng nhập");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 460);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new GridLayout(1, 2));

        JPanel brand = new JPanel(new GridBagLayout());
        brand.setBackground(UIHelper.PRIMARY);
        JLabel name = new JLabel("<html><div style='text-align:center'>COFFEE HOUSE<br><span style='font-size:13px;font-weight:normal'>Quản lý quán cà phê &amp; trà sữa</span></div></html>");
        name.setFont(new Font("Segoe UI", Font.BOLD, 28));
        name.setForeground(Color.WHITE);
        brand.add(name);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(30, 40, 30, 40));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; g.insets = new Insets(6, 0, 6, 0);

        JLabel title = UIHelper.title("Đăng nhập");
        g.gridy = 0; form.add(title, g);
        JLabel l1 = new JLabel("Tên đăng nhập");
        g.gridy = 1; form.add(l1, g);
        tfUser.setFont(UIHelper.FONT);
        tfUser.setPreferredSize(new Dimension(240, 36));
        g.gridy = 2; form.add(tfUser, g);
        JLabel l2 = new JLabel("Mật khẩu");
        g.gridy = 3; form.add(l2, g);
        pfPass.setFont(UIHelper.FONT);
        pfPass.setPreferredSize(new Dimension(240, 36));
        g.gridy = 4; form.add(pfPass, g);
        lbMsg.setForeground(UIHelper.DANGER);
        g.gridy = 5; form.add(lbMsg, g);
        JButton btn = UIHelper.button("Đăng nhập", UIHelper.PRIMARY);
        g.gridy = 6; form.add(btn, g);

        root.add(brand);
        root.add(form);
        setContentPane(root);
        getRootPane().setDefaultButton(btn);

        btn.addActionListener(e -> doLogin());
        pfPass.addActionListener(e -> doLogin());
        tfUser.addActionListener(e -> pfPass.requestFocusInWindow());
    }

    private void doLogin() {
        lbMsg.setText(" ");
        String err = auth.login(tfUser.getText(), new String(pfPass.getPassword()));
        if (err != null) {
            lbMsg.setText("<html>" + err.replace("<", "&lt;") + "</html>");
            pfPass.setText("");
            return;
        }
        MainForm main = new MainForm();
        main.setVisible(true);
        dispose();
    }

    /** Kiểm tra kết nối trước khi hiển thị; nếu lỗi thì báo cho người dùng cách sửa db.properties. */
    public void showAfterConnectionCheck() {
        String err = DBConnection.testConnection();
        setVisible(true);
        if (err != null) {
            UIHelper.error(this, "Không kết nối được SQL Server.\n\n" + err
                    + "\n\nHãy kiểm tra file db.properties (xem README.md, mục Cấu hình kết nối) và chắc chắn SQL Server đang chạy.");
        }
    }
}
