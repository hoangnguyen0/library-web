package lib.web.crud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Mô tả 1 ô nhập của biểu mẫu CRUD (tên = tên cột trong CSDL). Dùng kiểu "builder" để khai báo gọn. */
public final class Field {
    private final String name, label, type;       // type: text, textarea, int, money, date, select, lookup, checkbox, email, phone, password
    private boolean required, unique;
    private int max, min = Integer.MIN_VALUE, maxVal = Integer.MAX_VALUE;
    private String regex, regexMessage, help, lookupSql;
    private final List<String[]> options = new ArrayList<>();   // {giá trị, nhãn}
    private Supplier<String> def;                                // giá trị mặc định khi thêm mới

    private Field(String name, String label, String type) { this.name = name; this.label = label; this.type = type; }

    public static Field text(String n, String l)      { return new Field(n, l, "text"); }
    public static Field textarea(String n, String l)  { return new Field(n, l, "textarea"); }
    public static Field integer(String n, String l)   { return new Field(n, l, "int"); }
    public static Field money(String n, String l)     { return new Field(n, l, "money"); }
    public static Field date(String n, String l)      { return new Field(n, l, "date"); }
    public static Field email(String n, String l)     { return new Field(n, l, "email"); }
    public static Field phone(String n, String l)     { return new Field(n, l, "phone"); }
    public static Field password(String n, String l)  { return new Field(n, l, "password"); }
    public static Field checkbox(String n, String l)  { return new Field(n, l, "checkbox"); }
    /** Danh sách chọn cố định: mỗi phần tử "giá trị|nhãn" (hoặc chỉ "giá trị"). */
    public static Field select(String n, String l, String... opts) {
        Field f = new Field(n, l, "select");
        for (String o : opts) { String[] p = o.split("\\|", 2); f.options.add(new String[]{p[0], p.length > 1 ? p[1] : p[0]}); }
        return f;
    }
    /** Danh sách chọn lấy từ CSDL: câu SQL trả về 2 cột (giá trị, nhãn). */
    public static Field lookup(String n, String l, String sql) { Field f = new Field(n, l, "lookup"); f.lookupSql = sql; return f; }

    public Field req()                 { this.required = true; return this; }
    public Field unique()              { this.unique = true; return this; }
    public Field max(int v)            { this.max = v; return this; }
    public Field range(int lo, int hi) { this.min = lo; this.maxVal = hi; return this; }
    public Field regex(String re, String msg) { this.regex = re; this.regexMessage = msg; return this; }
    public Field help(String h)        { this.help = h; return this; }
    public Field def(Supplier<String> s) { this.def = s; return this; }
    public Field def(String s)         { this.def = () -> s; return this; }

    public String getName() { return name; }
    public String getLabel() { return label; }
    public String getType() { return type; }
    public boolean isRequired() { return required; }
    public boolean isUnique() { return unique; }
    public int getMax() { return max; }
    public int getMin() { return min; }
    public int getMaxVal() { return maxVal; }
    public String getRegex() { return regex; }
    public String getRegexMessage() { return regexMessage; }
    public String getHelp() { return help; }
    public String getLookupSql() { return lookupSql; }
    public List<String[]> getOptions() { return options; }
    public String getInitial() { return def == null ? "" : def.get(); }
    public boolean isWide() { return "textarea".equals(type); }
}
