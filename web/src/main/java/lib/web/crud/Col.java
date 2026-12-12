package lib.web.crud;

/** Cột hiển thị trong bảng danh sách. kind: text, date, money, bool, badge, num. */
public final class Col {
    private final String label, key, kind;
    public Col(String label, String key, String kind) { this.label = label; this.key = key; this.kind = kind; }
    public static Col of(String label, String key) { return new Col(label, key, "text"); }
    public static Col of(String label, String key, String kind) { return new Col(label, key, kind); }
    public String getLabel() { return label; }
    public String getKey() { return key; }
    public String getKind() { return kind; }
}
