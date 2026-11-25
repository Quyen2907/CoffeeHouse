package com.coffeehouse.view;

import com.coffeehouse.dao.HoaDonDAO;
import com.coffeehouse.dao.KhachHangDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.HoaDon;
import com.coffeehouse.model.KhachHang;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.List;

/** Quản lý khách hàng: thêm, sửa, xóa (nếu chưa có hóa đơn), tìm kiếm, xem lịch sử mua hàng. */
public class CustomerForm extends JPanel implements Refreshable {
    private final KhachHangDAO dao = new KhachHangDAO();
    private final HoaDonDAO hdDao = new HoaDonDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Họ tên", "Số điện thoại", "Địa chỉ");
    private final JTable table = UIHelper.table(model);
    private final DefaultTableModel histModel = UIHelper.model("Mã HD", "Ngày lập", "Bàn", "Tổng tiền", "Thanh toán", "Trạng thái");
    private final JTable histTable = UIHelper.table(histModel);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfTen = new JTextField();
    private final JTextField tfSdt = new JTextField();
    private final JTextField tfDiaChi = new JTextField();
    private List<KhachHang> current = List.of();

    public CustomerForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý khách hàng");
        add(page);

        JButton btnSearch = UIHelper.button("Tìm", UIHelper.PRIMARY);
        JButton btnReset = UIHelper.button("Làm mới", UIHelper.GRAY);
        btnSearch.addActionListener(e -> load());
        tfSearch.addActionListener(e -> load());
        btnReset.addActionListener(e -> { tfSearch.setText(""); clearForm(); load(); });

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(UIHelper.searchBar(tfSearch, btnSearch, btnReset), BorderLayout.NORTH);
        JScrollPane sp1 = new JScrollPane(table);
        JScrollPane sp2 = new JScrollPane(histTable);
        sp2.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(UIHelper.ACCENT),
                "Lịch sử mua hàng của khách đang chọn", javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP, UIHelper.FONT_BOLD, UIHelper.PRIMARY_DARK));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, sp1, sp2);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        center.add(split, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        UIHelper.alignRight(histTable, 3);

        JPanel form = UIHelper.formPanel("Thông tin khách hàng");
        form.setPreferredSize(new Dimension(340, 0));
        tfMa.setEditable(false);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Họ tên:", tfTen);
        UIHelper.addRow(form, 2, "Số điện thoại:", tfSdt);
        UIHelper.addRow(form, 3, "Địa chỉ:", tfDiaChi);
        JPanel btns = new JPanel(new GridLayout(2, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton del = UIHelper.button("Xóa", UIHelper.DANGER);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(del); btns.add(clr);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 4; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        form.add(btns, g);
        g.gridy = 5; g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);
        page.add(form, BorderLayout.EAST);

        add.addActionListener(e -> doAdd());
        upd.addActionListener(e -> doUpdate());
        del.addActionListener(e -> doDelete());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        load();
    }

    @Override public void refresh() { load(); }

    private void load() {
        try {
            current = dao.search(tfSearch.getText());
            model.setRowCount(0);
            for (KhachHang k : current) model.addRow(new Object[]{k.getMaKH(), k.getHoTen(), k.getSoDienThoai(), k.getDiaChi()});
            histModel.setRowCount(0);
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) return;
        KhachHang k = current.get(r);
        tfMa.setText(String.valueOf(k.getMaKH()));
        tfTen.setText(k.getHoTen());
        tfSdt.setText(k.getSoDienThoai());
        tfDiaChi.setText(k.getDiaChi() == null ? "" : k.getDiaChi());
        loadHistory(k.getMaKH());
    }

    private void loadHistory(int maKH) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            List<HoaDon> list = hdDao.getByKhachHang(maKH);
            histModel.setRowCount(0);
            for (HoaDon h : list) {
                histModel.addRow(new Object[]{h.getMaHD(), f.format(h.getNgayLap()),
                        h.getTenBan() == null ? "Mang đi" : h.getTenBan(), UIHelper.money(h.getTongTien()),
                        h.getPhuongThucTT() == null ? "" : h.getPhuongThucTT(), h.getTrangThai()});
            }
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void clearForm() {
        table.clearSelection();
        histModel.setRowCount(0);
        tfMa.setText(""); tfTen.setText(""); tfSdt.setText(""); tfDiaChi.setText("");
    }

    private KhachHang readForm() {
        if (Validator.isBlank(tfTen.getText())) { UIHelper.error(this, "Họ tên không được để trống."); return null; }
        if (!Validator.isPhone(tfSdt.getText().trim())) { UIHelper.error(this, "Số điện thoại phải gồm 9-11 chữ số."); return null; }
        KhachHang k = new KhachHang();
        if (!Validator.isBlank(tfMa.getText())) k.setMaKH(Integer.parseInt(tfMa.getText()));
        k.setHoTen(tfTen.getText().trim());
        k.setSoDienThoai(tfSdt.getText().trim());
        k.setDiaChi(tfDiaChi.getText().trim());
        return k;
    }

    private void doAdd() {
        KhachHang k = readForm();
        if (k == null) return;
        try {
            dao.insert(k);
            UIHelper.info(this, "Thêm khách hàng thành công.");
            clearForm(); load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doUpdate() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một khách hàng trong bảng để sửa."); return; }
        KhachHang k = readForm();
        if (k == null) return;
        try {
            dao.update(k);
            UIHelper.info(this, "Cập nhật khách hàng thành công.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doDelete() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một khách hàng trong bảng để xóa."); return; }
        if (!UIHelper.confirm(this, "Xóa khách hàng \"" + tfTen.getText() + "\"?")) return;
        try {
            dao.delete(Integer.parseInt(tfMa.getText()));
            UIHelper.info(this, "Đã xóa khách hàng.");
            clearForm(); load();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 547) UIHelper.error(this, "Khách hàng đã có hóa đơn nên không thể xóa để giữ lịch sử mua hàng.");
            else UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }
}
