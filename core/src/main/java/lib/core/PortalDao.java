package lib.core;

import lib.core.Models.Access;
import lib.core.Models.Reader;
import java.util.List;
import java.util.Map;

/** Chức năng dành cho cổng độc giả: quyền đọc tài liệu số, dấu trang, lịch sử đọc, yêu thích, đánh giá, thông báo. */
public final class PortalDao {

    /**
     * KIỂM SOÁT QUYỀN TRUY CẬP TÀI LIỆU SỐ:
     *  1) tài liệu phải đang lưu hành và có tệp số; 2) thẻ độc giả còn hạn, không bị khóa;
     *  3) tài liệu "Giới hạn" hoặc "cao cấp" cần có quyền mượn bản số còn thời hạn
     *     (số người đồng thời được kiểm soát lúc cấp quyền); chế độ "Miễn phí"/"Yêu cầu đăng nhập" đọc trực tiếp.
     */
    public static Access access(int readerId, int docId) {
        Map<String, Object> d = DocDao.findById(docId);
        if (d == null) return new Access(false, "Không tìm thấy tài liệu.", false, null);
        if (((Number) d.get("hasFile")).intValue() != 1) return new Access(false, "Tài liệu này không có bản số.", false, null);
        if (!"Đang lưu hành".equals(d.get("status"))) return new Access(false, "Tài liệu hiện không được phục vụ.", false, null);
        Reader r = ReaderDao.findById(readerId);
        if (r == null) return new Access(false, "Vui lòng đăng nhập.", false, null);
        if (r.cardError() != null) return new Access(false, r.cardError(), false, null);
        boolean needGrant = "GIOI_HAN".equals(d.get("accessMode")) || Boolean.TRUE.equals(d.get("premium"));
        if (!needGrant) return new Access(true, "OK", false, null);
        Object expires = Db.one("SELECT NgayHenTra FROM ChiTietMuon WHERE MaDG = ? AND MaTaiLieu = ? AND LoaiMuon = 'SO' AND TrangThai = N'Đang mượn' AND NgayHenTra >= CAST(GETDATE() AS DATE)",
                rs -> rs.getDate(1), readerId, docId);
        if (expires != null) return new Access(true, "OK", false, expires);
        long using = Db.num("SELECT COUNT(*) FROM ChiTietMuon WHERE MaTaiLieu = ? AND LoaiMuon = 'SO' AND TrangThai = N'Đang mượn' AND NgayHenTra >= CAST(GETDATE() AS DATE)", docId);
        int limit = ((Number) d.get("concurrentLimit")).intValue();
        boolean slot = !"GIOI_HAN".equals(d.get("accessMode")) || using < limit;
        return new Access(false, slot ? "Bạn cần mượn bản số để đọc tài liệu này."
                                      : "Tài liệu đã đủ " + limit + " người đọc đồng thời, vui lòng quay lại sau.", slot, null);
    }

    /* ----- Lịch sử đọc ----- */
    /** Ghi nhận 1 lượt mở đọc (dùng cho thống kê "đọc nhiều nhất"). */
    public static void recordRead(int readerId, int docId) { Db.insert("INSERT INTO LichSuDoc(MaDG, MaTaiLieu) VALUES (?, ?)", readerId, docId); }
    public static void saveProgress(int readerId, int docId, int page) {
        Db.update("UPDATE LichSuDoc SET TrangCuoi = ?, ThoiDiem = GETDATE() WHERE MaLS = (SELECT MAX(MaLS) FROM LichSuDoc WHERE MaDG = ? AND MaTaiLieu = ?)", page, readerId, docId);
    }
    public static List<Map<String, Object>> readingHistory(int readerId) {
        return Db.rows("SELECT t.MaTaiLieu AS docId, t.TenTaiLieu AS title, t.AnhBia AS cover, MAX(h.ThoiDiem) AS lastRead, " +
                "(SELECT TOP 1 x.TrangCuoi FROM LichSuDoc x WHERE x.MaDG = h.MaDG AND x.MaTaiLieu = h.MaTaiLieu ORDER BY x.MaLS DESC) AS lastPage " +
                "FROM LichSuDoc h JOIN TaiLieu t ON t.MaTaiLieu = h.MaTaiLieu WHERE h.MaDG = ? " +
                "GROUP BY h.MaDG, t.MaTaiLieu, t.TenTaiLieu, t.AnhBia ORDER BY lastRead DESC", readerId);
    }

