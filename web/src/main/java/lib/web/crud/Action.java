package lib.web.crud;

/** Nút thao tác riêng trên mỗi dòng (ví dụ: Khóa/Mở khóa, Gia hạn thẻ). sql nhận 1 tham số là khóa chính của dòng. */
public final class Action {
    private final String id, label, sql, cssClass, confirm;
    public Action(String id, String label, String sql, String cssClass, String confirm) {
        this.id = id; this.label = label; this.sql = sql; this.cssClass = cssClass; this.confirm = confirm;
    }
    public String getId() { return id; }
    public String getLabel() { return label; }
    public String getSql() { return sql; }
    public String getCssClass() { return cssClass; }
    public String getConfirm() { return confirm; }
}
