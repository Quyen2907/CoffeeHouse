package com.coffeehouse.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Enumeration;
import java.util.Locale;

/** Giao diện dùng chung: màu sắc, font, tạo nút, bảng, hộp thoại. */
public final class UIHelper {
    private UIHelper() {}

    public static final Color PRIMARY = new Color(111, 78, 55);
    public static final Color PRIMARY_DARK = new Color(74, 50, 35);
    public static final Color ACCENT = new Color(196, 148, 92);
    public static final Color BG = new Color(249, 245, 240);
    public static final Color WHITE = Color.WHITE;
    public static final Color SUCCESS = new Color(46, 125, 50);
    public static final Color DANGER = new Color(198, 40, 40);
    public static final Color INFO = new Color(25, 118, 210);
    public static final Color GRAY = new Color(117, 117, 117);

    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);

    private static final DecimalFormat MONEY =
            new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")));

    /** Cài giao diện Metal (đổi màu nút ổn định trên mọi hệ điều hành) và font hỗ trợ tiếng Việt. */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object k = keys.nextElement();
            if (UIManager.get(k) instanceof Font) UIManager.put(k, FONT);
        }
        UIManager.put("OptionPane.messageFont", FONT);
        UIManager.put("OptionPane.buttonFont", FONT);
    }

    public static String money(BigDecimal v) {
        return v == null ? "0 đ" : MONEY.format(v) + " đ";
    }

    public static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(FONT_BOLD);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_TITLE);
        l.setForeground(PRIMARY_DARK);
        return l;
    }

    public static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setFont(FONT);
        t.setRowHeight(28);
        t.setSelectionBackground(new Color(232, 213, 192));
        t.setSelectionForeground(Color.BLACK);
        t.setGridColor(new Color(230, 224, 218));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setFont(FONT_BOLD);
        h.setBackground(PRIMARY);
        h.setForeground(Color.WHITE);
        h.setReorderingAllowed(false);
        return t;
    }

    /** Căn phải các cột số (tiền, số lượng). */
    public static void alignRight(JTable t, int... cols) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c : cols) t.getColumnModel().getColumn(c).setCellRenderer(r);
    }

    public static void setWidths(JTable t, int... widths) {
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }

    /** Thêm một dòng "nhãn: ô nhập" vào panel dùng GridBagLayout. */
    public static void addRow(JPanel p, int row, String label, JComponent field) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = row; g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(6, 4, 6, 8);
        JLabel l = new JLabel(label);
        l.setFont(FONT);
        p.add(l, g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(6, 0, 6, 4);
        field.setFont(FONT);
        p.add(field, g);
    }

    public static JPanel formPanel(String heading) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(ACCENT), heading,
                        javax.swing.border.TitledBorder.LEFT, javax.swing.border.TitledBorder.TOP, FONT_BOLD, PRIMARY_DARK),
                new EmptyBorder(6, 8, 8, 8)));
        return p;
    }

    public static JPanel page(String heading) {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        p.add(title(heading), BorderLayout.NORTH);
        return p;
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Xác nhận", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Thanh tìm kiếm: ô nhập + nút Tìm + nút Làm mới. */
    public static JPanel searchBar(JTextField tf, JButton search, JButton reset) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        tf.setPreferredSize(new Dimension(260, 34));
        tf.setFont(FONT);
        p.add(new JLabel("Tìm kiếm:"));
        p.add(tf);
        p.add(search);
        p.add(reset);
        return p;
    }
}
