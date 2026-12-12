package lib.desktop;

import javax.swing.*;
import java.awt.*;

/** Giao diện sáng/tối bằng FlatLaf (gọi qua reflection nên vẫn chạy với giao diện hệ điều hành nếu thiếu thư viện). */
public final class Theme {
    public static boolean dark = false;

    public static void apply(boolean useDark) {
        dark = useDark;
        try {
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));
            UIManager.put("Button.arc", 12); UIManager.put("Component.arc", 10); UIManager.put("TextComponent.arc", 10);
            UIManager.put("ScrollBar.thumbArc", 999); UIManager.put("ScrollBar.width", 12);
            UIManager.put("TableHeader.font", new Font("Segoe UI", Font.BOLD, 13));
            UIManager.put("@accentColor", Ui.ACCENT);
            Class.forName(useDark ? "com.formdev.flatlaf.FlatDarkLaf" : "com.formdev.flatlaf.FlatLightLaf").getMethod("setup").invoke(null);
        } catch (Throwable ex) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        }
        for (Window w : Window.getWindows()) SwingUtilities.updateComponentTreeUI(w);
    }
}
