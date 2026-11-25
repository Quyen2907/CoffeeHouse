package com.coffeehouse.view;

import com.coffeehouse.dao.DanhMucDAO;
import com.coffeehouse.dao.SanPhamDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.DanhMuc;
import com.coffeehouse.model.SanPham;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Quản lý sản phẩm: thêm, sửa, ngừng kinh doanh / bán lại, xóa (nếu chưa từng bán), tìm kiếm, lọc theo danh mục. */
public class ProductForm extends JPanel implements Refreshable {
    private static final String ALL = "Tất cả danh mục";

    private final SanPhamDAO dao = new SanPhamDAO();
    private final DanhMucDAO dmDao = new DanhMucDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Tên sản phẩm", "Giá bán", "Danh mục", "Trạng thái");
    private final JTable table = UIHelper.table(model);
    private final JTextField tfSearch = new JTextField();
    private final JComboBox<Object> cbFilter = new JComboBox<>();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfTen = new JTextField();
    private final JTextField tfGia = new JTextField();
    private final JComboBox<DanhMuc> cbDanhMuc = new JComboBox<>();
    private final JCheckBox chkBan = new JCheckBox("Đang kinh doanh", true);
    private List<SanPham> current = List.of();
    private boolean loading;

    public ProductForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý sản phẩm");
        add(page);

        JButton btnSearch = UIHelper.button("Tìm", UIHelper.PRIMARY);
        JButton btnReset = UIHelper.button("Làm mới", UIHelper.GRAY);
        btnSearch.addActionListener(e -> load());
        tfSearch.addActionListener(e -> load());
        cbFilter.addActionListener(e -> { if (!loading) load(); });
        btnReset.addActionListener(e -> { tfSearch.setText(""); cbFilter.setSelectedIndex(0); clearForm(); load(); });

        JPanel top = UIHelper.searchBar(tfSearch, btnSearch, btnReset);
        cbFilter.setFont(UIHelper.FONT);
        top.add(new JLabel("Danh mục:"));
        top.add(cbFilter);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        UIHelper.alignRight(table, 2);
        UIHelper.setWidths(table, 50, 260, 100, 140, 120);

