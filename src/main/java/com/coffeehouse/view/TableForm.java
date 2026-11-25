package com.coffeehouse.view;

import com.coffeehouse.dao.BanDAO;
import com.coffeehouse.dao.HoaDonDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.Ban;
import com.coffeehouse.model.HoaDon;
import com.coffeehouse.utils.Session;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý bàn. Thêm/xóa bàn chỉ dành cho Admin. Mọi người dùng có thể đổi Trống/Đã đặt và chuyển bàn.
 * Trạng thái "Đang sử dụng" do chức năng Bán hàng tự cập nhật nên không chọn tay được.
 */
public class TableForm extends JPanel implements Refreshable {
    private final BanDAO dao = new BanDAO();
    private final HoaDonDAO hdDao = new HoaDonDAO();
    private final DefaultTableModel model = UIHelper.model("Mã", "Tên bàn", "Trạng thái");
    private final JTable table = UIHelper.table(model);
    private final JTextField tfSearch = new JTextField();
    private final JTextField tfMa = new JTextField();
    private final JTextField tfTen = new JTextField();
    private final JComboBox<String> cbTrangThai = new JComboBox<>(new String[]{Ban.TRONG, Ban.DA_DAT, Ban.DANG_SU_DUNG});
    private List<Ban> current = List.of();

    public TableForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Quản lý bàn");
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

        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                if (!sel) {
                    String s = String.valueOf(v);
                    comp.setForeground(Ban.TRONG.equals(s) ? UIHelper.SUCCESS : Ban.DANG_SU_DUNG.equals(s) ? UIHelper.DANGER : UIHelper.INFO);
                }
                return comp;
            }
        });

        JPanel form = UIHelper.formPanel("Thông tin bàn");
        form.setPreferredSize(new Dimension(340, 0));
        tfMa.setEditable(false);
        UIHelper.addRow(form, 0, "Mã:", tfMa);
        UIHelper.addRow(form, 1, "Tên bàn:", tfTen);
        UIHelper.addRow(form, 2, "Trạng thái:", cbTrangThai);
        JPanel btns = new JPanel(new GridLayout(3, 2, 8, 8));
        btns.setOpaque(false);
        JButton add = UIHelper.button("Thêm", UIHelper.SUCCESS);
        JButton upd = UIHelper.button("Sửa", UIHelper.INFO);
        JButton del = UIHelper.button("Xóa", UIHelper.DANGER);
        JButton move = UIHelper.button("Chuyển bàn", UIHelper.ACCENT);
        JButton clr = UIHelper.button("Nhập mới", UIHelper.GRAY);
        btns.add(add); btns.add(upd); btns.add(del); btns.add(move); btns.add(clr);
        if (!Session.isAdmin()) { add.setEnabled(false); del.setEnabled(false); }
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
        move.addActionListener(e -> doMove());
        clr.addActionListener(e -> clearForm());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillForm(); });
        load();
    }

    @Override public void refresh() { load(); }

    private void load() {
        try {
            current = dao.search(tfSearch.getText());
            model.setRowCount(0);
            for (Ban b : current) model.addRow(new Object[]{b.getMaBan(), b.getTenBan(), b.getTrangThai()});
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void fillForm() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) return;
        Ban b = current.get(r);
        tfMa.setText(String.valueOf(b.getMaBan()));
        tfTen.setText(b.getTenBan());
        cbTrangThai.setSelectedItem(b.getTrangThai());
    }

    private void clearForm() {
        table.clearSelection();
        tfMa.setText(""); tfTen.setText("");
        cbTrangThai.setSelectedItem(Ban.TRONG);
    }

    private void doAdd() {
        if (Validator.isBlank(tfTen.getText())) { UIHelper.error(this, "Tên bàn không được để trống."); return; }
        Ban b = new Ban();
        b.setTenBan(tfTen.getText().trim());
        b.setTrangThai(Ban.TRONG); // bàn mới luôn Trống
        try {
            dao.insert(b);
            UIHelper.info(this, "Thêm bàn thành công.");
            clearForm(); load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doUpdate() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một bàn trong bảng để sửa."); return; }
        if (Validator.isBlank(tfTen.getText())) { UIHelper.error(this, "Tên bàn không được để trống."); return; }
        Ban old = current.get(r);
        String newStatus = (String) cbTrangThai.getSelectedItem();
        try {
            boolean open = dao.hasOpenInvoice(old.getMaBan());
            if (open && !Ban.DANG_SU_DUNG.equals(newStatus)) {
                UIHelper.error(this, "Bàn đang có hóa đơn chưa thanh toán. Hãy thanh toán hoặc hủy đơn trong mục Bán hàng trước.");
                return;
            }
            if (!open && Ban.DANG_SU_DUNG.equals(newStatus)) {
                UIHelper.error(this, "Trạng thái \"Đang sử dụng\" được tự cập nhật khi lưu đơn ở mục Bán hàng.");
                return;
            }
            Ban b = new Ban();
            b.setMaBan(old.getMaBan());
            b.setTenBan(tfTen.getText().trim());
            b.setTrangThai(newStatus);
            dao.update(b);
            UIHelper.info(this, "Cập nhật bàn thành công.");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }

    private void doDelete() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn một bàn trong bảng để xóa."); return; }
        Ban b = current.get(r);
        if (!UIHelper.confirm(this, "Xóa bàn \"" + b.getTenBan() + "\"?")) return;
        try {
            dao.delete(b.getMaBan());
            UIHelper.info(this, "Đã xóa bàn.");
            clearForm(); load();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 547) UIHelper.error(this, "Bàn đã có hóa đơn nên không thể xóa để giữ lịch sử.");
            else UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    /** Chuyển khách từ bàn đang sử dụng sang một bàn trống. */
    private void doMove() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= current.size()) { UIHelper.error(this, "Hãy chọn bàn đang có khách để chuyển."); return; }
        Ban from = current.get(r);
        if (!Ban.DANG_SU_DUNG.equals(from.getTrangThai())) {
            UIHelper.error(this, "Chỉ chuyển được bàn đang ở trạng thái \"Đang sử dụng\".");
            return;
        }
        try {
            HoaDon open = hdDao.getOpenByBan(from.getMaBan());
            if (open == null) { UIHelper.error(this, "Không tìm thấy hóa đơn đang mở của bàn này."); return; }
            List<Ban> empty = new ArrayList<>();
            for (Ban b : dao.getAll()) if (Ban.TRONG.equals(b.getTrangThai())) empty.add(b);
            if (empty.isEmpty()) { UIHelper.error(this, "Hiện không còn bàn trống."); return; }
            Ban to = (Ban) JOptionPane.showInputDialog(this, "Chuyển từ " + from.getTenBan() + " sang bàn:",
                    "Chuyển bàn", JOptionPane.PLAIN_MESSAGE, null, empty.toArray(), empty.get(0));
            if (to == null) return;
            hdDao.changeTable(open.getMaHD(), to.getMaBan());
            UIHelper.info(this, "Đã chuyển từ " + from.getTenBan() + " sang " + to.getTenBan() + ".");
            load();
        } catch (SQLException ex) { UIHelper.error(this, DBConnection.friendlyError(ex)); }
    }
}
