package com.coffeehouse.view;

import com.coffeehouse.controller.AuthController;
import com.coffeehouse.model.TaiKhoan;
import com.coffeehouse.utils.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Khung chính: menu bên trái (theo quyền) + vùng nội dung CardLayout. */
public class MainForm extends JFrame {
    private final AuthController auth = new AuthController();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JPanel> created = new LinkedHashMap<>();
    private final Map<String, JButton> menuButtons = new LinkedHashMap<>();

    public MainForm() {
        super("Coffee House Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        TaiKhoan tk = Session.getCurrent();
        boolean admin = Session.isAdmin();

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(UIHelper.PRIMARY_DARK);
        side.setPreferredSize(new Dimension(220, 0));
        side.setBorder(new EmptyBorder(14, 0, 14, 0));

        JLabel brand = new JLabel("COFFEE HOUSE");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 20));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);
        side.add(brand);
        JLabel who = new JLabel("<html><div style='text-align:center'>" + escape(tk.getHoTenNV()) + "<br>(" + tk.getVaiTro() + ")</div></html>");
        who.setForeground(new Color(232, 213, 192));
        who.setAlignmentX(Component.CENTER_ALIGNMENT);
        side.add(Box.createVerticalStrut(6));
        side.add(who);
        side.add(Box.createVerticalStrut(16));

        // Menu: nhân viên chỉ thấy Bán hàng, Hóa đơn, Khách hàng, Bàn; Admin thấy tất cả.
        addMenu(side, "sales", "Bán hàng", SalesForm::new);
        addMenu(side, "invoice", "Hóa đơn", InvoiceForm::new);
        addMenu(side, "customer", "Khách hàng", CustomerForm::new);
        addMenu(side, "table", "Bàn", TableForm::new);
        if (admin) {
            addMenu(side, "product", "Sản phẩm", ProductForm::new);
            addMenu(side, "category", "Danh mục", CategoryForm::new);
            addMenu(side, "employee", "Nhân viên", EmployeeForm::new);
            addMenu(side, "account", "Tài khoản", AccountForm::new);
            addMenu(side, "stats", "Thống kê", StatisticsForm::new);
        }
        side.add(Box.createVerticalGlue());

        JButton logout = menuButton("Đăng xuất");
        logout.setBackground(UIHelper.DANGER);
        logout.addActionListener(e -> {
            if (UIHelper.confirm(this, "Bạn muốn đăng xuất?")) {
                auth.logout();
                dispose();
                new LoginForm().showAfterConnectionCheck();
            }
        });
        side.add(logout);

        add(side, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        show("sales");
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
    }

    private JButton menuButton(String text) {
        JButton b = new JButton(text);
        b.setFont(UIHelper.FONT_BOLD);
        b.setForeground(Color.WHITE);
        b.setBackground(UIHelper.PRIMARY_DARK);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(12, 24, 12, 12));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private final Map<String, Supplier<JPanel>> factories = new LinkedHashMap<>();

    private void addMenu(JPanel side, String key, String text, Supplier<JPanel> factory) {
        JButton b = menuButton(text);
        menuButtons.put(key, b);
        factories.put(key, factory);
        b.addActionListener(e -> show(key));
        side.add(b);
    }

    /** Hiển thị một chức năng; tạo lần đầu, các lần sau chỉ nạp lại dữ liệu. */
    private void show(String key) {
        JPanel p = created.get(key);
        if (p == null) {
            p = factories.get(key).get();
            created.put(key, p);
            content.add(p, key);
        } else if (p instanceof Refreshable) {
            ((Refreshable) p).refresh();
        }
        cards.show(content, key);
        for (Map.Entry<String, JButton> e : menuButtons.entrySet())
            e.getValue().setBackground(e.getKey().equals(key) ? UIHelper.PRIMARY : UIHelper.PRIMARY_DARK);
    }
}