        JPanel form = UIHelper.formPanel("Thông tin sản phẩm");
        form.setPreferredSize(new Dimension(350, 0));
        tfMa.setEditable(false);
        chkBan.setOpaque(false);
        chkBan.setFont(UIHelper.FONT);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Tên sản phẩm:", tfTen);
        UIHelper.addRow(form, 2, "Giá bán (đ):", tfGia);
        UIHelper.addRow(form, 3, "Danh mục:", cbDanhMuc);
        UIHelper.addRow(form, 4, "Trạng thái:", chkBan);
        JPanel btns = new JPanel(new GridLayout(3, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton toggle = UIHelper.button("Ngừng / Bán lại", UIHelper.ACCENT);
        JButton del = UIHelper.button("Xóa", UIHelper.DANGER);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(toggle); btns.add(del); btns.add(clr);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 5; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        form.add(btns, g);
        g.gridy = 6; g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);
        page.add(form, BorderLayout.EAST);

        add.addActionListener(e -> doAdd());
        upd.addActionListener(e -> doUpdate());
        toggle.addActionListener(e -> doToggle());
        del.addActionListener(e -> doDelete());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillForm();
        });
        refresh();
    }

    @Override public void refresh() {
        loadCategories();
        load();
    }

    private void loadCategories() {
        try {
            List<DanhMuc> list = dmDao.getAll();
            loading = true;
            Object selFilter = cbFilter.getSelectedItem();
            cbFilter.removeAllItems();
            cbFilter.addItem(ALL);
            cbDanhMuc.removeAllItems();
            for (DanhMuc d : list) { cbFilter.addItem(d); cbDanhMuc.addItem(d); }
            if (selFilter != null) cbFilter.setSelectedItem(selFilter);
            if (cbFilter.getSelectedIndex() < 0) cbFilter.setSelectedIndex(0);
            loading = false;
        } catch (SQLException ex) {
            loading = false;
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void load() {
        try {
            Object f = cbFilter.getSelectedItem();
            Integer maDM = (f instanceof DanhMuc) ? ((DanhMuc) f).getMaDM() : null;
            current = dao.search(tfSearch.getText(), maDM, false);
            model.setRowCount(0);
            for (SanPham s : current) {
                model.addRow(new Object[]{s.getMaSP(), s.getTenSP(), UIHelper.money(s.getGiaBan()), s.getTenDM(),
                        s.isTrangThai() ? "Đang bán" : "Ngừng kinh doanh"});
            }
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) return;
        SanPham s = current.get(r);
        tfMa.setText(String.valueOf(s.getMaSP()));
        tfTen.setText(s.getTenSP());
        tfGia.setText(s.getGiaBan().toPlainString());
        for (int i = 0; i < cbDanhMuc.getItemCount(); i++) {
            if (cbDanhMuc.getItemAt(i).getMaDM() == s.getMaDM()) { cbDanhMuc.setSelectedIndex(i); break; }
        }
        chkBan.setSelected(s.isTrangThai());
    }

    private void clearForm() {
        table.clearSelection();
        tfMa.setText(""); tfTen.setText(""); tfGia.setText("");
        if (cbDanhMuc.getItemCount() > 0) cbDanhMuc.setSelectedIndex(0);
        chkBan.setSelected(true);
    }

    private SanPham readForm() {
        if (Validator.isBlank(tfTen.getText())) { UIHelper.error(this, "Tên sản phẩm không được để trống."); return null; }
        BigDecimal gia = Validator.parseMoney(tfGia.getText());
        if (gia == null) { UIHelper.error(this, "Giá bán phải là số nguyên không âm (ví dụ 35000)."); return null; }
        DanhMuc dm = (DanhMuc) cbDanhMuc.getSelectedItem();
        if (dm == null) { UIHelper.error(this, "Chưa có danh mục. Hãy tạo danh mục trước."); return null; }
        SanPham s = new SanPham();
        if (!Validator.isBlank(tfMa.getText())) s.setMaSP(Integer.parseInt(tfMa.getText()));
        s.setTenSP(tfTen.getText().trim());
        s.setGiaBan(gia);
        s.setMaDM(dm.getMaDM());
        s.setTrangThai(chkBan.isSelected());
        return s;
    }

    private void doAdd() {
        SanPham s = readForm();
        if (s == null) return;
        try {
            dao.insert(s);
            UIHelper.info(this, "Thêm sản phẩm thành công.");
            clearForm(); load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doUpdate() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một sản phẩm trong bảng để sửa."); return; }
        SanPham s = readForm();
        if (s == null) return;
        try {
            dao.update(s);
            UIHelper.info(this, "Cập nhật sản phẩm thành công.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doToggle() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một sản phẩm trong bảng."); return; }
        SanPham s = current.get(r);
        boolean newState = !s.isTrangThai();
        try {
            dao.setTrangThai(s.getMaSP(), newState);
            UIHelper.info(this, newState ? "Sản phẩm đã được bán lại." : "Sản phẩm đã ngừng kinh doanh (lịch sử hóa đơn vẫn được giữ).");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doDelete() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một sản phẩm trong bảng để xóa."); return; }
        if (!UIHelper.confirm(this, "Xóa hẳn sản phẩm \"" + tfTen.getText() + "\"?\n(Nếu đã từng được bán, hãy dùng \"Ngừng / Bán lại\".)")) return;
        try {
            dao.delete(Integer.parseInt(tfMa.getText()));
            UIHelper.info(this, "Đã xóa sản phẩm.");
            clearForm(); load();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 547) {
                UIHelper.error(this, "Sản phẩm đã có trong hóa đơn nên không thể xóa.\nHãy dùng nút \"Ngừng / Bán lại\" để ngừng kinh doanh.");
            } else {
                UIHelper.error(this, DBConnection.friendlyError(ex));
            }
        }
    }
}
