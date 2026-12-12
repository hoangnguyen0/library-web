package lib.core;

import lib.core.Models.Account;
import java.util.List;
import java.util.Map;

/** Tài khoản nhân viên: đăng nhập, đổi mật khẩu. (CRUD tài khoản do Web quản trị xử lý bằng module CRUD chung.) */
public final class AccountDao {
    /** Trả về tài khoản nếu đúng username + mật khẩu (kể cả đã bị khóa - nơi gọi kiểm tra active). */
    public static Account login(String username, String password) {
        return Db.one("SELECT MaTK, Username, HoTen, VaiTro, HoatDong FROM TaiKhoan WHERE Username = ? AND MatKhau = ?",
                rs -> new Account(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getBoolean(5)),
                username, Sec.sha256(password));
    }
    public static Account byId(int id) {
        return Db.one("SELECT MaTK, Username, HoTen, VaiTro, HoatDong FROM TaiKhoan WHERE MaTK = ?",
                rs -> new Account(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getBoolean(5)), id);
    }
    /** Đổi mật khẩu; trả về false nếu mật khẩu cũ sai. */
    public static boolean changePassword(Account a, String oldPw, String newPw) {
        if (login(a.username(), oldPw) == null) return false;
        Db.update("UPDATE TaiKhoan SET MatKhau = ? WHERE MaTK = ?", Sec.sha256(newPw), a.id());
        return true;
    }
    public static List<Map<String, Object>> all() {
        return Db.rows("SELECT MaTK AS id, Username AS username, HoTen AS name, VaiTro AS role, HoatDong AS active FROM TaiKhoan ORDER BY MaTK");
    }
}
