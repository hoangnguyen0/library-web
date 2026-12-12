package lib.desktop;

import javax.swing.SwingUtilities;

/** Điểm khởi động ứng dụng Desktop dành cho Thủ thư tại quầy. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {              // mọi thao tác giao diện Swing chạy trên Event Dispatch Thread
            Theme.apply(false);
            new LoginFrame().setVisible(true);
        });
    }
}
