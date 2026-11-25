package com.coffeehouse.view;

import com.coffeehouse.controller.SalesController;
import com.coffeehouse.dao.BanDAO;
import com.coffeehouse.dao.HoaDonDAO;
import com.coffeehouse.dao.KhachHangDAO;
import com.coffeehouse.dao.DanhMucDAO;
import com.coffeehouse.dao.SanPhamDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.model.Ban;
import com.coffeehouse.model.ChiTietHoaDon;
import com.coffeehouse.model.DanhMuc;
import com.coffeehouse.model.HoaDon;
import com.coffeehouse.model.KhachHang;
import com.coffeehouse.model.SanPham;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Bán hàng: chọn bàn, chọn đồ uống, giỏ hàng, giảm giá, thanh toán, hiển thị hóa đơn. */
public class SalesForm extends JPanel implements Refreshable {
    private static final String TAKEAWAY = "Mang đi (không chọn bàn)";
    private static final String WALKIN = "Khách vãng lai";
    private static final String ALL = "Tất cả danh mục";

    private final SalesController ctrl = new SalesController();
    private final BanDAO banDao = new BanDAO();
    private final KhachHangDAO khDao = new KhachHangDAO();
    private final DanhMucDAO dmDao = new DanhMucDAO();
    private final SanPhamDAO spDao = new SanPhamDAO();
    private final HoaDonDAO hdDao = new HoaDonDAO();

    private final JComboBox<Object> cbBan = new JComboBox<>();
    private final JComboBox<Object> cbKhach = new JComboBox<>();
    private final JComboBox<Object> cbDanhMuc = new JComboBox<>();
    private final JTextField tfSearch = new JTextField();
    private final DefaultTableModel spModel = UIHelper.model("Mã", "Đồ uống", "Giá", "Danh mục");
    private final JTable spTable = UIHelper.table(spModel);
    private final JSpinner spQty = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private List<SanPham> products = List.of();

    private final DefaultTableModel cartModel = UIHelper.model("Đồ uống", "SL", "Đơn giá", "Thành tiền");
    private final JTable cartTable = UIHelper.table(cartModel);
    private final JTextField tfGiam = new JTextField("0");
    private final JLabel lbTongHang = new JLabel("0 đ");
    private final JLabel lbGiam = new JLabel("0 đ");
    private final JLabel lbTong = new JLabel("0 đ");
    private final JComboBox<String> cbPay = new JComboBox<>(new String[]{"Tiền mặt", "Chuyển khoản", "Ví điện tử"});
    private final JLabel lbOrder = new JLabel("Đơn mới");
    private boolean updating;

