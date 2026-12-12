package lib.desktop;

import lib.core.AccountDao;
import lib.core.Models.Account;

import javax.swing.*;
import java.awt.*;

/** Đăng nhập của Thủ thư/Quản trị viên: kiểm tra tài khoản, mật khẩu và trạng thái hoạt động (Đang hoạt động / Bị khóa). */
public class LoginFrame extends JFrame {
    private final JTextField txtUser = new JTextField(20);
    private final JPasswordField txtPass = new JPasswordField(20);

    public LoginFrame() {
        super("Đăng nhập - Quản lý thư viện");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Ui.GradientPanel banner = new Ui.GradientPanel(new GridBagLayout());
        JLabel logo = new JLabel("📚", SwingConstants.CENTER); logo.setFont(logo.getFont().deriveFont(64f));
        JLabel name = new JLabel("Thư viện số", SwingConstants.CENTER); name.setFont(name.getFont().deriveFont(Font.BOLD, 28f)); name.setForeground(Color.WHITE);
        JLabel tag = new JLabel("<html><center>Quản lý mượn trả<br>tại quầy thư viện</center></html>", SwingConstants.CENTER); tag.setForeground(new Color(255, 255, 255, 210));
        GridBagConstraints g = new GridBagConstraints(); g.gridx = 0; g.insets = new Insets(4, 30, 4, 30);
        banner.add(logo, g); banner.add(name, g); banner.add(tag, g);
        banner.setPreferredSize(new Dimension(280, 380));

        JLabel title = new JLabel("Đăng nhập"); title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel sub = new JLabel("Dành cho Thủ thư và Quản trị viên"); sub.setForeground(Color.GRAY);
        txtUser.putClientProperty("JTextField.placeholderText", "Tên đăng nhập");
        txtPass.putClientProperty("JTextField.placeholderText", "Mật khẩu");
        txtPass.putClientProperty("JPasswordField.showRevealButton", true);
        JButton btn = Ui.primary("Đăng nhập"); btn.setPreferredSize(new Dimension(100, 40));
        JButton exit = new JButton("Thoát");

        JPanel form = new JPanel(new GridBagLayout()); form.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints f = new GridBagConstraints(); f.gridx = 0; f.fill = GridBagConstraints.HORIZONTAL; f.weightx = 1; f.insets = new Insets(5, 0, 5, 0);
        form.add(title, f); form.add(sub, f);
        f.insets = new Insets(18, 0, 5, 0); form.add(new JLabel("Tên đăng nhập"), f);
        f.insets = new Insets(0, 0, 5, 0);  form.add(txtUser, f);
        f.insets = new Insets(8, 0, 5, 0);  form.add(new JLabel("Mật khẩu"), f);
        f.insets = new Insets(0, 0, 5, 0);  form.add(txtPass, f);
        f.insets = new Insets(18, 0, 5, 0); form.add(btn, f);
        f.insets = new Insets(0, 0, 0, 0);  form.add(exit, f);

        JPanel root = new JPanel(new BorderLayout()); root.add(banner, BorderLayout.WEST); root.add(form, BorderLayout.CENTER);
        setContentPane(root);
        btn.addActionListener(e -> doLogin());
        exit.addActionListener(e -> System.exit(0));
        getRootPane().setDefaultButton(btn);
        pack(); setResizable(false); setLocationRelativeTo(null);
    }

    private void doLogin() {
        String u = txtUser.getText().trim(), p = new String(txtPass.getPassword());
        if (u.isEmpty() || p.isEmpty()) { Ui.warn(this, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu."); return; }
        try {
            Account a = AccountDao.login(u, p);
            if (a == null) Ui.error(this, "Sai tên đăng nhập hoặc mật khẩu.");
            else if (!a.active()) Ui.error(this, "Tài khoản đang ở trạng thái «Bị khóa». Vui lòng liên hệ quản trị viên.");
            else { new MainFrame(a).setVisible(true); dispose(); }
        } catch (RuntimeException ex) {
            Ui.error(this, "Không kết nối được CSDL SQL Server:\n" + ex.getMessage() + "\n\nKiểm tra SQL Server đã chạy, đã bật TCP/IP và cấu hình trong db.properties.");
        }
    }
}
