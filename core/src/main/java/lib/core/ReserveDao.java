package lib.core;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/**
 * Đặt trước sách giấy và yêu cầu cấp quyền tài liệu số.
 * Quy tắc giữ sách: khi có bản sao "Sẵn sàng" và có yêu cầu "Chờ duyệt" (xếp theo thời gian) thì bản sao được chuyển sang "Đặt trước",
 * yêu cầu thành "Sẵn sàng nhận" và độc giả nhận thông báo. Hàm assignWaiting được gọi mỗi khi có bản sao được trả/giải phóng.
 */
public final class ReserveDao {

    public static void notify(Connection c, int readerId, String text) throws SQLException {
        Db.update(c, "INSERT INTO ThongBao(MaDG, NoiDung) VALUES (?, ?)", readerId, text);
    }

    /** Gán các bản sao sẵn sàng cho những yêu cầu đang chờ của tài liệu (cũ nhất trước). */
    static void assignWaiting(Connection c, int docId) throws SQLException {
        while (true) {
            Integer copy = Db.one(c, "SELECT TOP 1 MaBanSao FROM BanSao WHERE MaTaiLieu = ? AND TrangThai = N'Sẵn sàng cho mượn' ORDER BY MaBanSao", rs -> rs.getInt(1), docId);
            if (copy == null) return;
            int[] req = Db.one(c, "SELECT TOP 1 MaDT, MaDG FROM DatTruoc WHERE MaTaiLieu = ? AND LoaiYeuCau = 'IN' AND TrangThai = N'Chờ duyệt' ORDER BY NgayYeuCau, MaDT",
                    rs -> new int[]{rs.getInt(1), rs.getInt(2)}, docId);
            if (req == null) return;
            Db.update(c, "UPDATE BanSao SET TrangThai = N'Đặt trước' WHERE MaBanSao = ?", copy);
            Db.update(c, "UPDATE DatTruoc SET TrangThai = N'Sẵn sàng nhận', MaBanSao = ? WHERE MaDT = ?", copy, req[0]);
            String title = Db.one(c, "SELECT TenTaiLieu FROM TaiLieu WHERE MaTaiLieu = ?", rs -> rs.getString(1), docId);
            notify(c, req[1], "Sách «" + title + "» đã sẵn sàng, mời bạn nhận tại quầy thư viện.");
        }
    }

    /** Độc giả gửi yêu cầu. kind = IN (đặt trước sách giấy) hoặc SO (xin cấp quyền tài liệu số). Trả về mã yêu cầu. */
    public static int create(int readerId, int docId, String kind) {
        Models.Reader r = ReaderDao.findById(readerId);
        if (r == null) throw new BizException("Không tìm thấy độc giả.");
        if (r.cardError() != null) throw new BizException(r.cardError());
        Map<String, Object> d = DocDao.findById(docId);
        if (d == null || !"Đang lưu hành".equals(d.get("status"))) throw new BizException("Tài liệu hiện không được phục vụ.");
        boolean hasPrint = ((Number) d.get("totalCopies")).intValue() > 0, hasDigital = ((Number) d.get("hasFile")).intValue() == 1;
        if ("IN".equals(kind) && !hasPrint) throw new BizException("Tài liệu này không có bản sách giấy để đặt trước.");
        if ("SO".equals(kind) && !hasDigital) throw new BizException("Tài liệu này không có bản số.");
        if (Db.num("SELECT COUNT(*) FROM DatTruoc WHERE MaDG = ? AND MaTaiLieu = ? AND LoaiYeuCau = ? AND TrangThai IN (N'Chờ duyệt', N'Sẵn sàng nhận')", readerId, docId, kind) > 0)
            throw new BizException("Bạn đã có yêu cầu đang xử lý cho tài liệu này.");
        if ("IN".equals(kind) && Db.num("SELECT COUNT(*) FROM ChiTietMuon WHERE MaDG = ? AND MaTaiLieu = ? AND LoaiMuon = 'IN' AND TrangThai = N'Đang mượn'", readerId, docId) > 0)
            throw new BizException("Bạn đang mượn tài liệu này rồi.");
        return Db.tx(c -> {
            int id = Db.insert(c, "INSERT INTO DatTruoc(MaDG, MaTaiLieu, LoaiYeuCau) VALUES (?, ?, ?)", readerId, docId, kind);
            if ("IN".equals(kind)) assignWaiting(c, docId);        // còn bản sao trên kệ => giữ ngay
            return id;
        });
    }

