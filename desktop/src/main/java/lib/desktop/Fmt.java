package lib.desktop;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Định dạng hiển thị: ngày, giờ, tiền. Nhận cả java.sql.Date / Timestamp (từ Map kết quả truy vấn) lẫn kiểu java.time. */
public final class Fmt {
    public static final String LIB = "THƯ VIỆN TRUNG TÂM";
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd/MM/yyyy"), DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static String date(Object o) {
        if (o == null) return "";
        if (o instanceof java.sql.Timestamp t) return t.toLocalDateTime().format(D);
        if (o instanceof java.sql.Date d) return d.toLocalDate().format(D);
        if (o instanceof LocalDate d) return d.format(D);
        return o.toString();
    }
    public static String dateTime(Object o) {
        if (o == null) return "";
        if (o instanceof java.sql.Timestamp t) return t.toLocalDateTime().format(DT);
        if (o instanceof LocalDateTime t) return t.format(DT);
        return date(o);
    }
    public static String money(Object o) {
        if (o == null) return "0 đ";
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(o instanceof Number n ? new BigDecimal(n.toString()) : new BigDecimal(o.toString())) + " đ";
    }
    public static int i(Object o) { return o == null ? 0 : ((Number) o).intValue(); }
    public static long l(Object o) { return o == null ? 0 : ((Number) o).longValue(); }
    public static String s(Object o) { return o == null ? "" : o.toString(); }
    public static String esc(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>"); }
}
