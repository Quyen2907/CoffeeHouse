package com.coffeehouse.view;

import com.coffeehouse.dao.ThongKeDAO;
import com.coffeehouse.database.DBConnection;
import com.coffeehouse.utils.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Thống kê doanh thu (chỉ Admin): hôm nay, theo ngày, theo tháng, tổng hóa đơn, sản phẩm bán chạy. */
public class StatisticsForm extends JPanel implements Refreshable {
    private final ThongKeDAO dao = new ThongKeDAO();
    private final JTextField tfFrom = new JTextField(9);
    private final JTextField tfTo = new JTextField(9);
    private final JSpinner spYear = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2000, 2100, 1));
    private final JLabel lbHomNay = new JLabel("0 đ");
    private final JLabel lbSoHD = new JLabel("0");
    private final JLabel lbDoanhThu = new JLabel("0 đ");
    private final JLabel lbSoLy = new JLabel("0");

    private final DefaultTableModel dayModel = UIHelper.model("Ngày", "Số hóa đơn", "Doanh thu");
    private final DefaultTableModel monthModel = UIHelper.model("Tháng", "Số hóa đơn", "Doanh thu");
    private final DefaultTableModel topModel = UIHelper.model("Hạng", "Đồ uống", "Số lượng bán", "Doanh thu");
    private final BarChartPanel dayChart = new BarChartPanel();
    private final BarChartPanel monthChart = new BarChartPanel();
    private final BarChartPanel topChart = new BarChartPanel();

    public StatisticsForm() {
        setLayout(new BorderLayout());
        JPanel page = UIHelper.page("Thống kê doanh thu");
        add(page);

        LocalDate today = LocalDate.now();
        tfFrom.setText(Validator.formatDate(today.withDayOfMonth(1)));
        tfTo.setText(Validator.formatDate(today));
        tfFrom.setFont(UIHelper.FONT);
        tfTo.setFont(UIHelper.FONT);
        spYear.setFont(UIHelper.FONT);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        JButton go = UIHelper.button("Thống kê", UIHelper.PRIMARY);
        bar.add(new JLabel("Từ ngày:")); bar.add(tfFrom);
        bar.add(new JLabel("đến ngày:")); bar.add(tfTo);
        bar.add(new JLabel("Năm (theo tháng):")); bar.add(spYear);
        bar.add(go);
        go.addActionListener(e -> load());

        JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
        cards.setOpaque(false);
        cards.add(card("Doanh thu hôm nay", lbHomNay));
        cards.add(card("Doanh thu trong khoảng", lbDoanhThu));
        cards.add(card("Tổng số hóa đơn", lbSoHD));
        cards.add(card("Số ly bán ra", lbSoLy));

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(bar, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);
        page.add(north, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIHelper.FONT_BOLD);
        tabs.addTab("Theo ngày", split(dayModel, dayChart));
        tabs.addTab("Theo tháng", split(monthModel, monthChart));
        tabs.addTab("Sản phẩm bán chạy", split(topModel, topChart));
        page.add(tabs, BorderLayout.CENTER);
        load();
    }

    private JPanel card(String caption, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIHelper.ACCENT),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JLabel c = new JLabel(caption);
        c.setForeground(UIHelper.GRAY);
        value.setFont(new Font("Segoe UI", Font.BOLD, 20));
        value.setForeground(UIHelper.PRIMARY_DARK);
        p.add(c);
        p.add(value);
        return p;
    }

    private JSplitPane split(DefaultTableModel m, BarChartPanel chart) {
        JTable t = UIHelper.table(m);
        UIHelper.alignRight(t, m.getColumnCount() - 1);
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(t), chart);
        sp.setResizeWeight(0.4);
        sp.setBorder(null);
        return sp;
    }

    @Override public void refresh() { load(); }

    private void load() {
        LocalDate from = Validator.parseDate(tfFrom.getText());
        LocalDate to = Validator.parseDate(tfTo.getText());
        if (from == null || to == null) { UIHelper.error(this, "Ngày không hợp lệ (định dạng dd/MM/yyyy)."); return; }
        if (from.isAfter(to)) { UIHelper.error(this, "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc."); return; }
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd/MM");
        try {
            lbHomNay.setText(UIHelper.money(dao.doanhThuHomNay()));
            Object[] q = dao.tongQuan(from, to);
            lbSoHD.setText(String.valueOf(q[0]));
            lbDoanhThu.setText(UIHelper.money((BigDecimal) q[1]));
            lbSoLy.setText(String.valueOf(q[2]));

            dayModel.setRowCount(0);
            List<String> dl = new ArrayList<>();
            List<BigDecimal> dv = new ArrayList<>();
            for (Object[] r : dao.theoNgay(from, to)) {
                LocalDate d = (LocalDate) r[0];
                dayModel.addRow(new Object[]{Validator.formatDate(d), r[1], UIHelper.money((BigDecimal) r[2])});
                dl.add(d.format(df));
                dv.add((BigDecimal) r[2]);
            }
            dayChart.setData("Doanh thu theo ngày (đồng)", dl, dv);

            int year = (Integer) spYear.getValue();
            monthModel.setRowCount(0);
            List<String> ml = new ArrayList<>();
            List<BigDecimal> mv = new ArrayList<>();
            for (Object[] r : dao.theoThang(year)) {
                monthModel.addRow(new Object[]{"Tháng " + r[0], r[1], UIHelper.money((BigDecimal) r[2])});
                ml.add("T" + r[0]);
                mv.add((BigDecimal) r[2]);
            }
            monthChart.setData("Doanh thu theo tháng năm " + year + " (đồng)", ml, mv);

            topModel.setRowCount(0);
            List<String> tl = new ArrayList<>();
            List<BigDecimal> tv = new ArrayList<>();
            int rank = 1;
            for (Object[] r : dao.banChay(from, to, 10)) {
                topModel.addRow(new Object[]{rank++, r[0], r[1], UIHelper.money((BigDecimal) r[2])});
                tl.add((String) r[0]);
                tv.add(BigDecimal.valueOf((Integer) r[1]));
            }
            topChart.setData("Top đồ uống bán chạy (số lượng)", tl, tv);
        } catch (SQLException ex) {
            UIHelper.error(this, DBConnection.friendlyError(ex));
        }
    }
}