    /** Hủy yêu cầu. ownerId != null: độc giả chỉ hủy được yêu cầu của chính mình. */
    public static void cancel(int id, Integer ownerId) {
        Db.tx(c -> {
            Map<String, Object> r = Db.one(c, "SELECT MaDG, MaTaiLieu, MaBanSao, TrangThai FROM DatTruoc WHERE MaDT = ?", Db.MAP, id);
            if (r == null) throw new BizException("Không tìm thấy yêu cầu.");
            if (ownerId != null && ((Number) r.get("MaDG")).intValue() != ownerId) throw new BizException("Bạn không có quyền hủy yêu cầu này.");
            String st = (String) r.get("TrangThai");
            if (!K.PENDING.equals(st) && !K.HOLD.equals(st)) throw new BizException("Yêu cầu đã ở trạng thái «" + st + "», không thể hủy.");
            Db.update(c, "UPDATE DatTruoc SET TrangThai = N'Đã hủy', MaBanSao = NULL WHERE MaDT = ?", id);
            if (r.get("MaBanSao") != null) {                       // trả bản sao đang giữ về kệ rồi thử giữ cho người kế tiếp
                Db.update(c, "UPDATE BanSao SET TrangThai = N'Sẵn sàng cho mượn' WHERE MaBanSao = ? AND TrangThai = N'Đặt trước'", r.get("MaBanSao"));
                assignWaiting(c, ((Number) r.get("MaTaiLieu")).intValue());
            }
            return null;
        });
    }

    /** Quản trị duyệt yêu cầu. Trả về thông báo kết quả. */
    public static String approve(int id, int staffId) {
        Map<String, Object> r = Db.row("SELECT MaDG, MaTaiLieu, LoaiYeuCau, TrangThai FROM DatTruoc WHERE MaDT = ?", id);
        if (r == null) throw new BizException("Không tìm thấy yêu cầu.");
        if (!K.PENDING.equals(r.get("TrangThai"))) throw new BizException("Yêu cầu không ở trạng thái chờ duyệt.");
        int readerId = ((Number) r.get("MaDG")).intValue(), docId = ((Number) r.get("MaTaiLieu")).intValue();
        if ("SO".equals(r.get("LoaiYeuCau"))) {
            LoanService.borrow(readerId, staffId, List.of(), List.of(docId));          // cấp quyền đọc (kiểm tra hạn mức, số người đọc đồng thời)
            Db.tx(c -> {
                Db.update(c, "UPDATE DatTruoc SET TrangThai = N'Hoàn tất' WHERE MaDT = ?", id);
                notify(c, readerId, "Yêu cầu cấp quyền đọc tài liệu số của bạn đã được duyệt. Hãy vào Tủ sách để đọc.");
                return null;
            });
            return "Đã cấp quyền đọc tài liệu số cho độc giả.";
        }
        Db.tx(c -> { assignWaiting(c, docId); return null; });
        String st = Db.one("SELECT TrangThai FROM DatTruoc WHERE MaDT = ?", rs -> rs.getString(1), id);
        return K.HOLD.equals(st) ? "Đã giữ bản sao cho độc giả; độc giả đã được thông báo."
                                 : "Hiện chưa có bản sao sẵn sàng. Hệ thống sẽ tự giữ sách khi có người trả (theo thứ tự yêu cầu).";
    }

    private static final String SEL =
            "SELECT d.MaDT AS id, d.MaDG AS readerId, g.MaThe AS cardNo, g.HoTen AS readerName, d.MaTaiLieu AS docId, t.TenTaiLieu AS title, " +
            "d.LoaiYeuCau AS kind, b.Barcode AS barcode, d.NgayYeuCau AS requestedAt, d.TrangThai AS status " +
            "FROM DatTruoc d JOIN DocGia g ON g.MaDG = d.MaDG JOIN TaiLieu t ON t.MaTaiLieu = d.MaTaiLieu LEFT JOIN BanSao b ON b.MaBanSao = d.MaBanSao ";

    public static List<Map<String, Object>> list(String status) {
        return status == null || status.isBlank() ? Db.rows(SEL + "ORDER BY d.NgayYeuCau DESC")
                                                  : Db.rows(SEL + "WHERE d.TrangThai = ? ORDER BY d.NgayYeuCau DESC", status);
    }
    public static List<Map<String, Object>> forReader(int readerId) {
        return Db.rows(SEL + "WHERE d.MaDG = ? ORDER BY d.NgayYeuCau DESC", readerId);
    }
}
