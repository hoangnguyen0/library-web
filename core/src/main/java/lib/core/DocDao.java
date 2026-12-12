package lib.core;

import lib.core.Models.Page;
import java.util.*;

/**
 * Tài liệu & bản sao: tìm kiếm (Desktop và cổng độc giả dùng chung), chi tiết, bản sao theo kệ,
 * danh sách trang chủ (mới nhất, nổi bật, đọc nhiều theo thể loại).
 */
public final class DocDao {
    /** Bộ lọc tìm kiếm. Trường nào null/rỗng thì bỏ qua. */
    public record Filter(String q, String author, Integer year, Integer genreId, String format, boolean availableOnly, boolean activeOnly) {
        public static Filter all() { return new Filter("", "", null, null, null, false, true); }
    }

    /** Khối SELECT chuẩn: mọi bí danh dùng camelCase để JSON/React dùng trực tiếp. */
    static final String SEL =
            "SELECT t.MaTaiLieu AS id, t.ISBN AS isbn, t.TenTaiLieu AS title, t.MaTL AS genreId, tl.TenTL AS genre, t.TacGia AS author, " +
            "t.NhaXuatBan AS publisher, t.NamXuatBan AS year, t.NgonNgu AS language, t.MoTa AS description, t.MucLuc AS toc, t.AnhBia AS cover, " +
            "t.LoaiTaiLieu AS type, t.HinhThuc AS format, t.DinhDangTep AS fileType, t.DungLuongKB AS fileSize, t.BanQuyen AS copyright, " +
            "t.CheDoTruyCap AS accessMode, t.GioiHanDongThoi AS concurrentLimit, t.CaoCap AS premium, t.GiaBia AS price, t.TrangThai AS status, " +
            "CASE WHEN t.DuongDanTep IS NOT NULL AND t.HinhThuc IN (N'Tài liệu số', N'Cả hai') THEN 1 ELSE 0 END AS hasFile, " +
            "(SELECT COUNT(*) FROM BanSao b WHERE b.MaTaiLieu = t.MaTaiLieu AND b.TrangThai = N'Sẵn sàng cho mượn') AS available, " +
            "(SELECT COUNT(*) FROM BanSao b WHERE b.MaTaiLieu = t.MaTaiLieu) AS totalCopies, " +
            "(SELECT AVG(CAST(g.Diem AS FLOAT)) FROM DanhGia g WHERE g.MaTaiLieu = t.MaTaiLieu) AS rating, " +
            "(SELECT COUNT(*) FROM DanhGia g WHERE g.MaTaiLieu = t.MaTaiLieu) AS ratingCount, " +
            "(SELECT COUNT(*) FROM LichSuDoc h WHERE h.MaTaiLieu = t.MaTaiLieu) AS reads " +
            "FROM TaiLieu t JOIN TheLoai tl ON tl.MaTL = t.MaTL ";

    private static String where(Filter f, List<Object> p) {
        StringBuilder w = new StringBuilder("WHERE 1 = 1 ");
        if (f.activeOnly()) w.append("AND t.TrangThai = N'Đang lưu hành' ");
        if (f.q() != null && !f.q().isBlank()) {
            w.append("AND (t.TenTaiLieu LIKE ? OR t.TacGia LIKE ? OR t.ISBN LIKE ? OR tl.TenTL LIKE ?) ");
            String like = "%" + f.q().trim() + "%";
            for (int i = 0; i < 4; i++) p.add(like);
        }
        if (f.author() != null && !f.author().isBlank()) { w.append("AND t.TacGia LIKE ? "); p.add("%" + f.author().trim() + "%"); }
        if (f.year() != null)    { w.append("AND t.NamXuatBan = ? "); p.add(f.year()); }
        if (f.genreId() != null) { w.append("AND t.MaTL = ? ");       p.add(f.genreId()); }
        if ("print".equals(f.format()))   w.append("AND t.HinhThuc IN (N'Sách in', N'Cả hai') ");
        if ("digital".equals(f.format())) w.append("AND t.HinhThuc IN (N'Tài liệu số', N'Cả hai') ");
        if (f.availableOnly())            // còn bản sao trên kệ, hoặc có bản số để đọc
            w.append("AND (EXISTS (SELECT 1 FROM BanSao b WHERE b.MaTaiLieu = t.MaTaiLieu AND b.TrangThai = N'Sẵn sàng cho mượn') " +
                     "OR (t.DuongDanTep IS NOT NULL AND t.HinhThuc IN (N'Tài liệu số', N'Cả hai'))) ");
        return w.toString();
    }

