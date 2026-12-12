package lib.core;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/**
 * Truy cập SQL Server bằng JDBC thuần. Mọi câu lệnh dùng PreparedStatement (chống SQL Injection).
 * Cấu hình đọc theo thứ tự ưu tiên: -D... > biến môi trường DB_URL/DB_USER/DB_PASSWORD > db.properties.
 */
public final class Db {
    private static final Properties CFG = new Properties();
    static {
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
            if (in != null) CFG.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception ignored) { }
        try { Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver"); } catch (ClassNotFoundException ignored) { }
    }
    private static String cfg(String key) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key.toUpperCase().replace('.', '_'));
        return v != null ? v : CFG.getProperty(key);
    }

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(cfg("db.url"), cfg("db.user"), cfg("db.password"));
    }

    @FunctionalInterface public interface Mapper<T> { T map(ResultSet rs) throws SQLException; }
    @FunctionalInterface public interface Work<T> { T run(Connection c) throws SQLException; }

    /** Lỗi CSDL, giữ mã lỗi SQL Server (2601/2627 = trùng khóa, 547 = vi phạm khóa ngoại). */
    public static class DbException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public final int code;
        public DbException(SQLException e) { super(e.getMessage(), e); this.code = e.getErrorCode(); }
        public boolean isDuplicate() { return code == 2601 || code == 2627; }
        public boolean isInUse() { return code == 547; }
    }

    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
    }

    /* ---------- Phiên bản dùng chung một Connection (bên trong giao dịch) ---------- */
    public static <T> List<T> query(Connection c, String sql, Mapper<T> m, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> l = new ArrayList<>();
                while (rs.next()) l.add(m.map(rs));
                return l;
            }
        }
    }
    public static <T> T one(Connection c, String sql, Mapper<T> m, Object... p) throws SQLException {
        List<T> l = query(c, sql, m, p);
        return l.isEmpty() ? null : l.get(0);
    }
    public static int update(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) { bind(ps, p); return ps.executeUpdate(); }
    }
    /** INSERT và trả về khóa tự tăng. */
    public static int insert(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); return rs.getInt(1); }
        }
    }
    public static long num(Connection c, String sql, Object... p) throws SQLException {
        BigDecimal v = one(c, sql, rs -> rs.getBigDecimal(1), p);
        return v == null ? 0 : v.longValue();
    }

    /* ---------- Phiên bản tự mở/đóng kết nối ---------- */
    public static <T> List<T> query(String sql, Mapper<T> m, Object... p) {
        try (Connection c = open()) { return query(c, sql, m, p); } catch (SQLException e) { throw new DbException(e); }
    }
    public static <T> T one(String sql, Mapper<T> m, Object... p) {
        List<T> l = query(sql, m, p);
        return l.isEmpty() ? null : l.get(0);
    }
    public static int update(String sql, Object... p) {
        try (Connection c = open()) { return update(c, sql, p); } catch (SQLException e) { throw new DbException(e); }
    }
    public static int insert(String sql, Object... p) {
        try (Connection c = open()) { return insert(c, sql, p); } catch (SQLException e) { throw new DbException(e); }
    }
    public static long num(String sql, Object... p) {
        try (Connection c = open()) { return num(c, sql, p); } catch (SQLException e) { throw new DbException(e); }
    }

    /** Mỗi dòng là Map (tên cột/bí danh -> giá trị). Dùng cho danh sách hiển thị, báo cáo và JSON. */
    public static Mapper<Map<String, Object>> MAP = rs -> {
        ResultSetMetaData md = rs.getMetaData();
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 1; i <= md.getColumnCount(); i++) m.put(md.getColumnLabel(i), rs.getObject(i));
        return m;
    };
    public static List<Map<String, Object>> rows(String sql, Object... p) { return query(sql, MAP, p); }
    public static List<Map<String, Object>> rows(Connection c, String sql, Object... p) throws SQLException { return query(c, sql, MAP, p); }
    public static Map<String, Object> row(String sql, Object... p) { return one(sql, MAP, p); }

    /** Chạy nhiều lệnh trong MỘT giao dịch: thành công thì commit, có lỗi thì rollback toàn bộ. */
    public static <T> T tx(Work<T> w) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                T r = w.run(c);
                c.commit();
                return r;
            } catch (SQLException e) { c.rollback(); throw new DbException(e); }
            catch (RuntimeException e) { c.rollback(); throw e; }
        } catch (SQLException e) { throw new DbException(e); }
    }
}
