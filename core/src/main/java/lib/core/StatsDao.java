package lib.core;

import java.util.*;

/** Thống kê & báo cáo tổng hợp cho trang quản trị. Doanh thu = phí mượn/đọc + tiền phạt + bồi thường (không tính tiền cọc). */
public final class StatsDao {
    private static final String LIVE = "c.TrangThai <> N'Đã hủy' ";

    /** Các chỉ số tổng quan. */
    public static Map<String, Object> totals() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("docs",       Db.num("SELECT COUNT(*) FROM TaiLieu"));
        m.put("copies",     Db.num("SELECT COUNT(*) FROM BanSao"));
        m.put("digital",    Db.num("SELECT COUNT(*) FROM TaiLieu WHERE DuongDanTep IS NOT NULL AND HinhThuc IN (N'Tài liệu số', N'Cả hai')"));
        m.put("readers",    Db.num("SELECT COUNT(*) FROM DocGia"));
        m.put("activeLoans", Db.num("SELECT COUNT(DISTINCT c.MaPhieu) FROM ChiTietMuon c WHERE c.TrangThai = N'Đang mượn'"));
        m.put("overdueLoans", Db.num("SELECT COUNT(DISTINCT c.MaPhieu) FROM ChiTietMuon c WHERE c.TrangThai = N'Đang mượn' AND c.NgayHenTra < CAST(GETDATE() AS DATE)"));
        m.put("revenue",    Db.num("SELECT ISNULL(SUM(c.PhiMuon + c.TienPhat + c.TienBoiThuong), 0) FROM ChiTietMuon c WHERE " + LIVE));
        return m;
    }

    /** Lượt mượn (theo ngày lập phiếu) và lượt đọc/tải tài liệu số, gộp theo ngày. */
    public static List<Map<String, Object>> byDay(int days) {
        return Db.rows("SELECT d.Ngay AS label, ISNULL(b.n, 0) AS borrows, ISNULL(r.n, 0) AS reads FROM " +
                "(SELECT DISTINCT CAST(NgayMuon AS DATE) AS Ngay FROM PhieuMuon WHERE NgayMuon >= DATEADD(DAY, -?, CAST(GETDATE() AS DATE)) " +
                " UNION SELECT DISTINCT CAST(ThoiDiem AS DATE) FROM LichSuDoc WHERE ThoiDiem >= DATEADD(DAY, -?, CAST(GETDATE() AS DATE))) d " +
                "LEFT JOIN (SELECT CAST(p.NgayMuon AS DATE) AS Ngay, COUNT(*) AS n FROM ChiTietMuon c JOIN PhieuMuon p ON p.MaPhieu = c.MaPhieu WHERE " + LIVE + " GROUP BY CAST(p.NgayMuon AS DATE)) b ON b.Ngay = d.Ngay " +
                "LEFT JOIN (SELECT CAST(ThoiDiem AS DATE) AS Ngay, COUNT(*) AS n FROM LichSuDoc GROUP BY CAST(ThoiDiem AS DATE)) r ON r.Ngay = d.Ngay ORDER BY d.Ngay", days, days);
    }
    public static List<Map<String, Object>> byMonth(int year) {
        return Db.rows("SELECT m.Thang AS label, (SELECT COUNT(*) FROM ChiTietMuon c JOIN PhieuMuon p ON p.MaPhieu = c.MaPhieu WHERE " + LIVE + " AND YEAR(p.NgayMuon) = ? AND MONTH(p.NgayMuon) = m.Thang) AS borrows, " +
                "(SELECT COUNT(*) FROM LichSuDoc h WHERE YEAR(h.ThoiDiem) = ? AND MONTH(h.ThoiDiem) = m.Thang) AS reads " +
                "FROM (VALUES (1),(2),(3),(4),(5),(6),(7),(8),(9),(10),(11),(12)) m(Thang) ORDER BY m.Thang", year, year);
    }
    public static List<Map<String, Object>> byYear() {
        return Db.rows("SELECT y.Nam AS label, (SELECT COUNT(*) FROM ChiTietMuon c JOIN PhieuMuon p ON p.MaPhieu = c.MaPhieu WHERE " + LIVE + " AND YEAR(p.NgayMuon) = y.Nam) AS borrows, " +
                "(SELECT COUNT(*) FROM LichSuDoc h WHERE YEAR(h.ThoiDiem) = y.Nam) AS reads FROM " +
                "(SELECT YEAR(NgayMuon) AS Nam FROM PhieuMuon UNION SELECT YEAR(ThoiDiem) FROM LichSuDoc) y ORDER BY y.Nam");
    }
    /** Số lượt mượn + đọc theo từng thể loại. */
    public static List<Map<String, Object>> byGenre() {
        return Db.rows("SELECT tl.TenTL AS label, " +
                "(SELECT COUNT(*) FROM ChiTietMuon c JOIN TaiLieu t ON t.MaTaiLieu = c.MaTaiLieu WHERE t.MaTL = tl.MaTL AND " + LIVE + ") AS borrows, " +
                "(SELECT COUNT(*) FROM LichSuDoc h JOIN TaiLieu t ON t.MaTaiLieu = h.MaTaiLieu WHERE t.MaTL = tl.MaTL) AS reads FROM TheLoai tl ORDER BY borrows DESC, reads DESC");
    }
    /** Top tài liệu được mượn/đọc nhiều nhất. */
    public static List<Map<String, Object>> topDocs(int n) {
        return Db.rows("SELECT TOP (?) t.TenTaiLieu AS title, t.TacGia AS author, " +
                "(SELECT COUNT(*) FROM ChiTietMuon c WHERE c.MaTaiLieu = t.MaTaiLieu AND " + LIVE + ") AS borrows, " +
                "(SELECT COUNT(*) FROM LichSuDoc h WHERE h.MaTaiLieu = t.MaTaiLieu) AS reads FROM TaiLieu t " +
                "ORDER BY (SELECT COUNT(*) FROM ChiTietMuon c WHERE c.MaTaiLieu = t.MaTaiLieu AND " + LIVE + ") + (SELECT COUNT(*) FROM LichSuDoc h WHERE h.MaTaiLieu = t.MaTaiLieu) DESC", n);
    }
    /** Độc giả mượn tích cực nhất. */
    public static List<Map<String, Object>> topReaders(int n) {
        return Db.rows("SELECT TOP (?) d.MaThe AS cardNo, d.HoTen AS name, d.LoaiDocGia AS type, COUNT(c.MaCT) AS borrows FROM DocGia d " +
                "JOIN ChiTietMuon c ON c.MaDG = d.MaDG WHERE " + LIVE + "GROUP BY d.MaDG, d.MaThe, d.HoTen, d.LoaiDocGia ORDER BY borrows DESC", n);
    }
    /** Độc giả đang quá hạn: số mục trễ, số ngày trễ lớn nhất, tiền phạt dự kiến. */
    public static List<Map<String, Object>> overdueReaders() {
        return Db.rows("SELECT d.MaThe AS cardNo, d.HoTen AS name, d.SoDienThoai AS phone, COUNT(*) AS items, " +
                "MAX(DATEDIFF(DAY, c.NgayHenTra, CAST(GETDATE() AS DATE))) AS maxLateDays, " +
                "SUM(DATEDIFF(DAY, c.NgayHenTra, CAST(GETDATE() AS DATE)) * ISNULL(cs.DonGiaPhat, 0)) AS estFine " +
                "FROM ChiTietMuon c JOIN DocGia d ON d.MaDG = c.MaDG " +
                "LEFT JOIN ChinhSach cs ON cs.LoaiDocGia = d.LoaiDocGia AND cs.LoaiTaiLieu = CASE WHEN c.LoaiMuon = 'IN' THEN N'Sách in' ELSE N'Tài liệu số' END " +
                "WHERE c.TrangThai = N'Đang mượn' AND c.NgayHenTra < CAST(GETDATE() AS DATE) GROUP BY d.MaDG, d.MaThe, d.HoTen, d.SoDienThoai ORDER BY maxLateDays DESC");
    }
}
