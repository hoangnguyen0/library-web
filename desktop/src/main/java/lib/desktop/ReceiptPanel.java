package lib.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Phiếu/biên lai tự vẽ (Graphics2D): tiêu đề gradient, thông tin chung 2 cột, bảng danh sách tài liệu, các dòng tổng và chân trang.
 * Cùng một hình ảnh được dùng để xem, in ra máy in và xuất PDF.
 */
public class ReceiptPanel extends JPanel {
    private static final int W = 760, M = 30;
    private final String title, footer;
    private final List<String[]> kv, rows, totals;
    private final String[] cols;
    private final double[] weights;
    private final int kvRows;

    public ReceiptPanel(String title, List<String[]> kv, String[] cols, double[] weights, List<String[]> rows, List<String[]> totals, String footer) {
        this.title = title; this.kv = kv; this.cols = cols; this.weights = weights; this.rows = rows; this.totals = totals; this.footer = footer;
        this.kvRows = (kv.size() + 1) / 2;
        setPreferredSize(new Dimension(W, 120 + kvRows * 46 + 40 + rows.size() * 30 + 24 + totals.size() * 28 + 90));
        setSize(getPreferredSize());
        setBackground(new Color(0xE9ECF8));
    }

    /** Vẽ ra ảnh (scale lần) để xuất PDF. */
    public BufferedImage toImage(double scale) {
        BufferedImage img = new BufferedImage((int) (getWidth() * scale), (int) (getHeight() * scale), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics(); g.scale(scale, scale); printAll(g); g.dispose();
        return img;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(getBackground()); g.fillRect(0, 0, getWidth(), getHeight());
        int x = 12, y = 12, w = W - 24, h = getHeight() - 24;
        RoundRectangle2D card = new RoundRectangle2D.Float(x, y, w, h, 24, 24);
        g.setColor(Color.WHITE); g.fill(card);

        // Tiêu đề
        Shape old = g.getClip(); g.setClip(card);
        g.setPaint(new GradientPaint(x, y, Ui.ACCENT, x + w, y + 90, Ui.ACCENT2)); g.fillRect(x, y, w, 90); g.setClip(old);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 17)); g.drawString(Fmt.LIB, x + M, y + 36);
        g.setFont(new Font("Segoe UI", Font.BOLD, 24)); g.drawString(title, x + M, y + 70);

        // Thông tin chung (2 cột)
        int yy = y + 90 + 30;
        for (int i = 0; i < kv.size(); i++) {
            int cx = x + M + (i % 2) * (w / 2 - 10), cy = yy + (i / 2) * 46;
            g.setColor(new Color(0x9CA3AF)); g.setFont(new Font("Segoe UI", Font.BOLD, 11)); g.drawString(kv.get(i)[0].toUpperCase(), cx, cy);
            g.setColor(new Color(0x111827)); g.setFont(new Font("Segoe UI", Font.BOLD, 14));
            g.drawString(fit(g, kv.get(i)[1], w / 2 - M - 10), cx, cy + 20);
        }
        yy += kvRows * 46 + 10;

        // Bảng
        int tw = w - 2 * M; double sum = 0; for (double v : weights) sum += v;
        int[] cw = new int[cols.length]; for (int i = 0; i < cols.length; i++) cw[i] = (int) (tw * weights[i] / sum);
        g.setColor(new Color(0xF1F5F9)); g.fillRoundRect(x + M - 6, yy - 20, tw + 12, 28, 8, 8);
        g.setFont(new Font("Segoe UI", Font.BOLD, 12)); g.setColor(new Color(0x475569));
        int cx = x + M;
        for (int i = 0; i < cols.length; i++) { g.drawString(cols[i], cx, yy); cx += cw[i]; }
        yy += 30;
        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        for (int r = 0; r < rows.size(); r++) {
            if (r % 2 == 1) { g.setColor(new Color(0xF8FAFC)); g.fillRect(x + M - 6, yy - 19, tw + 12, 30); }
            g.setColor(new Color(0x1F2937)); cx = x + M;
            for (int i = 0; i < cols.length; i++) {
                String s = rows.get(r)[i];
                if (i == cols.length - 1 || s.endsWith(" đ")) g.drawString(fit(g, s, cw[i] - 6), cx + cw[i] - 6 - g.getFontMetrics().stringWidth(fit(g, s, cw[i] - 6)), yy);   // căn phải cột tiền
                else g.drawString(fit(g, s, cw[i] - 10), cx, yy);
                cx += cw[i];
            }
            yy += 30;
        }
        g.setColor(new Color(0xCBD5E1)); g.drawLine(x + M, yy - 14, x + w - M, yy - 14);
        yy += 10;

        // Các dòng tổng
        for (String[] t : totals) {
            boolean last = t == totals.get(totals.size() - 1);
            g.setFont(new Font("Segoe UI", last ? Font.BOLD : Font.PLAIN, last ? 16 : 13));
            g.setColor(last ? Ui.ACCENT : new Color(0x374151));
            g.drawString(t[0], x + M + tw / 2, yy);
            g.drawString(t[1], x + w - M - g.getFontMetrics().stringWidth(t[1]), yy);
            yy += 28;
        }
        g.setColor(new Color(0x9CA3AF)); g.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        g.drawString(footer, x + M, y + h - 32);
        g.dispose();
    }

    private String fit(Graphics2D g, String s, int maxW) {
        FontMetrics fm = g.getFontMetrics();
        if (s == null) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        while (s.length() > 1 && fm.stringWidth(s + "…") > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
