package com.coffeehouse.view;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Biểu đồ cột đơn giản vẽ bằng Java2D (không cần thư viện ngoài). */
public class BarChartPanel extends JPanel {
    private final List<String> labels = new ArrayList<>();
    private final List<BigDecimal> values = new ArrayList<>();
    private String title = "";

    public BarChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(300, 240));
    }

    public void setData(String title, List<String> labels, List<BigDecimal> values) {
        this.title = title;
        this.labels.clear();
        this.values.clear();
        this.labels.addAll(labels);
        this.values.addAll(values);
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setFont(UIHelper.FONT_BOLD);
        g.setColor(UIHelper.PRIMARY_DARK);
        g.drawString(title, 12, 20);
        if (values.isEmpty()) {
            g.setFont(UIHelper.FONT);
            g.setColor(UIHelper.GRAY);
            g.drawString("Không có dữ liệu trong khoảng thời gian đã chọn", 12, h / 2);
            g.dispose();
            return;
        }
        int left = 12, right = 12, top = 34, bottom = 40;
        int chartW = Math.max(1, w - left - right), chartH = Math.max(1, h - top - bottom);
        BigDecimal max = BigDecimal.ONE;
        for (BigDecimal v : values) if (v.compareTo(max) > 0) max = v;

        int n = values.size();
        int slot = chartW / n;
        int barW = Math.max(6, Math.min(60, slot - 10));
        g.setFont(UIHelper.FONT.deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(220, 214, 208));
        g.drawLine(left, top + chartH, left + chartW, top + chartH);
        for (int i = 0; i < n; i++) {
            int bh = (int) Math.round(values.get(i).doubleValue() / max.doubleValue() * (chartH - 16));
            int x = left + i * slot + (slot - barW) / 2;
            int y = top + chartH - bh;
            g.setColor(UIHelper.ACCENT);
            g.fillRoundRect(x, y, barW, bh, 6, 6);
            g.setColor(UIHelper.PRIMARY_DARK);
            String val = shortMoney(values.get(i));
            g.drawString(val, x + (barW - fm.stringWidth(val)) / 2, y - 4);
            String lb = labels.get(i);
            while (lb.length() > 1 && fm.stringWidth(lb) > slot - 2) lb = lb.substring(0, lb.length() - 1);
            g.drawString(lb, left + i * slot + (slot - fm.stringWidth(lb)) / 2, top + chartH + 16);
        }
        g.dispose();
    }

    private static String shortMoney(BigDecimal v) {
        double d = v.doubleValue();
        if (d >= 1_000_000) return String.format("%.1fM", d / 1_000_000);
        if (d >= 1_000) return String.format("%.0fk", d / 1_000);
        return String.format("%.0f", d);
    }
}
