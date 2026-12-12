package lib.web.crud;

import lib.core.Models.Account;
import java.util.*;
import java.util.function.BiConsumer;

/** Cấu hình 1 chức năng CRUD: bảng, khóa chính, ô nhập, cột hiển thị, nút riêng và các quy tắc kiểm tra bổ sung. */
public final class Module {
    /** Kiểm tra nghiệp vụ trước khi lưu. Trả về thông báo lỗi hoặc null nếu hợp lệ. id = 0 khi thêm mới. */
    @FunctionalInterface public interface Validator { String check(Map<String, Object> values, int id); }
    /** Chặn thao tác nguy hiểm (xóa/khóa chính mình...). values = dữ liệu đã kiểm tra khi lưu (null với xóa/nút riêng). */
    @FunctionalInterface public interface Guard { String check(String action, int id, Account me, Map<String, Object> values); }

    private final String key, title, icon, table, pk, listSql, orderBy;
    private final String[] searchExprs;
    private final List<Field> fields = new ArrayList<>();
    private final List<Col> cols = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();
    private Validator validator = (v, id) -> null;
    private Guard guard = (a, id, me, v) -> null;
    private BiConsumer<Map<String, Object>, Integer> prepare = (v, id) -> { };   // chỉnh giá trị trước khi lưu (tự sinh mã...)
    private boolean canDelete = true;
    private String note;

    public Module(String key, String title, String icon, String table, String pk, String listSql, String orderBy, String... searchExprs) {
        this.key = key; this.title = title; this.icon = icon; this.table = table; this.pk = pk;
        this.listSql = listSql; this.orderBy = orderBy; this.searchExprs = searchExprs;
    }
    public Module fields(Field... f) { fields.addAll(Arrays.asList(f)); return this; }
    public Module cols(Col... c) { cols.addAll(Arrays.asList(c)); return this; }
    public Module action(Action a) { actions.add(a); return this; }
    public Module validator(Validator v) { this.validator = v; return this; }
    public Module guard(Guard g) { this.guard = g; return this; }
    public Module prepare(BiConsumer<Map<String, Object>, Integer> p) { this.prepare = p; return this; }
    public Module noDelete() { this.canDelete = false; return this; }
    public Module note(String n) { this.note = n; return this; }

    public String getKey() { return key; }
    public String getTitle() { return title; }
    public String getIcon() { return icon; }
    public String getTable() { return table; }
    public String getPk() { return pk; }
    public String getListSql() { return listSql; }
    public String getOrderBy() { return orderBy; }
    public String[] getSearchExprs() { return searchExprs; }
    public List<Field> getFields() { return fields; }
    public List<Col> getCols() { return cols; }
    public List<Action> getActions() { return actions; }
    public Validator getValidator() { return validator; }
    public Guard getGuard() { return guard; }
    public BiConsumer<Map<String, Object>, Integer> getPrepare() { return prepare; }
    public boolean isCanDelete() { return canDelete; }
    public String getNote() { return note; }
}