    public static Page search(Filter f, int page, int size) {
        List<Object> p = new ArrayList<>();
        String w = where(f, p);
        long total = Db.num("SELECT COUNT(*) FROM TaiLieu t JOIN TheLoai tl ON tl.MaTL = t.MaTL " + w, p.toArray());
        p.add(Math.max(0, page - 1) * size);
        p.add(size);
        List<Map<String, Object>> items = Db.rows(SEL + w + "ORDER BY t.NgayThem DESC, t.MaTaiLieu DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", p.toArray());
        return new Page(total, items);
    }
    public static Map<String, Object> findById(int id) { return Db.row(SEL + "WHERE t.MaTaiLieu = ?", id); }

    public static List<Map<String, Object>> genres() { return Db.rows("SELECT MaTL AS id, TenTL AS name FROM TheLoai ORDER BY TenTL"); }

    /** Tài liệu mới cập nhật. */
    public static List<Map<String, Object>> newest(int n) {
        return Db.rows("SELECT TOP (?) * FROM (" + SEL + "WHERE t.TrangThai = N'Đang lưu hành') x ORDER BY id DESC", n);
    }
    /** Nổi bật: nhiều lượt mượn + đọc nhất. */
    public static List<Map<String, Object>> featured(int n) {
        return Db.rows("SELECT TOP (?) x.* FROM (" + SEL + "WHERE t.TrangThai = N'Đang lưu hành') x " +
                "ORDER BY (x.reads + (SELECT COUNT(*) FROM ChiTietMuon c WHERE c.MaTaiLieu = x.id)) DESC, x.rating DESC", n);
    }
    /** Tài liệu số đọc nhiều nhất của từng thể loại: danh sách {genre, items}. */
    public static List<Map<String, Object>> popularDigitalByGenre(int perGenre) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> g : genres()) {
            List<Map<String, Object>> items = Db.rows("SELECT TOP (?) x.* FROM (" + SEL + "WHERE t.TrangThai = N'Đang lưu hành' AND t.MaTL = ? " +
                    "AND t.DuongDanTep IS NOT NULL AND t.HinhThuc IN (N'Tài liệu số', N'Cả hai')) x ORDER BY x.reads DESC", perGenre, g.get("id"));
            if (!items.isEmpty()) { Map<String, Object> m = new LinkedHashMap<>(); m.put("genre", g.get("name")); m.put("items", items); out.add(m); }
        }
        return out;
    }

    /** Đường dẫn tệp số (tương đối so với thư mục lưu trữ) - KHÔNG đưa ra API. */
    public static String filePath(int id) {
        return Db.one("SELECT DuongDanTep FROM TaiLieu WHERE MaTaiLieu = ?", rs -> rs.getString(1), id);
    }

    /* ----------------------- Bản sao vật lý ----------------------- */
    private static final String COPY_SEL =
            "SELECT b.MaBanSao AS id, b.MaTaiLieu AS docId, t.TenTaiLieu AS title, b.Barcode AS barcode, k.KhuVuc AS area, k.TenKe AS shelf, " +
            "b.NganKe AS slot, b.TinhTrangVatLy AS condition, b.TrangThai AS status " +
            "FROM BanSao b JOIN TaiLieu t ON t.MaTaiLieu = b.MaTaiLieu JOIN KeSach k ON k.MaKe = b.MaKe ";

    public static List<Map<String, Object>> copies(int docId) {
        return Db.rows(COPY_SEL + "WHERE b.MaTaiLieu = ? ORDER BY b.Barcode", docId);
    }
    /** Bản sao có thể chọn để lập phiếu: Sẵn sàng, hoặc đang giữ riêng cho chính độc giả này. */
    public static List<Map<String, Object>> copiesForBorrow(int docId, int readerId) {
        return Db.rows(COPY_SEL + "WHERE b.MaTaiLieu = ? AND (b.TrangThai = N'Sẵn sàng cho mượn' OR (b.TrangThai = N'Đặt trước' AND EXISTS " +
                "(SELECT 1 FROM DatTruoc d WHERE d.MaBanSao = b.MaBanSao AND d.MaDG = ? AND d.TrangThai = N'Sẵn sàng nhận'))) ORDER BY b.Barcode", docId, readerId);
    }
    /** Quét mã vạch: trả về bản sao (kèm thông tin kệ) hoặc null. */
    public static Map<String, Object> copyByBarcode(String barcode) {
        return Db.row(COPY_SEL + "WHERE b.Barcode = ?", barcode.trim());
    }
}
