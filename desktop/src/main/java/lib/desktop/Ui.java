package lib.desktop;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Tiện ích giao diện Swing dùng chung: bảng xen kẽ màu + tô màu trạng thái, nút chính, hàng nhãn/ô nhập, panel gradient, hộp thoại. */
public final class Ui {
    public static final Color ACCENT = new Color(0x4F46E5), ACCENT2 = new Color(0x0D9488);

    public static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
    }

    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(30);
        t.setFillsViewportHeight(true);
        t.setShowVerticalLines(false);
        t.getTableHeader().setReorderingAllowed(false);
        Cell r = new Cell();
        t.setDefaultRenderer(Object.class, r);
        t.setDefaultRenderer(Number.class, r);
        t.setDefaultRenderer(Integer.class, r);
        return t;
    }

    /** Màu cho các giá trị trạng thái thường gặp (cột có tên "Trạng thái" hoặc "Lưu thông"). */
    private static Color statusColor(String s) {
        return switch (s) {
            case "Sẵn sàng cho mượn", "Đã trả", "Hoạt động", "Đang lưu hành" -> new Color(0x16A34A);
            case "Đang được mượn", "Đang mượn", "Chờ duyệt" -> new Color(0xD97706);
            case "Đặt trước", "Sẵn sàng nhận" -> new Color(0x2563EB);
            case "Quá hạn", "Bảo trì/Thanh lý", "Bị khóa", "Đã hủy", "Mất", "Ngừng phục vụ" -> new Color(0xDC2626);
            default -> null;
        };
    }

    private static class Cell extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            String s = v == null ? "" : v.toString();
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setHorizontalAlignment(v instanceof Number || s.endsWith(" đ") ? RIGHT : LEFT);
            if (!sel) {
                Color bg = t.getBackground();
                boolean darkBg = (bg.getRed() + bg.getGreen() + bg.getBlue()) / 3 < 128;
                setBackground(row % 2 == 1 ? (darkBg ? bg.brighter() : new Color(0xF6F7FC)) : bg);
                setForeground(t.getForeground());
                String h = t.getColumnName(col);
                if ("Trạng thái".equals(h) || "Lưu thông".equals(h)) {
                    Color c = statusColor(s);
                    if (c != null) { setForeground(c); setFont(getFont().deriveFont(Font.BOLD)); }
                }
            }
            return this;
        }
    }

    public static JButton primary(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT); b.setForeground(Color.WHITE); b.setFocusPainted(false);
        b.putClientProperty("JButton.buttonType", "roundRect");
        return b;
    }

    public static void addRow(JPanel p, int row, String label, JComponent comp) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4); g.gridy = row;
        g.gridx = 0; g.anchor = GridBagConstraints.WEST; p.add(new JLabel(label), g);
        g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; p.add(comp, g);
    }

    public static class GradientPanel extends JPanel {
        public GradientPanel(LayoutManager lm) { super(lm); setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), getHeight(), ACCENT2));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void info(Component p, String m)  { JOptionPane.showMessageDialog(p, m, "Thông báo", JOptionPane.INFORMATION_MESSAGE); }
    public static void warn(Component p, String m)  { JOptionPane.showMessageDialog(p, m, "Cảnh báo", JOptionPane.WARNING_MESSAGE); }
    public static void error(Component p, String m) { JOptionPane.showMessageDialog(p, m, "Lỗi", JOptionPane.ERROR_MESSAGE); }
    public static boolean confirm(Component p, String m) { return JOptionPane.showConfirmDialog(p, m, "Xác nhận", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION; }

    /** Hiển thị lỗi nghiệp vụ (BizException) bằng cảnh báo, lỗi hệ thống bằng hộp lỗi. */
    public static void fail(Component p, RuntimeException ex) {
        if (ex instanceof lib.core.BizException) warn(p, ex.getMessage()); else error(p, "Lỗi hệ thống:\n" + ex.getMessage());
    }
}
