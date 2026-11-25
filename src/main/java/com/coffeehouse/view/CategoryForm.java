package com.coffeehouse.view;

import com.coffeehouse.dao.DanhMucDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.DanhMuc;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/** Quản lý danh mục đồ uống: thêm, sửa, xóa (khi không còn sản phẩm), tìm kiếm. */
public class CategoryForm extends JPanel implements Refreshable {
    private final DanhMucDAO dao = new DanhMucDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Tên danh mục", "Mô tả");
    private final JTable table = UIHelper.table(model);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfTen = new JTextField();
    private final JTextField tfMoTa = new JTextField();

    public CategoryForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý danh mục");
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

        JPanel form = UIHelper.formPanel("Thông tin danh mục");
        form.setPreferredSize(new Dimension(340, 0));
        tfMa.setEditable(false);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Tên danh mục:", tfTen);
        UIHelper.addRow(form, 2, "Mô tả:", tfMoTa);
        JPanel btns = new JPanel(new GridLayout(2, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton del = UIHelper.button("Xóa", UIHelper.DANGER);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(del); btns.add(clr);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        form.add(btns, g);
        g.gridy = 4; g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);
        page.add(form, BorderLayout.EAST);

        add.addActionListener(e -> doAdd());
        upd.addActionListener(e -> doUpdate());
        del.addActionListener(e -> doDelete());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) fillForm();
        });
        load();
    }

    @Override public void refresh() { load(); }

    private void load() {
        try {
            List<DanhMuc> list = dao.search(tfSearch.getText());
            model.setRowCount(0);
            for (DanhMuc d : list) model.addRow(new Object[]{d.getMaDM(), d.getTenDM(), d.getMoTa()});
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        tfMa.setText(String.valueOf(model.getValueAt(r, 0)));
        tfTen.setText(String.valueOf(model.getValueAt(r, 1)));
        Object mt = model.getValueAt(r, 2);
        tfMoTa.setText(mt == null ? "" : mt.toString());
    }

    private void clearForm() {
        table.clearSelection();
        tfMa.setText(""); tfTen.setText(""); tfMoTa.setText("");
    }

    private DanhMuc readForm() {
        if (Validator.isBlank(tfTen.getText())) {
            UIHelper.error(this, "Tên danh mục không được để trống.");
            return null;
        }
        DanhMuc d = new DanhMuc();
        if (!Validator.isBlank(tfMa.getText())) d.setMaDM(Integer.parseInt(tfMa.getText()));
        d.setTenDM(tfTen.getText().trim());
        d.setMoTa(tfMoTa.getText().trim());
        return d;
    }

    private void doAdd() {
        DanhMuc d = readForm();
        if (d == null) return;
        try {
            dao.insert(d);
            UIHelper.info(this, "Thêm danh mục thành công.");
            clearForm(); load();
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void doUpdate() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một danh mục trong bảng để sửa."); return; }
        DanhMuc d = readForm();
        if (d == null) return;
        try {
            dao.update(d);
            UIHelper.info(this, "Cập nhật danh mục thành công.");
            load();
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private void doDelete() {
        if (Validator.isBlank(tfMa.getText())) { UIHelper.error(this, "Hãy chọn một danh mục trong bảng để xóa."); return; }
        int ma = Integer.parseInt(tfMa.getText());
        try {
            int n = dao.countProducts(ma);
            if (n > 0) {
                UIHelper.error(this, "Danh mục còn " + n + " sản phẩm, không thể xóa. Hãy chuyển hoặc xóa sản phẩm trước.");
                return;
            }
            if (!UIHelper.confirm(this, "Xóa danh mục \"" + tfTen.getText() + "\"?")) return;
            dao.delete(ma);
            UIHelper.info(this, "Đã xóa danh mục.");
            clearForm(); load();
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }
}
