package lib.desktop;

import lib.core.AccountDao;
import lib.core.LoanService;
import lib.core.Models.Account;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/** Cửa sổ chính: thanh tiêu đề (thống kê ca làm việc, đổi mật khẩu, sáng/tối, đăng xuất) và 4 tab nghiệp vụ. */
public class MainFrame extends JFrame {
    private final Account user;
    private final JLabel lblShift = new JLabel(" ");

    public MainFrame(Account user) {
        super("Quản lý thư viện - " + Fmt.LIB);
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1380, 860);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(tabs.getFont().deriveFont(Font.BOLD, 14f));
        HistoryPanel history = new HistoryPanel(user, this);
        BorrowPanel borrow = new BorrowPanel(user, this, this::refreshShift);
        ReturnPanel ret = new ReturnPanel(user, this, this::refreshShift);
        tabs.addTab("🔎  Tra cứu tài liệu", new DocPanel());
        tabs.addTab("📤  Lập phiếu mượn", borrow);
        tabs.addTab("📥  Trả & Gia hạn", ret);
        tabs.addTab("🧾  Lịch sử mượn trả", history);
        tabs.addChangeListener(e -> { if (tabs.getSelectedComponent() == history) history.reload(); });

        getContentPane().add(buildHeader(), BorderLayout.NORTH);
        getContentPane().add(tabs, BorderLayout.CENTER);
        refreshShift();
    }

    private JComponent buildHeader() {
        Ui.GradientPanel bar = new Ui.GradientPanel(new BorderLayout(12, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel brand = new JLabel("📚  Thư viện số"); brand.setFont(brand.getFont().deriveFont(Font.BOLD, 20f)); brand.setForeground(Color.WHITE);
        JLabel who = new JLabel(user.name() + "  ·  " + user.roleName()); who.setForeground(Color.WHITE);
        lblShift.setForeground(new Color(255, 255, 255, 220));
        JPanel info = new JPanel(new GridLayout(2, 1)); info.setOpaque(false); info.add(who); info.add(lblShift);
        JButton pass = new JButton("🔑 Đổi mật khẩu"), theme = new JButton("🌙 Sáng/Tối"), out = new JButton("Đăng xuất");
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); right.setOpaque(false);
        for (JButton b : new JButton[]{pass, theme, out}) { b.setFocusPainted(false); right.add(b); }
        bar.add(brand, BorderLayout.WEST); bar.add(info, BorderLayout.CENTER); bar.add(right, BorderLayout.EAST);
        pass.addActionListener(e -> changePassword());
        theme.addActionListener(e -> Theme.apply(!Theme.dark));
        out.addActionListener(e -> { if (Ui.confirm(this, "Bạn có chắc muốn đăng xuất?")) { dispose(); new LoginFrame().setVisible(true); } });
        return bar;
    }

    /** Cập nhật "Ca làm việc hôm nay: X lượt mượn, Y lượt trả" do thủ thư này xử lý. */
    public void refreshShift() {
        try {
            Map<String, Object> s = LoanService.shiftStats(user.id());
            lblShift.setText("Ca hôm nay: " + Fmt.i(s.get("borrowed")) + " lượt mượn · " + Fmt.i(s.get("returned")) + " lượt trả đã xử lý");
        } catch (RuntimeException ex) { lblShift.setText(" "); }
    }

    private void changePassword() {
        JPasswordField o = new JPasswordField(), n = new JPasswordField(), c = new JPasswordField();
        JPanel p = new JPanel(new GridBagLayout());
        Ui.addRow(p, 0, "Mật khẩu hiện tại:", o); Ui.addRow(p, 1, "Mật khẩu mới (≥ 6 ký tự):", n); Ui.addRow(p, 2, "Nhập lại mật khẩu mới:", c);
        if (JOptionPane.showConfirmDialog(this, p, "Đổi mật khẩu", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String ov = new String(o.getPassword()), nv = new String(n.getPassword());
        if (nv.length() < 6) { Ui.warn(this, "Mật khẩu mới phải có ít nhất 6 ký tự."); return; }
        if (!nv.equals(new String(c.getPassword()))) { Ui.warn(this, "Mật khẩu nhập lại không khớp."); return; }
        try {
            if (AccountDao.changePassword(user, ov, nv)) Ui.info(this, "Đã đổi mật khẩu thành công."); else Ui.error(this, "Mật khẩu hiện tại không đúng.");
        } catch (RuntimeException ex) { Ui.fail(this, ex); }
    }
}
