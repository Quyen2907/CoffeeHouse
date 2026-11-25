package com.coffeehouse.view;

import com.coffeehouse.dao.NhanVienDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.NhanVien;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Quản lý nhân viên (chỉ Admin): thêm, sửa, ngừng hoạt động / cho làm lại, tìm kiếm. */
public class EmployeeForm extends JPanel implements Refreshable {
    private final NhanVienDAO dao = new NhanVienDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Họ tên", "Số điện thoại", "Địa chỉ", "Chức vụ", "Ngày vào làm", "Trạng thái");
    private final JTable table = UIHelper.table(model);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfTen = new JTextField();
    private final JTextField tfSdt = new JTextField();
    private final JTextField tfDiaChi = new JTextField();
    private final JComboBox<String> cbChucVu = new JComboBox<>(new String[]{"Quản lý", "Thu ngân", "Pha chế", "Phục vụ", "Nhân viên"});
    private final JTextField tfNgay = new JTextField();
    private List<NhanVien> current = List.of();

    public EmployeeForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý nhân viên");
        add(page);

        JButton btnSearch = UIHelper.button("Tìm", UIHelper.PRIMARY);
        JButton btnReset = UIHelper.button("Làm mới", UIHelper.GRAY);
        btnSearch.addActionListener(e -> load());
        tfSearch.addActionListener(e -> load());
        btnReset.addActionListener(e -> { tfSearch.setText(""); clearForm(); load(); });
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(UIHelper.searchBar(tfSearch, btnSearch, btnReset), BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        UIHelper.setWidths(table, 40, 150, 100, 160, 80, 90, 100);

        JPanel form = UIHelper.formPanel("Thông tin nhân viên");
        form.setPreferredSize(new Dimension(350, 0));
        tfMa.setEditable(false);
        cbChucVu.setEditable(true);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Họ tên:", tfTen);
        UIHelper.addRow(form, 2, "Số điện thoại:", tfSdt);
        UIHelper.addRow(form, 3, "Địa chỉ:", tfDiaChi);
        UIHelper.addRow(form, 4, "Chức vụ:", cbChucVu);
        UIHelper.addRow(form, 5, "Ngày vào làm:", tfNgay);
        JLabel hint = new JLabel("Định dạng ngày: dd/MM/yyyy");
        hint.setFont(UIHelper.FONT.deriveFont(12f));
        hint.setForeground(UIHelper.GRAY);
        GridBagConstraints h = new GridBagConstraints();
        h.gridx = 1; h.gridy = 6; h.anchor = GridBagConstraints.WEST;
        form.add(hint, h);

        JPanel btns = new JPanel(new GridLayout(2, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton toggle = UIHelper.button("Ngừng / Làm lại", UIHelper.DANGER);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(toggle); btns.add(clr);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 7; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        form.add(btns, g);
        g.gridy = 8; g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);
        page.add(form, BorderLayout.EAST);

        add.addActionListener(e -> doAdd());
        upd.addActionListener(e -> doUpdate());
        toggle.addActionListener(e -> doToggle());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        clearForm();
        load();
    }

    @Override public void refresh() { load(); }

    private void load() {
        try {
            current = dao.search(tfSearch.getText());
            model.setRowCount(0);
            for (NhanVien n : current) {
                model.addRow(new Object[]{n.getMaNV(), n.getHoTen(), n.getSoDienThoai(), n.getDiaChi(), n.getChucVu(),
                        Validator.formatDate(n.getNgayVaoLam()), n.isTrangThai() ? "Đang làm" : "Đã nghỉ"});
            }
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) return;
        NhanVien n = current.get(r);
        tfMa.setText(String.valueOf(n.getMaNV()));
        tfTen.setText(n.getHoTen());
        tfSdt.setText(n.getSoDienThoai());
        tfDiaChi.setText(n.getDiaChi() == null ? "" : n.getDiaChi());
        cbChucVu.setSelectedItem(n.getChucVu());
        tfNgay.setText(Validator.formatDate(n.getNgayVaoLam()));
    }

    private void clearForm() {
        table.clearSelection();
        tfMa.setText(""); tfTen.setText(""); tfSdt.setText(""); tfDiaChi.setText("");
        cbChucVu.setSelectedItem("Nhân viên");
        tfNgay.setText(Validator.formatDate(LocalDate.now()));
    }

    private NhanVien readForm() {
        if (Validator.isBlank(tfTen.getText())) { UIHelper.error(this, "Họ tên không được để trống."); return null; }
        if (!Validator.isPhone(tfSdt.getText().trim())) { UIHelper.error(this, "Số điện thoại phải gồm 9-11 chữ số."); return null; }
        LocalDate d = Validator.parseDate(tfNgay.getText());
        if (d == null) { UIHelper.error(this, "Ngày vào làm không hợp lệ (định dạng dd/MM/yyyy)."); return null; }
        Object cv = cbChucVu.getSelectedItem();
        if (cv == null || Validator.isBlank(cv.toString())) { UIHelper.error(this, "Chức vụ không được để trống."); return null; }
        NhanVien n = new NhanVien();
        if (!Validator.isBlank(tfMa.getText())) n.setMaNV(Integer.parseInt(tfMa.getText()));
        n.setHoTen(tfTen.getText().trim());
        n.setSoDienThoai(tfSdt.getText().trim());
        n.setDiaChi(tfDiaChi.getText().trim());
        n.setChucVu(cv.toString().trim());
        n.setNgayVaoLam(d);
        return n;
    }

    private void doAdd() {
        NhanVien n = readForm();
        if (n == null) return;
        try {
            dao.insert(n);
            UIHelper.info(this, "Thêm nhân viên thành công.");
            clearForm(); load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doUpdate() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một nhân viên trong bảng để sửa."); return; }
        NhanVien n = readForm();
        if (n == null) return;
        int r = table.getSelectedRow();
        n.setTrangThai(r >= 0 && r < current.size() ? current.get(r).isTrangThai() : true);
        try {
            dao.update(n);
            UIHelper.info(this, "Cập nhật nhân viên thành công.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doToggle() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một nhân viên trong bảng."); return; }
        NhanVien n = current.get(r);
        boolean newState = !n.isTrangThai();
        String msg = newState ? "Cho nhân viên \"" + n.getHoTen() + "\" làm việc lại?"
                : "Ngừng hoạt động nhân viên \"" + n.getHoTen() + "\"?\nTài khoản đăng nhập của nhân viên này cũng sẽ bị khóa.";
        if (!UIHelper.confirm(this, msg)) return;
        try {
            dao.setTrangThai(n.getMaNV(), newState);
            UIHelper.info(this, "Đã cập nhật trạng thái nhân viên.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }
}
