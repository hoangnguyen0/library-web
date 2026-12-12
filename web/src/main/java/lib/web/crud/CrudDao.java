package lib.web.crud;

import lib.core.Db;
import lib.core.Sec;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

/** Truy cập dữ liệu dùng chung cho mọi Module CRUD: liệt kê, tìm, đọc 1 dòng, kiểm tra, lưu, xóa. */
public final class CrudDao {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^0\\d{9,10}$");

    public static List<Map<String, Object>> list(Module m, String q) {
        StringBuilder sql = new StringBuilder(m.getListSql());
        List<Object> p = new ArrayList<>();
        if (q != null && !q.isBlank() && m.getSearchExprs().length > 0) {
            sql.append(" WHERE (");
            for (int i = 0; i < m.getSearchExprs().length; i++) {
                sql.append(i > 0 ? " OR " : "").append(m.getSearchExprs()[i]).append(" LIKE ?");
                p.add("%" + q.trim() + "%");
            }
            sql.append(")");
        }
        sql.append(" ORDER BY ").append(m.getOrderBy());
        return Db.rows(sql.toString(), p.toArray());
    }

    public static Map<String, Object> find(Module m, int id) {
        return Db.row("SELECT * FROM " + m.getTable() + " WHERE " + m.getPk() + " = ?", id);
    }

    /** Dữ liệu cho các ô chọn: tên ô -> danh sách {giá trị, nhãn}. */
    public static Map<String, List<String[]>> lookups(Module m) {
        Map<String, List<String[]>> out = new HashMap<>();
        for (Field f : m.getFields())
            if ("lookup".equals(f.getType()))
                out.put(f.getName(), Db.query(f.getLookupSql(), rs -> new String[]{rs.getString(1), rs.getString(2)}));
        return out;
    }

    /**
     * Chuyển dữ liệu form (chuỗi) sang kiểu đúng và kiểm tra. Kết quả đưa vào out.
     * @return thông báo lỗi đầu tiên, hoặc null nếu hợp lệ
     */
    public static String parse(Module m, Map<String, String> raw, int id, Map<String, Object> out) {
        for (Field f : m.getFields()) {
            String name = f.getName(), type = f.getType(), s = raw.get(name) == null ? "" : raw.get(name).trim();
            String label = f.getLabel();
            if ("checkbox".equals(type)) { out.put(name, raw.get(name) != null); continue; }
            if (s.isEmpty()) {
                if (f.isRequired() && !"password".equals(type)) return label + " không được để trống.";
                out.put(name, null);
                continue;
            }
            if (f.getMax() > 0 && s.length() > f.getMax()) return label + " tối đa " + f.getMax() + " ký tự.";
            try {
                switch (type) {
                    case "int" -> { long v = Long.parseLong(s); if (v < f.getMin() || v > f.getMaxVal()) return label + " phải từ " + (f.getMin() == Integer.MIN_VALUE ? "..." : f.getMin()) + " đến " + (f.getMaxVal() == Integer.MAX_VALUE ? "..." : f.getMaxVal()) + "."; out.put(name, v); }
                    case "money" -> { BigDecimal v = new BigDecimal(s); if (v.signum() < 0) return label + " không được âm."; out.put(name, v); }
                    case "date" -> out.put(name, java.sql.Date.valueOf(s));
                    case "email" -> { if (!EMAIL.matcher(s).matches()) return "Email không hợp lệ."; out.put(name, s); }
                    case "phone" -> { if (!PHONE.matcher(s).matches()) return "Số điện thoại không hợp lệ (bắt đầu bằng 0, 10-11 chữ số)."; out.put(name, s); }
                    case "password" -> { if (s.length() < 6) return label + " phải có ít nhất 6 ký tự."; out.put(name, s); }
                    default -> out.put(name, s);
                }
            } catch (IllegalArgumentException e) { return label + " không đúng định dạng."; }
            if (f.getRegex() != null && !Pattern.matches(f.getRegex(), s)) return f.getRegexMessage() != null ? f.getRegexMessage() : label + " không hợp lệ.";
        }
        m.getPrepare().accept(out, id);                       // tự sinh mã, mật khẩu mặc định...
        for (Field f : m.getFields()) {
            if ("password".equals(f.getType()) && id == 0 && f.isRequired() && out.get(f.getName()) == null) return f.getLabel() + " không được để trống.";
            if (f.isRequired() && out.get(f.getName()) == null && !"password".equals(f.getType())) return f.getLabel() + " không được để trống.";
        }
        for (Field f : m.getFields()) {                       // kiểm tra trùng giá trị duy nhất
            Object v = out.get(f.getName());
            if (f.isUnique() && v != null && Db.num("SELECT COUNT(*) FROM " + m.getTable() + " WHERE " + f.getName() + " = ? AND " + m.getPk() + " <> ?", v, id) > 0)
                return f.getLabel() + " «" + v + "» đã tồn tại.";
        }
        return m.getValidator().check(out, id);
    }

    /** Thêm (id = 0) hoặc cập nhật. Mật khẩu để trống khi sửa => giữ nguyên mật khẩu cũ. Trả về khóa chính. */
    public static int save(Module m, int id, Map<String, Object> v) {
        List<String> cols = new ArrayList<>();
        List<Object> vals = new ArrayList<>();
        for (Field f : m.getFields()) {
            Object val = v.get(f.getName());
            if ("password".equals(f.getType())) { if (val == null) continue; val = Sec.sha256(val.toString()); }
            if (id == 0 && val == null) continue;             // để CSDL dùng giá trị mặc định
            cols.add(f.getName());
            vals.add(val);
        }
        if (id == 0) {
            String ph = String.join(",", Collections.nCopies(cols.size(), "?"));
            return Db.insert("INSERT INTO " + m.getTable() + "(" + String.join(",", cols) + ") VALUES (" + ph + ")", vals.toArray());
        }
        StringBuilder sql = new StringBuilder("UPDATE " + m.getTable() + " SET ");
        for (int i = 0; i < cols.size(); i++) sql.append(i > 0 ? ", " : "").append(cols.get(i)).append(" = ?");
        vals.add(id);
        Db.update(sql.append(" WHERE ").append(m.getPk()).append(" = ?").toString(), vals.toArray());
        return id;
    }

    public static void delete(Module m, int id) { Db.update("DELETE FROM " + m.getTable() + " WHERE " + m.getPk() + " = ?", id); }
}