    /* ----- Dấu trang ----- */
    public static List<Map<String, Object>> bookmarks(int readerId, int docId) {
        return Db.rows("SELECT MaDauTrang AS id, Trang AS page, GhiChu AS note, NgayTao AS createdAt FROM DauTrang WHERE MaDG = ? AND MaTaiLieu = ? ORDER BY Trang", readerId, docId);
    }
    public static int addBookmark(int readerId, int docId, int page, String note) {
        if (page < 1) throw new BizException("Số trang không hợp lệ.");
        return Db.insert("INSERT INTO DauTrang(MaDG, MaTaiLieu, Trang, GhiChu) VALUES (?, ?, ?, ?)", readerId, docId, page, note);
    }
    public static void deleteBookmark(int readerId, int id) { Db.update("DELETE FROM DauTrang WHERE MaDauTrang = ? AND MaDG = ?", id, readerId); }

    /* ----- Yêu thích ----- */
    public static List<Map<String, Object>> favorites(int readerId) {
        return Db.rows(DocDao.SEL + "JOIN YeuThich y ON y.MaTaiLieu = t.MaTaiLieu WHERE y.MaDG = ? ORDER BY t.TenTaiLieu", readerId);
    }
    public static boolean isFavorite(int readerId, int docId) {
        return Db.num("SELECT COUNT(*) FROM YeuThich WHERE MaDG = ? AND MaTaiLieu = ?", readerId, docId) > 0;
    }
    public static void setFavorite(int readerId, int docId, boolean on) {
        if (on) Db.update("IF NOT EXISTS (SELECT 1 FROM YeuThich WHERE MaDG = ? AND MaTaiLieu = ?) INSERT INTO YeuThich(MaDG, MaTaiLieu) VALUES (?, ?)", readerId, docId, readerId, docId);
        else Db.update("DELETE FROM YeuThich WHERE MaDG = ? AND MaTaiLieu = ?", readerId, docId);
    }

    /* ----- Đánh giá & bình luận ----- */
    public static List<Map<String, Object>> reviews(int docId) {
        return Db.rows("SELECT g.MaDanhGia AS id, d.HoTen AS reader, g.Diem AS rating, g.BinhLuan AS comment, g.NgayTao AS createdAt " +
                "FROM DanhGia g JOIN DocGia d ON d.MaDG = g.MaDG WHERE g.MaTaiLieu = ? ORDER BY g.NgayTao DESC", docId);
    }
    /** Mỗi độc giả 1 đánh giá cho mỗi tài liệu; gửi lại sẽ cập nhật. */
    public static void saveReview(int readerId, int docId, int rating, String comment) {
        if (rating < 1 || rating > 5) throw new BizException("Điểm đánh giá phải từ 1 đến 5.");
        if (comment != null && comment.length() > 500) throw new BizException("Bình luận tối đa 500 ký tự.");
        if (Db.update("UPDATE DanhGia SET Diem = ?, BinhLuan = ?, NgayTao = GETDATE() WHERE MaDG = ? AND MaTaiLieu = ?", rating, comment, readerId, docId) == 0)
            Db.insert("INSERT INTO DanhGia(MaDG, MaTaiLieu, Diem, BinhLuan) VALUES (?, ?, ?, ?)", readerId, docId, rating, comment);
    }

    /* ----- Thông báo ----- */
    public static List<Map<String, Object>> notifications(int readerId) {
        return Db.rows("SELECT TOP 50 MaTB AS id, NoiDung AS text, DaDoc AS [read], NgayTao AS createdAt FROM ThongBao WHERE MaDG = ? ORDER BY NgayTao DESC", readerId);
    }
    public static void markAllRead(int readerId) { Db.update("UPDATE ThongBao SET DaDoc = 1 WHERE MaDG = ?", readerId); }
}
