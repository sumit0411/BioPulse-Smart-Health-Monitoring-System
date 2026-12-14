package ui;

import model.TriageStatus;
import model.VitalRecord;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;

/** Custom-painted line chart (Graphics2D, no libraries): heart rate (left axis) and SpO2 (right axis). */
class TrendChartPanel extends JPanel {
    private static final int MAX_POINTS = 60;
    private final Deque<VitalRecord> points = new ArrayDeque<>();

    TrendChartPanel() {
        setBackground(UiTheme.CARD);
        setBorder(BorderFactory.createLineBorder(new Color(0xD5, 0xDC, 0xE3)));
        setPreferredSize(new Dimension(600, 220));
    }

    void setAll(Collection<VitalRecord> records) {
        points.clear();
        for (VitalRecord r : records) add(r, false);
        repaint();
    }

    void add(VitalRecord r, boolean repaintNow) {
        if (r.getStatus() == TriageStatus.NO_SIGNAL) return;
        points.addLast(r);
        if (points.size() > MAX_POINTS) points.removeFirst();
        if (repaintNow) repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        int l = 46, r = 46, t = 28, b = 24;
        int pw = w - l - r, ph = h - t - b;

        g.setFont(UiTheme.LABEL);
        g.setColor(UiTheme.NAVY);
        g.drawString("Live trend (last " + MAX_POINTS + " readings)", l, 16);
        g.setColor(UiTheme.RED);  g.drawString("-- Heart rate (BPM)", w - 250, 16);
        g.setColor(UiTheme.BLUE); g.drawString("-- SpO2 (%)", w - 110, 16);

        // grid + axes labels
        for (int i = 0; i <= 4; i++) {
            int y = t + ph * i / 4;
            g.setColor(new Color(0xE6, 0xEA, 0xEE));
            g.drawLine(l, y, l + pw, y);
            g.setColor(UiTheme.RED);
            g.drawString(String.valueOf(180 - 35 * i), 8, y + 4);      // 180..40
            g.setColor(UiTheme.BLUE);
            g.drawString(String.valueOf(100 - 5 * i), l + pw + 8, y + 4); // 100..80
        }
        if (points.size() < 2) {
            g.setColor(UiTheme.GREY);
            g.drawString("Waiting for data...", l + pw / 2 - 45, t + ph / 2);
            g.dispose();
            return;
        }
        Path2D hr = new Path2D.Double(), ox = new Path2D.Double();
        int n = points.size(), i = 0;
        for (VitalRecord rec : points) {
            double x = l + pw * (double) i / (MAX_POINTS - 1);
            double yh = t + ph * (1 - (clamp(rec.getBpm(), 40, 180) - 40) / 140.0);
            double yo = t + ph * (1 - (clamp(rec.getSpo2(), 80, 100) - 80) / 20.0);
            if (i == 0) { hr.moveTo(x, yh); ox.moveTo(x, yo); } else { hr.lineTo(x, yh); ox.lineTo(x, yo); }
            i++;
        }
        g.setStroke(new BasicStroke(2f));
        g.setColor(UiTheme.RED);  g.draw(hr);
        g.setColor(UiTheme.BLUE); g.draw(ox);
        // mark emergency points
        i = 0;
        for (VitalRecord rec : points) {
            if (rec.getStatus().isEmergency()) {
                double x = l + pw * (double) i / (MAX_POINTS - 1);
                double yh = t + ph * (1 - (clamp(rec.getBpm(), 40, 180) - 40) / 140.0);
                g.setColor(UiTheme.RED);
                g.fillOval((int) x - 5, (int) yh - 5, 10, 10);
            }
            i++;
        }
        g.dispose();
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
