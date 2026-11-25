package com.coffeehouse.view;

import com.coffeehouse.model.ChiTietHoaDon;
import com.coffeehouse.model.HoaDon;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;

/** Hộp thoại hiển thị (và in) một hóa đơn. Dùng sau khi thanh toán và khi xem chi tiết ở InvoiceForm. */
public class InvoiceDialog extends JDialog {
    private static final int W = 46;

    private InvoiceDialog(Component parent, HoaDon hd) {
        super(SwingUtilities.getWindowAncestor(parent), "Hóa đơn #" + hd.getMaHD(), ModalityType.APPLICATION_MODAL);
        JTextArea area = new JTextArea(buildText(hd));
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setMargin(new Insets(12, 16, 12, 16));

        JButton print = UIHelper.button("In hóa đơn", UIHelper.INFO);
        JButton close = UIHelper.button("Đóng", UIHelper.GRAY);
        print.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
                UIHelper.error(this, "Không in được: " + ex.getMessage());
            }
        });
        close.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        south.add(print);
        south.add(close);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(new JScrollPane(area), BorderLayout.CENTER);
        getContentPane().add(south, BorderLayout.SOUTH);
        setSize(520, 560);
        setLocationRelativeTo(parent);
    }

    public static void show(Component parent, HoaDon hd) {
        new InvoiceDialog(parent, hd).setVisible(true);
    }

    private static String line(char c) { return String.valueOf(c).repeat(W) + "\n"; }

    private static String center(String s) {
        int pad = Math.max(0, (W - s.length()) / 2);
        return " ".repeat(pad) + s + "\n";
    }

    private static String lr(String left, String right) {
        int gap = Math.max(1, W - left.length() - right.length());
        return left + " ".repeat(gap) + right + "\n";
    }

    static String buildText(HoaDon hd) {
        StringBuilder sb = new StringBuilder();
        sb.append(center("COFFEE HOUSE"));
        sb.append(center("HÓA ĐƠN THANH TOÁN"));
        sb.append(line('='));
        sb.append("Mã hóa đơn : ").append(hd.getMaHD()).append('\n');
        sb.append("Ngày lập   : ").append(hd.getNgayLap() == null ? "" : new SimpleDateFormat("dd/MM/yyyy HH:mm").format(hd.getNgayLap())).append('\n');
        sb.append("Nhân viên  : ").append(hd.getTenNV() == null ? "" : hd.getTenNV()).append('\n');
        sb.append("Khách hàng : ").append(hd.getTenKH() == null ? "Khách vãng lai" : hd.getTenKH()).append('\n');
        sb.append("Bàn        : ").append(hd.getTenBan() == null ? "Mang đi" : hd.getTenBan()).append('\n');
        sb.append(line('-'));
        for (ChiTietHoaDon ct : hd.getChiTiet()) {
            sb.append(ct.getTenSP()).append('\n');
            sb.append(lr("   " + ct.getSoLuong() + " x " + UIHelper.money(ct.getDonGia()), UIHelper.money(ct.getThanhTien())));
        }
        sb.append(line('-'));
        BigDecimal tongHang = hd.getTongHang();
        sb.append(lr("Tổng tiền hàng:", UIHelper.money(tongHang)));
        sb.append(lr("Giảm giá (" + hd.getGiamGia().stripTrailingZeros().toPlainString() + "%):",
                "-" + UIHelper.money(tongHang.subtract(hd.getTongTien()))));
        sb.append(lr("THÀNH TIỀN:", UIHelper.money(hd.getTongTien())));
        sb.append("Thanh toán : ").append(hd.getPhuongThucTT() == null ? "(chưa thanh toán)" : hd.getPhuongThucTT()).append('\n');
        sb.append("Trạng thái : ").append(hd.getTrangThai()).append('\n');
        sb.append(line('='));
        sb.append(center("Cảm ơn quý khách, hẹn gặp lại!"));
        return sb.toString();
    }
}
