package com.ximilib.presentation.component;

import com.ximilib.application.port.ReportPort.DailyMetric;
import com.ximilib.presentation.util.UITheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class TrendChartPanel extends JPanel {

    private static final Color ACCENT_COLOR = Color.decode("#F59E0B");
    private static final int PAD_LEFT = 42;
    private static final int PAD_RIGHT = 54;
    private static final int PAD_TOP = 38;
    private static final int PAD_BOTTOM = 28;

    private final List<DailyMetric> metrics = new ArrayList<>();
    private final NumberFormat currencyFmt = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    private int hoveredIndex = -1;
    private int selectedIndex = -1;
    private Consumer<DailyMetric> onDaySelected;

    public TrendChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(520, 175));
        setMinimumSize(new Dimension(280, 150));

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = findIndexAt(e.getX(), e.getY());
                if (idx != hoveredIndex) {
                    hoveredIndex = idx;
                    setCursor(idx >= 0 ? new Cursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                    repaint();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredIndex != -1) {
                    hoveredIndex = -1;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = findIndexAt(e.getX(), e.getY());
                if (idx >= 0 && idx < metrics.size()) {
                    selectedIndex = (selectedIndex == idx) ? -1 : idx;
                    repaint();
                    if (onDaySelected != null) {
                        onDaySelected.accept(selectedIndex >= 0 ? metrics.get(selectedIndex) : null);
                    }
                }
            }
        });
    }

    public void setMetrics(List<DailyMetric> data) {
        this.metrics.clear();
        if (data != null) {
            this.metrics.addAll(data);
        }
        this.hoveredIndex = -1;
        this.selectedIndex = -1;
        repaint();
    }

    public void setOnDaySelected(Consumer<DailyMetric> onDaySelected) {
        this.onDaySelected = onDaySelected;
    }

    public void clearSelection() {
        if (selectedIndex != -1) {
            selectedIndex = -1;
            repaint();
        }
    }

    private int findIndexAt(int x, int y) {
        if (metrics.isEmpty()) return -1;
        int plotW = getWidth() - PAD_LEFT - PAD_RIGHT;
        int plotH = getHeight() - PAD_TOP - PAD_BOTTOM;
        if (x < PAD_LEFT || x > PAD_LEFT + plotW || y < PAD_TOP || y > PAD_TOP + plotH) return -1;
        float groupW = (float) plotW / metrics.size();
        int idx = (int) ((x - PAD_LEFT) / groupW);
        return (idx >= 0 && idx < metrics.size()) ? idx : -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(UITheme.CARD_BG);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));
        g2.setColor(UITheme.CARD_BORDER);
        g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16));

        int legendY = 22;
        g2.setFont(UITheme.FONT_BOLD);
        g2.setColor(UITheme.PRIMARY);
        g2.fillRect(w - 215, legendY - 10, 10, 10);
        g2.setColor(UITheme.TEXT_MAIN);
        g2.drawString("Lượt mượn", w - 200, legendY);

        g2.setColor(ACCENT_COLOR);
        g2.fillRect(w - 115, legendY - 10, 10, 10);
        g2.setColor(UITheme.TEXT_MAIN);
        g2.drawString("Tiền phạt", w - 100, legendY);

        g2.setFont(UITheme.FONT_TITLE.deriveFont(Font.BOLD, 13f));
        g2.setColor(UITheme.TEXT_MAIN);
        g2.drawString((w < 560) ? "XU HƯỚNG MƯỢN & PHẠT" : "XU HƯỚNG MƯỢN SÁCH & DOANH THU PHẠT", 16, legendY);

        if (metrics.isEmpty()) {
            g2.setFont(UITheme.FONT_REGULAR);
            g2.setColor(UITheme.TEXT_MUTED);
            String msg = "Chưa có dữ liệu thống kê trong giai đoạn này";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2 + 6);
            g2.dispose();
            return;
        }

        int plotW = w - PAD_LEFT - PAD_RIGHT;
        int plotH = h - PAD_TOP - PAD_BOTTOM;

        int maxBorrow = 5;
        BigDecimal maxFine = new BigDecimal("50000");
        for (DailyMetric m : metrics) {
            if (m.borrowCount() > maxBorrow) maxBorrow = m.borrowCount();
            if (m.fineRevenue() != null && m.fineRevenue().compareTo(maxFine) > 0) maxFine = m.fineRevenue();
        }
        maxBorrow = ((maxBorrow / 5) + 1) * 5;

        drawMultiYAxes(g2, w, plotW, plotH, maxBorrow, maxFine);

        int n = metrics.size();
        float groupW = (float) plotW / n;
        float barW = Math.max(8f, groupW * 0.35f);
        int focusIdx = (hoveredIndex >= 0) ? hoveredIndex : selectedIndex;

        int[] polyX = new int[n];
        int[] polyY = new int[n];

        for (int i = 0; i < n; i++) {
            DailyMetric m = metrics.get(i);
            float centerX = PAD_LEFT + i * groupW + groupW / 2;
            boolean isFocused = (focusIdx == i);
            boolean isDimmed = (focusIdx >= 0 && !isFocused);

            if (isFocused) {
                g2.setColor(UITheme.TINT_LIGHT);
                g2.fillRect((int) (centerX - groupW * 0.42f), PAD_TOP, (int) (groupW * 0.84f), plotH);
            }

            float barH = (float) m.borrowCount() / maxBorrow * (plotH - 16);
            float barX = centerX - barW / 2;
            float barY = PAD_TOP + plotH - barH;

            int alpha = isDimmed ? 80 : 225;
            g2.setColor(new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), alpha));
            g2.fill(new RoundRectangle2D.Float(barX, barY, barW, barH, 6, 6));

            if (m.borrowCount() > 0) {
                g2.setFont(UITheme.FONT_BOLD.deriveFont(11f));
                String valStr = String.valueOf(m.borrowCount());
                FontMetrics fm = g2.getFontMetrics();
                if (barH >= 20) {
                    g2.setColor(Color.WHITE);
                    g2.drawString(valStr, centerX - fm.stringWidth(valStr) / 2, barY + 14);
                } else {
                    g2.setColor(isDimmed ? UITheme.TEXT_MUTED : UITheme.PRIMARY);
                    g2.drawString(valStr, centerX - fm.stringWidth(valStr) / 2, barY - 4);
                }
            }

            g2.setFont(isFocused ? UITheme.FONT_BOLD : UITheme.FONT_SMALL);
            g2.setColor(isFocused ? UITheme.PRIMARY : UITheme.TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(m.dateLabel(), centerX - fm.stringWidth(m.dateLabel()) / 2, PAD_TOP + plotH + 18);

            float fineRatio = (m.fineRevenue() != null && maxFine.compareTo(BigDecimal.ZERO) > 0)
                    ? m.fineRevenue().divide(maxFine, 4, java.math.RoundingMode.HALF_UP).floatValue()
                    : 0f;
            polyX[i] = (int) centerX;
            polyY[i] = (int) (PAD_TOP + plotH - (fineRatio * (plotH - 22)));
        }

        g2.setColor(focusIdx >= 0 ? new Color(ACCENT_COLOR.getRed(), ACCENT_COLOR.getGreen(), ACCENT_COLOR.getBlue(), 140) : ACCENT_COLOR);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawPolyline(polyX, polyY, n);

        for (int i = 0; i < n; i++) {
            boolean isFocused = (focusIdx == i);
            int r = isFocused ? 5 : 4;
            g2.setColor(UITheme.CARD_BG);
            g2.fillOval(polyX[i] - r, polyY[i] - r, r * 2, r * 2);
            g2.setColor(isFocused ? UITheme.PRIMARY : ACCENT_COLOR);
            g2.drawOval(polyX[i] - r, polyY[i] - r, r * 2, r * 2);
        }

        if (hoveredIndex >= 0 && hoveredIndex < n) {
            drawDatatip(g2, w, metrics.get(hoveredIndex), polyX[hoveredIndex]);
        }

        g2.dispose();
    }

    private void drawMultiYAxes(Graphics2D g2, int w, int plotW, int plotH, int maxBorrow, BigDecimal maxFine) {
        g2.setFont(UITheme.FONT_SMALL.deriveFont(10f));
        FontMetrics fm = g2.getFontMetrics();
        int[] steps = {0, 50, 100};
        for (int pct : steps) {
            int y = PAD_TOP + plotH - (plotH - 16) * pct / 100;
            g2.setColor(UITheme.CARD_BORDER);
            g2.drawLine(PAD_LEFT, y, PAD_LEFT + plotW, y);

            String leftLabel = String.valueOf(maxBorrow * pct / 100);
            g2.setColor(UITheme.PRIMARY);
            g2.drawString(leftLabel, PAD_LEFT - fm.stringWidth(leftLabel) - 6, y + 4);

            long fineK = maxFine.multiply(BigDecimal.valueOf(pct)).divide(BigDecimal.valueOf(100000), 0, java.math.RoundingMode.HALF_UP).longValue();
            String rightLabel = fineK + "k";
            g2.setColor(ACCENT_COLOR);
            g2.drawString(rightLabel, w - PAD_RIGHT + 6, y + 4);
        }
    }

    private void drawDatatip(Graphics2D g2, int panelW, DailyMetric m, int anchorX) {
        String l1 = "Ngày: " + m.dateLabel();
        String l2 = "Lượt mượn: " + m.borrowCount();
        String l3 = "Tiền phạt: " + currencyFmt.format(m.fineRevenue() != null ? m.fineRevenue() : BigDecimal.ZERO);

        g2.setFont(UITheme.FONT_SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int boxW = Math.max(fm.stringWidth(l1), Math.max(fm.stringWidth(l2), fm.stringWidth(l3))) + 20;
        int boxH = 58;
        int boxX = anchorX + 10;
        if (boxX + boxW > panelW - 8) {
            boxX = anchorX - boxW - 10;
        }
        int boxY = PAD_TOP + 4;

        g2.setColor(new Color(31, 23, 32, 235));
        g2.fill(new RoundRectangle2D.Float(boxX, boxY, boxW, boxH, 10, 10));
        g2.setColor(Color.WHITE);
        g2.setFont(UITheme.FONT_BOLD.deriveFont(11f));
        g2.drawString(l1, boxX + 10, boxY + 17);
        g2.setFont(UITheme.FONT_SMALL.deriveFont(11f));
        g2.drawString(l2, boxX + 10, boxY + 34);
        g2.drawString(l3, boxX + 10, boxY + 50);
    }
}
