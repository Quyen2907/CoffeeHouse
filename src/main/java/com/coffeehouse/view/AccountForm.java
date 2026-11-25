package com.coffeehouse.view;

import com.coffeehouse.dao.NhanVienDAO;
import com.coffeehouse.dao.TaiKhoanDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.NhanVien;
import com.coffeehouse.model.TaiKhoan;
import com.coffeehouse.utils.Session;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/** Quản lý tài khoản (chỉ Admin): thêm, sửa vai trò, đổi mật khẩu, khóa / mở khóa. */
public class AccountForm extends JPanel implements Refreshable {
    private final TaiKhoanDAO dao = new TaiKhoanDAO();
    private final NhanVienDAO nvDao = new NhanVienDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Tên đăng nhập", "Nhân viên", "Vai trò", "Trạng thái");
    private final JTable table = UIHelper.table(model);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfUser = new JTextField();
    private final JPasswordField pfPass = new JPasswordField();
    private final JComboBox<NhanVien> cbNhanVien = new JComboBox<>();
    private final JComboBox<String> cbVaiTro = new JComboBox<>(new String[]{"Nhân viên", "Admin"});
    private List<TaiKhoan> current = List.of();

    public AccountForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý tài khoản");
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

        JPanel form = UIHelper.formPanel("Thông tin tài khoản");
        form.setPreferredSize(new Dimension(350, 0));
        tfMa.setEditable(false);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Tên đăng nhập:", tfUser);
        UIHelper.addRow(form, 2, "Mật khẩu:", pfPass);
        UIHelper.addRow(form, 3, "Nhân viên:", cbNhanVien);
        UIHelper.addRow(form, 4, "Vai trò:", cbVaiTro);
        JLabel hint = new JLabel("<html>Khi sửa: để trống mật khẩu nếu không đổi.</html>");
        hint.setFont(UIHelper.FONT.deriveFont(12f));
        hint.setForeground(UIHelper.GRAY);
        GridBagConstraints h = new GridBagConstraints();
        h.gridx = 1; h.gridy = 5; h.anchor = GridBagConstraints.WEST;
        form.add(hint, h);
        JPanel btns = new JPanel(new GridLayout(2, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton lock = UIHelper.button("Khóa / Mở", UIHelper.DANGER);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(lock); btns.add(clr);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 6; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        form.add(btns, g);
        g.gridy = 7; g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);
        page.add(form, BorderLayout.EAST);

        add.addActionListener(e -> doAdd());
        upd.addActionListener(e -> doUpdate());
        lock.addActionListener(e -> doLock());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        refresh();
    }

    @Override public void refresh() {
        try {
            cbNhanVien.removeAllItems();
            for (NhanVien n : nvDao.getActive()) cbNhanVien.addItem(n);
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
        load();
    }

    private void load() {
        try {
            current = dao.search(tfSearch.getText());
            model.setRowCount(0);
            for (TaiKhoan t : current)
                model.addRow(new Object[]{t.getMaTK(), t.getTenDangNhap(), t.getHoTenNV(), t.getVaiTro(),
                        t.isTrangThai() ? "Hoạt động" : "Đã khóa"});
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) return;
        TaiKhoan t = current.get(r);
        tfMa.setText(String.valueOf(t.getMaTK()));
        tfUser.setText(t.getTenDangNhap());
        pfPass.setText("");
        cbVaiTro.setSelectedItem(t.getVaiTro());
        boolean found = false;
        for (int i = 0; i < cbNhanVien.getItemCount(); i++) {
            if (cbNhanVien.getItemAt(i).getMaNV() == t.getMaNV()) { cbNhanVien.setSelectedIndex(i); found = true; break; }
        }
        if (!found) cbNhanVien.setSelectedItem(null);
    }

    private void clearForm() {
        table.clearSelection();
        tfMa.setText(""); tfUser.setText(""); pfPass.setText("");
        cbVaiTro.setSelectedItem("Nhân viên");
        if (cbNhanVien.getItemCount() > 0) cbNhanVien.setSelectedIndex(0);
    }

    private TaiKhoan readForm(boolean passwordRequired) {
        String user = tfUser.getText().trim();
        if (user.length() < 3 || !user.matches("[A-Za-z0-9_.]+")) {
            UIHelper.error(this, "Tên đăng nhập gồm ít nhất 3 ký tự chữ không dấu, số, dấu _ hoặc dấu chấm.");
            return null;
        }
        String pw = new String(pfPass.getPassword());
        if ((passwordRequired || !pw.isEmpty()) && pw.length() < 6) {
            UIHelper.error(this, "Mật khẩu phải có ít nhất 6 ký tự.");
            return null;
        }
        NhanVien nv = (NhanVien) cbNhanVien.getSelectedItem();
        if (nv == null) { UIHelper.error(this, "Hãy chọn nhân viên (đang làm việc) cho tài khoản."); return null; }
        TaiKhoan t = new TaiKhoan();
        if (!Validator.isBlank(tfMa.getText())) t.setMaTK(Integer.parseInt(tfMa.getText()));
        t.setTenDangNhap(user);
        t.setVaiTro((String) cbVaiTro.getSelectedItem());
        t.setMaNV(nv.getMaNV());
        return t;
    }

    private void doAdd() {
        TaiKhoan t = readForm(true);
        if (t == null) return;
        try {
            dao.insert(t, new String(pfPass.getPassword()));
            UIHelper.info(this, "Thêm tài khoản thành công.");
            clearForm(); load();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 2627 || ex.getErrorCode() == 2601)
                UIHelper.error(this, "Tên đăng nhập đã tồn tại hoặc nhân viên này đã có tài khoản.");
            else UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void doUpdate() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một tài khoản trong bảng để sửa."); return; }
        TaiKhoan t = readForm(false);
        if (t == null) return;
        TaiKhoan old = current.get(r);
        t.setTrangThai(old.isTrangThai());
        try {
            // Không cho hạ quyền Admin hoạt động cuối cùng
            if ("Admin".equals(old.getVaiTro()) && old.isTrangThai() && !"Admin".equals(t.getVaiTro())
                    && dao.countActiveAdmins() <= 1) {
                UIHelper.error(this, "Đây là tài khoản Admin hoạt động cuối cùng, không thể hạ quyền.");
                return;
            }
            dao.update(t, new String(pfPass.getPassword()));
            UIHelper.info(this, "Cập nhật tài khoản thành công.");
            pfPass.setText("");
            load();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 2627 || ex.getErrorCode() == 2601)
                UIHelper.error(this, "Tên đăng nhập đã tồn tại hoặc nhân viên này đã có tài khoản.");
            else UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void doLock() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một tài khoản trong bảng."); return; }
        TaiKhoan t = current.get(r);
        if (t.getMaTK() == Session.getCurrent().getMaTK()) {
            UIHelper.error(this, "Không thể tự khóa tài khoản đang đăng nhập.");
            return;
        }
        try {
            if (t.isTrangThai() && "Admin".equals(t.getVaiTro()) && dao.countActiveAdmins() <= 1) {
                UIHelper.error(this, "Đây là Admin hoạt động cuối cùng, không thể khóa.");
                return;
            }
            dao.setTrangThai(t.getMaTK(), !t.isTrangThai());
            UIHelper.info(this, t.isTrangThai() ? "Đã khóa tài khoản." : "Đã mở khóa tài khoản.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }
}
