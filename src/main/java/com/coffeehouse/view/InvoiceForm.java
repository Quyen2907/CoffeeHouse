package com.coffeehouse.view;

import com.coffeehouse.dao.HoaDonDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.ChiTietHoaDon;
import com.coffeehouse.model.HoaDon;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.List;

/** Quản lý hóa đơn: danh sách, tìm theo mã/khách/nhân viên và khoảng ngày, xem chi tiết, in hóa đơn. */
public class InvoiceForm extends JPanel implements Refreshable {
    private final HoaDonDAO dao = new HoaDonDAO();
    private final DefaultTableModel model = UIHelper.model("Mã HD", "Ngày lập", "Nhân viên", "Khách hàng", "Bàn",
            "Giảm giá", "Tổng tiền", "Thanh toán", "Trạng thái");
    private final JTable table = UIHelper.table(model);
    private final DefaultTableModel detailModel = UIHelper.model("Đồ uống", "Số lượng", "Đơn giá", "Thành tiền");
    private final JTable detailTable = UIHelper.table(detailModel);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfFrom = new JTextField(9);
    private final JTextField tfTo = new JTextField(9);
    private final JLabel lbCount = new JLabel(" ");
    private List<HoaDon> current = List.of();

    public InvoiceForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý hóa đơn");
        add(page);

        JButton btnSearch = UIHelper.button("Tìm", UIHelper.PRIMARY);
        JButton btnReset = UIHelper.button("Làm mới", UIHelper.GRAY);
        JButton btnView = UIHelper.button("Xem / In hóa đơn", UIHelper.INFO);
        btnSearch.addActionListener(e -> load());
        tfSearch.addActionListener(e -> load());
        btnReset.addActionListener(e -> { tfSearch.setText(""); tfFrom.setText(""); tfTo.setText(""); load(); });
        btnView.addActionListener(e -> viewSelected());

        JPanel bar = UIHelper.searchBar(tfSearch, btnSearch, btnReset);
        tfFrom.setFont(UIHelper.FONT);
        tfTo.setFont(UIHelper.FONT);
        bar.add(new JLabel("Từ ngày:"));
        bar.add(tfFrom);
        bar.add(new JLabel("đến:"));
        bar.add(tfTo);
        bar.add(new JLabel("(dd/MM/yyyy)"));
        bar.add(btnView);

        JScrollPane sp2 = new JScrollPane(detailTable);
        sp2.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(UIHelper.ACCENT),
                "Chi tiết hóa đơn đang chọn", javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP, UIHelper.FONT_BOLD, UIHelper.PRIMARY_DARK));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), sp2);
        split.setResizeWeight(0.6);
        split.setBorder(null);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(bar, BorderLayout.NORTH);
        center.add(split, BorderLayout.CENTER);
        lbCount.setFont(UIHelper.FONT_BOLD);
        center.add(lbCount, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);

        UIHelper.alignRight(table, 5, 6);
        UIHelper.alignRight(detailTable, 1, 2, 3);
        UIHelper.setWidths(table, 50, 120, 130, 130, 70, 70, 100, 100, 110);

        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showDetails(); });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) viewSelected(); }
        });
        load();
    }

    @Override public void refresh() { load(); }

    private void load() {
        LocalDate from = null, to = null;
        if (!Validator.isBlank(tfFrom.getText())) {
            from = Validator.parseDate(tfFrom.getText());
            if (from == null) { UIHelper.error(this, "Ngày bắt đầu không hợp lệ (dd/MM/yyyy)."); return; }
        }
        if (!Validator.isBlank(tfTo.getText())) {
            to = Validator.parseDate(tfTo.getText());
            if (to == null) { UIHelper.error(this, "Ngày kết thúc không hợp lệ (dd/MM/yyyy)."); return; }
        }
        if (from != null && to != null && from.isAfter(to)) { UIHelper.error(this, "Ngày bắt đầu phải trước ngày kết thúc."); return; }
        try {
            current = dao.search(tfSearch.getText(), from, to);
            SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            model.setRowCount(0);
            java.math.BigDecimal sum = java.math.BigDecimal.ZERO;
            for (HoaDon h : current) {
                model.addRow(new Object[]{h.getMaHD(), f.format(h.getNgayLap()), h.getTenNV(),
                        h.getTenKH() == null ? "Khách vãng lai" : h.getTenKH(),
                        h.getTenBan() == null ? "Mang đi" : h.getTenBan(),
                        h.getGiamGia().stripTrailingZeros().toPlainString() + "%", UIHelper.money(h.getTongTien()),
                        h.getPhuongThucTT() == null ? "" : h.getPhuongThucTT(), h.getTrangThai()});
                if (HoaDon.DA_THANH_TOAN.equals(h.getTrangThai())) sum = sum.add(h.getTongTien());
            }
            detailModel.setRowCount(0);
            lbCount.setText(current.size() + " hóa đơn  |  Tổng đã thanh toán: " + UIHelper.money(sum));
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void showDetails() {
        int r = table.getSelectedRow();
        detailModel.setRowCount(0);
        if (r < 0 || r >= current.size()) return;
        try {
            for (ChiTietHoaDon ct : dao.getDetails(current.get(r).getMaHD()))
                detailModel.addRow(new Object[]{ct.getTenSP(), ct.getSoLuong(), UIHelper.money(ct.getDonGia()), UIHelper.money(ct.getThanhTien())});
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void viewSelected() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một hóa đơn trong bảng."); return; }
        try {
            HoaDon hd = dao.getById(current.get(r).getMaHD());
            if (hd != null) InvoiceDialog.show(this, hd);
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }
}
