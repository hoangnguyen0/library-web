package lib.core;

import lib.core.Models.Reader;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Độc giả & thẻ thư viện: tra cứu, đăng ký thẻ mới tại quầy, hạn mức, cập nhật liên hệ, mật khẩu cổng độc giả. */
public final class ReaderDao {
    private static Reader map(ResultSet rs) throws SQLException {
        Date b = rs.getDate("NgaySinh");
        return new Reader(rs.getInt("MaDG"), rs.getString("MaThe"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                rs.getString("Email"), rs.getString("LoaiDocGia"), rs.getDate("NgayHetHan").toLocalDate(), rs.getString("TrangThaiThe"),
                b == null ? null : b.toLocalDate(), rs.getString("GioiTinh"), rs.getDate("NgayCapThe").toLocalDate());
    }
    private static final String SEL = "SELECT * FROM DocGia ";

    public static Reader findById(int id)            { return Db.one(SEL + "WHERE MaDG = ?", ReaderDao::map, id); }
    public static Reader findByCard(String cardNo)   { return Db.one(SEL + "WHERE MaThe = ?", ReaderDao::map, cardNo.trim()); }
    /** Mã thẻ hoặc số điện thoại (quét mã/nhập nhanh tại quầy). */
    public static Reader findByCardOrPhone(String key) {
        return Db.one(SEL + "WHERE MaThe = ? OR SoDienThoai = ?", ReaderDao::map, key.trim(), key.trim());
    }
    /** Đăng nhập cổng độc giả: mã thẻ hoặc email + mật khẩu. */
    public static Reader login(String login, String password) {
        return Db.one(SEL + "WHERE (MaThe = ? OR Email = ?) AND MatKhau = ?", ReaderDao::map, login.trim(), login.trim(), Sec.sha256(password));
    }
    public static List<Map<String, Object>> search(String kw) {
        String like = "%" + kw + "%";
        return Db.rows("SELECT MaDG AS id, MaThe AS cardNo, HoTen AS name, SoDienThoai AS phone, Email AS email, LoaiDocGia AS type, " +
                "NgayHetHan AS expiry, TrangThaiThe AS status FROM DocGia WHERE MaThe LIKE ? OR HoTen LIKE ? OR SoDienThoai LIKE ? ORDER BY HoTen", like, like, like);
    }

    /** Đăng ký thẻ mới tại quầy: sinh mã thẻ DGxxxx, hiệu lực 1 năm, mật khẩu cổng độc giả mặc định 123456. */
    public static Reader register(String name, String phone, String email, String type) {
        return register(name, phone, email, type, "123456");
    }

    /** Độc giả tự đăng ký trên cổng: luôn là "Bạn đọc tự do" (không cho tự chọn loại để tránh tự cấp quyền ưu đãi), tự chọn mật khẩu. */
    public static Reader selfRegister(String name, String phone, String email, String password) {
        if (password == null || password.length() < 6) throw new BizException("Mật khẩu phải có ít nhất 6 ký tự.");
        if (name != null && name.trim().length() > 100) throw new BizException("Họ tên quá dài (tối đa 100 ký tự).");
        return register(name, phone == null ? "" : phone.trim(), email == null ? "" : email.trim(), "Bạn đọc tự do", password);
    }

    private static Reader register(String name, String phone, String email, String type, String password) {
        if (name == null || name.isBlank()) throw new BizException("Vui lòng nhập họ tên độc giả.");
        if (!phone.matches("0\\d{9,10}")) throw new BizException("Số điện thoại không hợp lệ (bắt đầu bằng 0, 10-11 chữ số).");
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) throw new BizException("Email không hợp lệ.");
        if (Db.num("SELECT COUNT(*) FROM DocGia WHERE SoDienThoai = ? OR Email = ?", phone, email) > 0)
            throw new BizException("Số điện thoại hoặc email đã được đăng ký thẻ khác.");
        try {
            int id = Db.tx(c -> {
                long next = Db.num(c, "SELECT ISNULL(MAX(CAST(SUBSTRING(MaThe, 3, 10) AS INT)), 0) + 1 FROM DocGia WHERE MaThe LIKE 'DG[0-9]%'");
                return Db.insert(c, "INSERT INTO DocGia(MaThe, HoTen, SoDienThoai, Email, LoaiDocGia, NgayHetHan, MatKhau) " +
                        "VALUES (?, ?, ?, ?, ?, DATEADD(YEAR, 1, CAST(GETDATE() AS DATE)), ?)",
                        String.format("DG%04d", next), name.trim(), phone, email, type, Sec.sha256(password));
            });
            return findById(id);
        } catch (Db.DbException e) {
            if (e.isDuplicate()) throw new BizException("Số điện thoại hoặc email đã được đăng ký thẻ khác.");
            throw e;
        }
    }

    /** Số mục đang mượn so với hạn mức tối đa: {đang mượn sách in, tối đa sách in, đang có quyền số, tối đa số}. */
    public static int[] quota(Reader r) {
        int usedPrint = (int) Db.num("SELECT COUNT(*) FROM ChiTietMuon WHERE MaDG = ? AND LoaiMuon = 'IN' AND TrangThai = N'Đang mượn'", r.id());
        int usedDigital = (int) Db.num("SELECT COUNT(*) FROM ChiTietMuon WHERE MaDG = ? AND LoaiMuon = 'SO' AND TrangThai = N'Đang mượn' AND NgayHenTra >= CAST(GETDATE() AS DATE)", r.id());
        return new int[]{usedPrint, PolicyDao.find(r.type(), K.PRINT).maxItems(), usedDigital, PolicyDao.find(r.type(), K.DIGITAL).maxItems()};
    }

    /** Độc giả tự cập nhật thông tin liên hệ (có kiểm tra trùng). */
    public static void updateContact(int id, String phone, String email) {
        if (!phone.matches("0\\d{9,10}")) throw new BizException("Số điện thoại không hợp lệ.");
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) throw new BizException("Email không hợp lệ.");
        if (Db.num("SELECT COUNT(*) FROM DocGia WHERE (SoDienThoai = ? OR Email = ?) AND MaDG <> ?", phone, email, id) > 0)
            throw new BizException("Số điện thoại hoặc email đã được độc giả khác sử dụng.");
        Db.update("UPDATE DocGia SET SoDienThoai = ?, Email = ? WHERE MaDG = ?", phone, email, id);
    }
    public static void changePassword(int id, String oldPw, String newPw) {
        if (newPw == null || newPw.length() < 6) throw new BizException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        if (Db.update("UPDATE DocGia SET MatKhau = ? WHERE MaDG = ? AND MatKhau = ?", Sec.sha256(newPw), id, Sec.sha256(oldPw)) == 0)
            throw new BizException("Mật khẩu hiện tại không đúng.");
    }
}