    public SalesForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Bán hàng");
        add(page);
        page.add(buildLeft(), BorderLayout.CENTER);
        page.add(buildRight(), BorderLayout.EAST);
        refresh();
    }

    // ---------------------------------------------------------------- giao diện
    private JPanel buildLeft() {
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setOpaque(false);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        cbBan.setFont(UIHelper.FONT);
        cbKhach.setFont(UIHelper.FONT);
        cbBan.setPreferredSize(new Dimension(210, 34));
        cbKhach.setPreferredSize(new Dimension(230, 34));
        top.add(new JLabel("Bàn:"));
        top.add(cbBan);
        top.add(new JLabel("Khách hàng:"));
        top.add(cbKhach);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filter.setOpaque(false);
        JButton btnSearch = UIHelper.button("Tìm", UIHelper.PRIMARY);
        tfSearch.setPreferredSize(new Dimension(200, 34));
        tfSearch.setFont(UIHelper.FONT);
        cbDanhMuc.setFont(UIHelper.FONT);
        filter.add(new JLabel("Tìm đồ uống:"));
        filter.add(tfSearch);
        filter.add(btnSearch);
        filter.add(new JLabel("Danh mục:"));
        filter.add(cbDanhMuc);

        JPanel north = new JPanel(new GridLayout(2, 1, 0, 8));
        north.setOpaque(false);
        north.add(top);
        north.add(filter);
        left.add(north, BorderLayout.NORTH);

        left.add(new JScrollPane(spTable), BorderLayout.CENTER);
        UIHelper.alignRight(spTable, 2);
        UIHelper.setWidths(spTable, 45, 230, 90, 130);

        JPanel addBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addBar.setOpaque(false);
        spQty.setFont(UIHelper.FONT);
        spQty.setPreferredSize(new Dimension(70, 34));
        JButton btnAdd = UIHelper.button("Thêm vào giỏ", UIHelper.SUCCESS);
        JLabel tip = new JLabel("(hoặc nhấp đúp vào đồ uống)");
        tip.setForeground(UIHelper.GRAY);
        addBar.add(new JLabel("Số lượng:"));
        addBar.add(spQty);
        addBar.add(btnAdd);
        addBar.add(tip);
        left.add(addBar, BorderLayout.SOUTH);

        btnSearch.addActionListener(e -> loadProducts());
        tfSearch.addActionListener(e -> loadProducts());
        cbDanhMuc.addActionListener(e -> { if (!updating) loadProducts(); });
        btnAdd.addActionListener(e -> addSelected());
        spTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) addSelected(); }
        });
        cbBan.addActionListener(e -> { if (!updating) onBanChanged(); });
        cbKhach.addActionListener(e -> { if (!updating) ctrl.setMaKH(selectedKhach()); });
        return left;
    }

    private JPanel buildRight() {
        JPanel right = UIHelper.formPanel("Giỏ hàng");
        right.setLayout(new BorderLayout(0, 8));
        right.setPreferredSize(new Dimension(450, 0));

        lbOrder.setFont(UIHelper.FONT_BOLD);
        lbOrder.setForeground(UIHelper.PRIMARY);
        right.add(lbOrder, BorderLayout.NORTH);

        JPanel mid = new JPanel(new BorderLayout(0, 6));
        mid.setOpaque(false);
        mid.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        UIHelper.alignRight(cartTable, 1, 2, 3);
        UIHelper.setWidths(cartTable, 170, 40, 90, 100);
        JPanel cartBtns = new JPanel(new GridLayout(1, 3, 6, 0));
        cartBtns.setOpaque(false);
        JButton plus = UIHelper.button("+", UIHelper.INFO);
        JButton minus = UIHelper.button("−", UIHelper.ACCENT);
        JButton remove = UIHelper.button("Xóa món", UIHelper.DANGER);
        cartBtns.add(plus); cartBtns.add(minus); cartBtns.add(remove);
        mid.add(cartBtns, BorderLayout.SOUTH);
        right.add(mid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        UIHelper.addRow(bottom, 0, "Tổng tiền hàng:", lbTongHang);
        UIHelper.addRow(bottom, 1, "Giảm giá (%):", tfGiam);
        UIHelper.addRow(bottom, 2, "Số tiền giảm:", lbGiam);
        lbTong.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lbTong.setForeground(UIHelper.DANGER);
        UIHelper.addRow(bottom, 3, "THÀNH TIỀN:", lbTong);
        UIHelper.addRow(bottom, 4, "Thanh toán bằng:", cbPay);
        JPanel btns = new JPanel(new GridLayout(2, 2, 8, 8));
        btns.setOpaque(false);
        JButton pay = UIHelper.button("Thanh toán", UIHelper.SUCCESS);
        JButton save = UIHelper.button("Lưu đơn (giữ bàn)", UIHelper.INFO);
        JButton cancel = UIHelper.button("Hủy đơn", UIHelper.DANGER);
        JButton clear = UIHelper.button("Làm mới giỏ", UIHelper.GRAY);
        btns.add(pay); btns.add(save); btns.add(cancel); btns.add(clear);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 5; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(10, 4, 0, 4);
        bottom.add(btns, g);
        right.add(bottom, BorderLayout.SOUTH);

        plus.addActionListener(e -> changeQty(1));
        minus.addActionListener(e -> changeQty(-1));
        remove.addActionListener(e -> removeSelected());
        pay.addActionListener(e -> doPay());
        save.addActionListener(e -> doSave());
        cancel.addActionListener(e -> doCancel());
        clear.addActionListener(e -> { ctrl.clear(); resetCustomerAndDiscount(); renderCart(); });
        tfGiam.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyDiscount(false); }
            public void removeUpdate(DocumentEvent e) { applyDiscount(false); }
            public void changedUpdate(DocumentEvent e) { applyDiscount(false); }
        });
        return right;
    }

    // ---------------------------------------------------------------- nạp dữ liệu
    /** Nạp lại bàn, khách, danh mục, sản phẩm nhưng GIỮ giỏ hàng và lựa chọn hiện tại. */
    @Override public void refresh() {
        updating = true;
        try {
            Ban selBan = ctrl.getBan();
            cbBan.removeAllItems();
            cbBan.addItem(TAKEAWAY);
            for (Ban b : banDao.getAll()) {
                cbBan.addItem(b);
                if (selBan != null && selBan.getMaBan() == b.getMaBan()) {
                    cbBan.setSelectedItem(b);
                    // trạng thái bàn có thể đã đổi: cập nhật đối tượng đang giữ trong controller
                }
            }
            if (selBan == null) cbBan.setSelectedIndex(0);

            Integer selKh = ctrl.getMaKH();
            cbKhach.removeAllItems();
            cbKhach.addItem(WALKIN);
            for (KhachHang k : khDao.search("")) {
                cbKhach.addItem(k);
                if (selKh != null && selKh == k.getMaKH()) cbKhach.setSelectedItem(k);
            }
            if (selKh == null) cbKhach.setSelectedIndex(0);

            Object selDm = cbDanhMuc.getSelectedItem();
            cbDanhMuc.removeAllItems();
            cbDanhMuc.addItem(ALL);
            for (DanhMuc d : dmDao.getAll()) cbDanhMuc.addItem(d);
            if (selDm != null) cbDanhMuc.setSelectedItem(selDm);
            if (cbDanhMuc.getSelectedIndex() < 0) cbDanhMuc.setSelectedIndex(0);
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        } finally {
            updating = false;
        }
        loadProducts();
        renderCart();
    }

    private void loadProducts() {
        try {
            Object f = cbDanhMuc.getSelectedItem();
            Integer maDM = (f instanceof DanhMuc) ? ((DanhMuc) f).getMaDM() : null;
            products = spDao.search(tfSearch.getText(), maDM, true); // chỉ sản phẩm đang kinh doanh
            spModel.setRowCount(0);
            for (SanPham s : products) spModel.addRow(new Object[]{s.getMaSP(), s.getTenSP(), UIHelper.money(s.getGiaBan()), s.getTenDM()});
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private Integer selectedKhach() {
        Object o = cbKhach.getSelectedItem();
        return (o instanceof KhachHang) ? ((KhachHang) o).getMaKH() : null;
    }

    private void onBanChanged() {
        if (!ctrl.isEmpty() && !UIHelper.confirm(this, "Giỏ hàng hiện tại sẽ bị bỏ khi đổi bàn. Tiếp tục?")) {
            updating = true;
            Ban cur = ctrl.getBan();
            cbBan.setSelectedItem(cur == null ? TAKEAWAY : findBan(cur.getMaBan()));
            updating = false;
            return;
        }
        Object o = cbBan.getSelectedItem();
        try {
            HoaDon open = ctrl.selectBan(o instanceof Ban ? (Ban) o : null);
            updating = true;
            resetCustomerAndDiscount();
            if (open != null) {
                tfGiam.setText(open.getGiamGia().stripTrailingZeros().toPlainString());
                if (open.getMaKH() != null) {
                    for (int i = 0; i < cbKhach.getItemCount(); i++) {
                        Object it = cbKhach.getItemAt(i);
                        if (it instanceof KhachHang && ((KhachHang) it).getMaKH() == open.getMaKH()) { cbKhach.setSelectedIndex(i); break; }
                    }
                }
            }
            updating = false;
            renderCart();
        } catch (SQLException ex) {
            updating = false;
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }

    private Object findBan(int maBan) {
        for (int i = 0; i < cbBan.getItemCount(); i++) {
            Object it = cbBan.getItemAt(i);
            if (it instanceof Ban && ((Ban) it).getMaBan() == maBan) return it;
        }
        return TAKEAWAY;
    }

    private void resetCustomerAndDiscount() {
        boolean was = updating;
        updating = true;
        tfGiam.setText("0");
        cbKhach.setSelectedIndex(0);
        updating = was;
        ctrl.setMaKH(null);
    }

    // ---------------------------------------------------------------- giỏ hàng
    private void addSelected() {
        int r = spTable.getSelectedRow();
        if (r < 0 || r >= products.size()) { UIHelper.error(this, "Hãy chọn một đồ uống trong danh sách."); return; }
        ctrl.addItem(products.get(r), (Integer) spQty.getValue());
        spQty.setValue(1);
        renderCart();
    }

    private int selectedCartMaSP() {
        int r = cartTable.getSelectedRow();
        List<ChiTietHoaDon> items = ctrl.getItems();
        return (r >= 0 && r < items.size()) ? items.get(r).getMaSP() : -1;
    }

    private void changeQty(int delta) {
        int r = cartTable.getSelectedRow();
        int ma = selectedCartMaSP();
        if (ma < 0) { UIHelper.error(this, "Hãy chọn một dòng trong giỏ hàng."); return; }
        ctrl.changeQuantity(ma, delta);
        renderCart();
        if (r < cartModel.getRowCount()) cartTable.setRowSelectionInterval(r, r);
    }

    private void removeSelected() {
        int ma = selectedCartMaSP();
        if (ma < 0) { UIHelper.error(this, "Hãy chọn một dòng trong giỏ hàng."); return; }
        ctrl.removeItem(ma);
        renderCart();
    }

    private void renderCart() {
        cartModel.setRowCount(0);
        for (ChiTietHoaDon ct : ctrl.getItems())
            cartModel.addRow(new Object[]{ct.getTenSP(), ct.getSoLuong(), UIHelper.money(ct.getDonGia()), UIHelper.money(ct.getThanhTien())});
        lbOrder.setText(ctrl.getMaHD() > 0 ? "Đang chỉnh đơn #" + ctrl.getMaHD()
                + (ctrl.getBan() != null ? " - " + ctrl.getBan().getTenBan() : "") : "Đơn mới");
        applyDiscount(false);
    }

    /** Đọc ô giảm giá vào controller và cập nhật các nhãn tiền. @return false nếu giá trị sai. */
    private boolean applyDiscount(boolean showError) {
        String s = tfGiam.getText().trim().replace(',', '.');
        BigDecimal v;
        try {
            v = s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s);
            ctrl.setGiamGia(v);
        } catch (IllegalArgumentException ex) { // gồm cả NumberFormatException
            if (showError) UIHelper.error(this, "Giảm giá phải là số trong khoảng 0 - 100 (%).");
            return false;
        }
        BigDecimal hang = ctrl.getTongHang();
        BigDecimal tong = ctrl.getTongThanhToan();
        lbTongHang.setText(UIHelper.money(hang));
        lbGiam.setText(UIHelper.money(hang.subtract(tong)));
        lbTong.setText(UIHelper.money(tong));
        return true;
    }

    // ---------------------------------------------------------------- thao tác đơn
    private void doPay() {
        if (ctrl.isEmpty()) { UIHelper.error(this, "Giỏ hàng đang trống."); return; }
        if (!applyDiscount(true)) return;
        String pm = (String) cbPay.getSelectedItem();
        if (!UIHelper.confirm(this, "Thanh toán " + UIHelper.money(ctrl.getTongThanhToan()) + " bằng " + pm + "?")) return;
        try {
            int maHD = ctrl.checkout(pm);
            HoaDon hd = hdDao.getById(maHD);
            ctrl.clear();
            resetAfterOrder();
            if (hd != null) InvoiceDialog.show(this, hd);
        } catch (SQLException ex) {
            UIHelper.error(this, "Thanh toán thất bại (dữ liệu chưa bị thay đổi): " + ex.getMessage());
        }
    }

    private void doSave() {
        if (ctrl.getBan() == null) { UIHelper.error(this, "Hãy chọn bàn để lưu đơn. Đơn mang đi hãy thanh toán ngay."); return; }
        if (ctrl.isEmpty()) { UIHelper.error(this, "Giỏ hàng đang trống."); return; }
        if (!applyDiscount(true)) return;
        try {
            ctrl.setMaKH(selectedKhach());
            int maHD = ctrl.saveOrder();
            String ban = ctrl.getBan().getTenBan();
            ctrl.clear();
            resetAfterOrder();
            UIHelper.info(this, "Đã lưu đơn #" + maHD + ". " + ban + " chuyển sang \"Đang sử dụng\".");
        } catch (SQLException ex) {
            UIHelper.error(this, "Lưu đơn thất bại: " + ex.getMessage());
        }
    }

    private void doCancel() {
        if (ctrl.getMaHD() == 0) {
            if (!ctrl.isEmpty() && !UIHelper.confirm(this, "Bỏ toàn bộ giỏ hàng?")) return;
            ctrl.clear();
            resetCustomerAndDiscount();
            renderCart();
            return;
        }
        if (!UIHelper.confirm(this, "Hủy đơn #" + ctrl.getMaHD() + " đã lưu và trả bàn về Trống?")) return;
        try {
            ctrl.cancelOrder();
            resetAfterOrder();
            UIHelper.info(this, "Đã hủy đơn.");
        } catch (SQLException ex) {
            UIHelper.error(this, "Hủy đơn thất bại: " + ex.getMessage());
        }
    }

    /** Sau khi thanh toán / lưu / hủy: về "Mang đi", nạp lại trạng thái bàn. */
    private void resetAfterOrder() {
        updating = true;
        resetCustomerAndDiscount();
        updating = false;
        try {
            ctrl.selectBan(null);
        } catch (SQLException ignored) { /* selectBan(null) không truy vấn CSDL */ }
        refresh();
    }
}
