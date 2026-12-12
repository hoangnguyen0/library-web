package lib.core;

import lib.core.Models.*;
import java.time.LocalDate;
import java.util.*;

/**
 * NGHIỆP VỤ MƯỢN - TRẢ - GIA HẠN (dùng chung cho Desktop, Web quản trị và cổng độc giả).
 * Mỗi thao tác ghi dữ liệu chạy trong MỘT giao dịch CSDL nên không bao giờ để lại dữ liệu dở dang.
 * Chống mượn trùng bản sao nhờ chỉ mục duy nhất UX_CTM_BanSao (xem LibraryDB.sql).
 */
public final class LoanService {

    /* ======================= LẬP PHIẾU MƯỢN ======================= */

    /**
     * Lập phiếu mượn: nhiều bản sao sách in và/hoặc cấp quyền đọc nhiều tài liệu số.
     * @param staffId thủ thư lập phiếu; null = độc giả tự mượn bản số trên cổng
     * @return mã phiếu mượn mới
     */
    public static int borrow(int readerId, Integer staffId, List<Integer> copyIds, List<Integer> digitalDocIds) {
        if (copyIds.isEmpty() && digitalDocIds.isEmpty()) throw new BizException("Chưa chọn tài liệu nào để mượn.");
        Reader r = ReaderDao.findById(readerId);
        if (r == null) throw new BizException("Không tìm thấy độc giả.");
        String cardErr = r.cardError();
        if (cardErr != null) throw new BizException(cardErr);
        Policy pp = PolicyDao.find(r.type(), K.PRINT), ps = PolicyDao.find(r.type(), K.DIGITAL);
        try {
            return Db.tx(c -> {
                // 1) Kiểm tra hạn mức mượn tối đa theo chính sách
                long usedPrint = Db.num(c, "SELECT COUNT(*) FROM ChiTietMuon WHERE MaDG = ? AND LoaiMuon = 'IN' AND TrangThai = N'Đang mượn'", readerId);
                if (usedPrint + copyIds.size() > pp.maxItems())
                    throw new BizException("Vượt hạn mức mượn sách in: đang mượn " + usedPrint + ", tối đa " + pp.maxItems() + " cuốn.");
                long usedDigital = Db.num(c, "SELECT COUNT(*) FROM ChiTietMuon WHERE MaDG = ? AND LoaiMuon = 'SO' AND TrangThai = N'Đang mượn' AND NgayHenTra >= CAST(GETDATE() AS DATE)", readerId);
                if (usedDigital + digitalDocIds.size() > ps.maxItems())
                    throw new BizException("Vượt hạn mức tài liệu số: đang có " + usedDigital + ", tối đa " + ps.maxItems() + " tài liệu.");

                int slip = Db.insert(c, "INSERT INTO PhieuMuon(MaDG, MaTK) VALUES (?, ?)", readerId, staffId);

                // 2) Sách in: giữ chỗ bản sao bằng UPDATE có điều kiện (an toàn khi nhiều thủ thư thao tác cùng lúc)
                for (int copyId : new LinkedHashSet<>(copyIds)) {
                    Integer docId = Db.one(c, "SELECT b.MaTaiLieu FROM BanSao b JOIN TaiLieu t ON t.MaTaiLieu = b.MaTaiLieu " +
                            "WHERE b.MaBanSao = ? AND t.TrangThai = N'Đang lưu hành'", rs -> rs.getInt(1), copyId);
                    if (docId == null) throw new BizException("Bản sao #" + copyId + " không tồn tại hoặc tài liệu đã ngừng phục vụ.");
                    int ok = Db.update(c, "UPDATE BanSao SET TrangThai = N'Đang được mượn' WHERE MaBanSao = ? AND (TrangThai = N'Sẵn sàng cho mượn' " +
                            "OR (TrangThai = N'Đặt trước' AND EXISTS (SELECT 1 FROM DatTruoc d WHERE d.MaBanSao = BanSao.MaBanSao AND d.MaDG = ? AND d.TrangThai = N'Sẵn sàng nhận')))", copyId, readerId);
                    if (ok == 0) throw new BizException("Bản sao #" + copyId + " hiện không ở trạng thái sẵn sàng cho mượn.");
                    Db.update(c, "UPDATE DatTruoc SET TrangThai = N'Hoàn tất' WHERE MaBanSao = ? AND MaDG = ? AND TrangThai = N'Sẵn sàng nhận'", copyId, readerId);
                    Db.insert(c, "INSERT INTO ChiTietMuon(MaPhieu, MaDG, MaTaiLieu, LoaiMuon, MaBanSao, NgayHenTra, PhiMuon, TienCoc) " +
                            "VALUES (?, ?, ?, 'IN', ?, DATEADD(DAY, ?, CAST(GETDATE() AS DATE)), ?, ?)",
                            slip, readerId, docId, copyId, pp.days(), pp.fee(), pp.deposit());
                }

                // 3) Tài liệu số: cấp quyền đọc/tải có thời hạn
                for (int docId : new LinkedHashSet<>(digitalDocIds)) {
                    Map<String, Object> d = Db.one(c, "SELECT HinhThuc, DuongDanTep, TrangThai, CheDoTruyCap, GioiHanDongThoi, CaoCap, TenTaiLieu FROM TaiLieu WHERE MaTaiLieu = ?", Db.MAP, docId);
                    if (d == null) throw new BizException("Không tìm thấy tài liệu #" + docId + ".");
                    String title = (String) d.get("TenTaiLieu");
                    if (d.get("DuongDanTep") == null || "Sách in".equals(d.get("HinhThuc"))) throw new BizException("«" + title + "» không có bản số.");
                    if (!"Đang lưu hành".equals(d.get("TrangThai"))) throw new BizException("«" + title + "» hiện không được phục vụ.");
                    if ("GIOI_HAN".equals(d.get("CheDoTruyCap"))) {            // giới hạn số người đọc đồng thời
                        long using = Db.num(c, "SELECT COUNT(*) FROM ChiTietMuon WHERE MaTaiLieu = ? AND LoaiMuon = 'SO' AND TrangThai = N'Đang mượn' AND NgayHenTra >= CAST(GETDATE() AS DATE)", docId);
                        int limit = ((Number) d.get("GioiHanDongThoi")).intValue();
                        if (using >= limit) throw new BizException("«" + title + "» đã đủ " + limit + " người đọc đồng thời. Vui lòng thử lại sau.");
                    }
                    boolean premium = Boolean.TRUE.equals(d.get("CaoCap"));
                    long fee = ps.fee() + (premium ? ps.premiumFee() : 0);
                    Db.insert(c, "INSERT INTO ChiTietMuon(MaPhieu, MaDG, MaTaiLieu, LoaiMuon, NgayHenTra, PhiMuon) " +
                            "VALUES (?, ?, ?, 'SO', DATEADD(DAY, ?, CAST(GETDATE() AS DATE)), ?)", slip, readerId, docId, ps.days(), fee);
                }
                return slip;
            });
        } catch (Db.DbException e) {
            if (e.isDuplicate()) throw new BizException("Bản sao hoặc quyền truy cập này vừa được mượn/cấp (trùng lặp). Vui lòng tải lại danh sách.");
            throw e;
        }
    }

    /* ======================= TRẢ TÀI LIỆU ======================= */

    private static long compensation(String cond, double price) {
        double pct = K.COND_LIGHT.equals(cond) ? 0.2 : K.COND_HEAVY.equals(cond) ? 0.5 : K.COND_LOST.equals(cond) ? 1.0 : 0;
        return Math.round(price * pct / 1000.0) * 1000L;      // làm tròn đến nghìn đồng
    }

    /**
     * Ghi nhận trả từng dòng (từng cuốn). Tự động tính:
     *  - tiền phạt quá hạn = số ngày trễ x đơn giá phạt/ngày (theo chính sách của loại độc giả);
     *  - bồi thường hư hỏng/mất = 20% / 50% / 100% giá bìa.
     * Bản sao được trả về "Sẵn sàng" (hoặc "Bảo trì/Thanh lý" nếu hỏng nặng/mất) rồi tự giữ cho người đặt trước.
     * @param conditions mã dòng -> tình trạng khi trả (mặc định "Tốt")
     */
    public static ReturnResult returnLines(List<Integer> lineIds, Map<Integer, String> conditions, int staffId) {
        if (lineIds.isEmpty()) throw new BizException("Chưa chọn tài liệu nào để trả.");
        return Db.tx(c -> {
            long fine = 0, comp = 0, deposit = 0;
            Set<Integer> slips = new LinkedHashSet<>();
            for (int id : lineIds) {
                List<Map<String, Object>> rows = Db.rows(c, LINE_SEL + "WHERE c.MaCT = ?", id);
                if (rows.isEmpty()) throw new BizException("Không tìm thấy dòng mượn #" + id + ".");
                Map<String, Object> l = rows.get(0);
                if (!K.ACTIVE.equals(l.get("status"))) throw new BizException("«" + l.get("title") + "» đã được trả trước đó.");
                boolean print = "IN".equals(l.get("kind"));
                String cond = print ? conditions.getOrDefault(id, K.COND_OK) : null;
                long lineFine = ((Number) l.get("lateDays")).longValue() * ((Number) l.get("finePerDay")).longValue();
                long lineComp = print ? compensation(cond, ((Number) l.get("price")).doubleValue()) : 0;
                boolean lost = K.COND_LOST.equals(cond);
                Db.update(c, "UPDATE ChiTietMuon SET NgayTra = GETDATE(), TienPhat = ?, TienBoiThuong = ?, TinhTrangTra = ?, TrangThai = ?, MaTKTra = ? WHERE MaCT = ?",
                        lineFine, lineComp, cond, lost ? K.LOST : K.RETURNED, staffId, id);
                if (print) {
                    int copyId = ((Number) Db.one(c, "SELECT MaBanSao FROM ChiTietMuon WHERE MaCT = ?", rs -> rs.getObject(1), id)).intValue();
                    boolean broken = K.COND_HEAVY.equals(cond) || lost;
                    String physical = lost || K.COND_HEAVY.equals(cond) ? "Hư hỏng nặng" : K.COND_LIGHT.equals(cond) ? "Hư hỏng nhẹ" : null;
                    Db.update(c, "UPDATE BanSao SET TrangThai = ?, TinhTrangVatLy = CASE WHEN ? IS NOT NULL THEN ? WHEN TinhTrangVatLy = N'Mới' THEN N'Tốt' ELSE TinhTrangVatLy END WHERE MaBanSao = ?",
                            broken ? K.MAINT : K.READY, physical, physical, copyId);
                    if (!broken) ReserveDao.assignWaiting(c, ((Number) l.get("docId")).intValue());   // giữ sách cho người đặt trước
                }
                fine += lineFine; comp += lineComp; deposit += ((Number) l.get("deposit")).longValue();
                slips.add(((Number) l.get("slipId")).intValue());
            }
            // Phiếu nào đã đóng hết các dòng thì chuyển sang "Đã trả"
            for (int s : slips)
                Db.update(c, "UPDATE PhieuMuon SET TrangThai = N'Đã trả' WHERE MaPhieu = ? AND TrangThai = N'Đang mượn' " +
                        "AND NOT EXISTS (SELECT 1 FROM ChiTietMuon WHERE MaPhieu = ? AND TrangThai = N'Đang mượn')", s, s);
            return new ReturnResult(fine, comp, deposit, new ArrayList<>(slips));
        });
    }

    /** Trả toàn bộ các dòng đang mượn của 1 phiếu (tình trạng "Tốt"). */
    public static ReturnResult returnWholeSlip(int slipId, int staffId) {
        List<Integer> ids = new ArrayList<>();
        for (Map<String, Object> l : lines(slipId)) if (K.ACTIVE.equals(l.get("status"))) ids.add(((Number) l.get("id")).intValue());
        return returnLines(ids, Map.of(), staffId);
    }

    /* ======================= GIA HẠN ======================= */

    /**
     * Gia hạn 1 dòng mượn. Điều kiện: chưa quá hạn, chưa vượt số lần gia hạn tối đa, thẻ còn hiệu lực
     * và KHÔNG có độc giả khác đang đặt trước tài liệu đó.
     * @param ownerId nếu khác null (độc giả tự gia hạn) thì dòng phải thuộc độc giả này
     * @param online  gia hạn trực tuyến: tối đa 1 lần
     * @return ngày hẹn trả mới
     */
    public static Object renew(int lineId, Integer ownerId, boolean online) {
        return Db.tx(c -> {
            List<Map<String, Object>> rows = Db.rows(c, LINE_SEL + "WHERE c.MaCT = ?", lineId);
            if (rows.isEmpty()) throw new BizException("Không tìm thấy dòng mượn.");
            Map<String, Object> l = rows.get(0);
            int readerId = ((Number) l.get("readerId")).intValue();
            if (ownerId != null && ownerId != readerId) throw new BizException("Bạn không có quyền gia hạn mục này.");
            if (!K.ACTIVE.equals(l.get("status"))) throw new BizException("Mục này đã được trả, không thể gia hạn.");
            if (((Number) l.get("lateDays")).intValue() > 0) throw new BizException("Tài liệu đã quá hạn, không thể gia hạn. Vui lòng trả và nộp phạt.");
            Reader r = ReaderDao.findById(readerId);
            String err = r.cardError();
            if (err != null) throw new BizException(err);
            Policy p = PolicyDao.find(r.type(), "IN".equals(l.get("kind")) ? K.PRINT : K.DIGITAL);
            int done = ((Number) l.get("renewals")).intValue();
            if (done >= p.maxRenew() || (online && done >= 1))
                throw new BizException("Đã hết số lần gia hạn cho phép (" + (online ? 1 : p.maxRenew()) + " lần).");
            if (Db.num(c, "SELECT COUNT(*) FROM DatTruoc WHERE MaTaiLieu = ? AND LoaiYeuCau = 'IN' AND MaDG <> ? AND TrangThai IN (N'Chờ duyệt', N'Sẵn sàng nhận')",
                    l.get("docId"), readerId) > 0 && "IN".equals(l.get("kind")))
                throw new BizException("Có độc giả khác đang đặt trước tài liệu này nên không thể gia hạn.");
            Db.update(c, "UPDATE ChiTietMuon SET NgayHenTra = DATEADD(DAY, ?, NgayHenTra), SoLanGiaHan = SoLanGiaHan + 1 WHERE MaCT = ?", p.days(), lineId);
            return Db.one(c, "SELECT NgayHenTra FROM ChiTietMuon WHERE MaCT = ?", rs -> rs.getDate(1), lineId);
        });
    }

    /* ======================= HỦY PHIẾU ======================= */

    /** Hủy phiếu: chỉ khi phiếu còn "Đang mượn" và CHƯA có dòng nào được trả. Các bản sao được trả về kệ. */
    public static void cancelSlip(int slipId) {
        Db.tx(c -> {
            String st = Db.one(c, "SELECT TrangThai FROM PhieuMuon WHERE MaPhieu = ?", rs -> rs.getString(1), slipId);
            if (st == null) throw new BizException("Không tìm thấy phiếu mượn.");
            if (!K.ACTIVE.equals(st)) throw new BizException("Không thể hủy phiếu ở trạng thái «" + st + "».");
            if (Db.num(c, "SELECT COUNT(*) FROM ChiTietMuon WHERE MaPhieu = ? AND TrangThai <> N'Đang mượn'", slipId) > 0)
                throw new BizException("Phiếu đã phát sinh giao dịch trả, không thể hủy.");
            List<int[]> copies = Db.query(c, "SELECT MaBanSao, MaTaiLieu FROM ChiTietMuon WHERE MaPhieu = ? AND MaBanSao IS NOT NULL",
                    rs -> new int[]{rs.getInt(1), rs.getInt(2)}, slipId);
            Db.update(c, "UPDATE ChiTietMuon SET TrangThai = N'Đã hủy' WHERE MaPhieu = ?", slipId);
            Db.update(c, "UPDATE PhieuMuon SET TrangThai = N'Đã hủy' WHERE MaPhieu = ?", slipId);
            for (int[] cp : copies) {
                Db.update(c, "UPDATE BanSao SET TrangThai = N'Sẵn sàng cho mượn' WHERE MaBanSao = ?", cp[0]);
                ReserveDao.assignWaiting(c, cp[1]);
            }
            return null;
        });
    }

    /* ======================= TRA CỨU ======================= */

    /** Khối SELECT dòng chi tiết; lateDays = số ngày trễ hạn (đã tính cả khi đã trả), finePerDay lấy từ chính sách. */
    static final String LINE_SEL =
            "SELECT c.MaCT AS id, c.MaPhieu AS slipId, c.MaDG AS readerId, c.MaTaiLieu AS docId, t.TenTaiLieu AS title, c.LoaiMuon AS kind, " +
            "b.Barcode AS barcode, c.NgayHenTra AS due, c.NgayTra AS returnedAt, c.SoLanGiaHan AS renewals, c.PhiMuon AS fee, c.TienCoc AS deposit, " +
            "c.TienPhat AS fine, c.TienBoiThuong AS compensation, c.TinhTrangTra AS condition, c.TrangThai AS status, t.GiaBia AS price, t.AnhBia AS cover, " +
            "CASE WHEN c.TrangThai = N'Đang mượn' THEN (CASE WHEN DATEDIFF(DAY, c.NgayHenTra, CAST(GETDATE() AS DATE)) > 0 THEN DATEDIFF(DAY, c.NgayHenTra, CAST(GETDATE() AS DATE)) ELSE 0 END) " +
            "     WHEN c.NgayTra IS NOT NULL AND DATEDIFF(DAY, c.NgayHenTra, CAST(c.NgayTra AS DATE)) > 0 THEN DATEDIFF(DAY, c.NgayHenTra, CAST(c.NgayTra AS DATE)) ELSE 0 END AS lateDays, " +
            "ISNULL(cs.DonGiaPhat, 0) AS finePerDay, DATEDIFF(DAY, CAST(GETDATE() AS DATE), c.NgayHenTra) AS daysLeft, " +
            "d.MaThe AS cardNo, d.HoTen AS readerName " +
            "FROM ChiTietMuon c JOIN TaiLieu t ON t.MaTaiLieu = c.MaTaiLieu JOIN DocGia d ON d.MaDG = c.MaDG " +
            "LEFT JOIN BanSao b ON b.MaBanSao = c.MaBanSao " +
            "LEFT JOIN ChinhSach cs ON cs.LoaiDocGia = d.LoaiDocGia AND cs.LoaiTaiLieu = CASE WHEN c.LoaiMuon = 'IN' THEN N'Sách in' ELSE N'Tài liệu số' END ";

    /** Thêm cột estFine (tiền phạt dự kiến) cho các dòng đang mượn. */
    private static List<Map<String, Object>> withEstimate(List<Map<String, Object>> rows) {
        for (Map<String, Object> l : rows)
            l.put("estFine", K.ACTIVE.equals(l.get("status")) ? ((Number) l.get("lateDays")).longValue() * ((Number) l.get("finePerDay")).longValue() : 0L);
        return rows;
    }
    public static List<Map<String, Object>> lines(int slipId) { return withEstimate(Db.rows(LINE_SEL + "WHERE c.MaPhieu = ? ORDER BY c.MaCT", slipId)); }
    /** Các mục độc giả đang mượn (hiển thị tại quầy khi trả sách, và trong "Tủ sách" của cổng độc giả). */
    public static List<Map<String, Object>> activeLinesOfReader(int readerId) {
        return withEstimate(Db.rows(LINE_SEL + "WHERE c.MaDG = ? AND c.TrangThai = N'Đang mượn' ORDER BY c.NgayHenTra", readerId));
    }
    public static List<Map<String, Object>> historyOfReader(int readerId) {
        return withEstimate(Db.rows(LINE_SEL + "JOIN PhieuMuon p ON p.MaPhieu = c.MaPhieu WHERE c.MaDG = ? AND c.TrangThai <> N'Đã hủy' ORDER BY p.NgayMuon DESC, c.MaCT DESC", readerId));
    }

    /** Tiêu chí tìm phiếu. staffId > 0: chỉ phiếu do thủ thư đó lập. status: Đang mượn / Đã trả / Quá hạn / Đã hủy. */
    public record Filter(String slipId, String reader, String doc, String staff, LocalDate from, LocalDate to, String status, int staffId) {
        public static Filter none() { return new Filter("", "", "", "", null, null, "", 0); }
    }

    private static final String SLIP_SEL =
            "SELECT * FROM (SELECT p.MaPhieu AS id, p.MaDG AS readerId, d.MaThe AS cardNo, d.HoTen AS readerName, d.SoDienThoai AS phone, " +
            "p.NgayMuon AS borrowedAt, p.MaTK AS staffId, tk.HoTen AS staffName, " +
            "(SELECT COUNT(*) FROM ChiTietMuon c WHERE c.MaPhieu = p.MaPhieu) AS itemCount, " +
            "(SELECT ISNULL(SUM(c.PhiMuon + c.TienPhat + c.TienBoiThuong), 0) FROM ChiTietMuon c WHERE c.MaPhieu = p.MaPhieu AND c.TrangThai <> N'Đã hủy') AS total, " +
            "(SELECT STRING_AGG(t.TenTaiLieu, N'; ') FROM ChiTietMuon c JOIN TaiLieu t ON t.MaTaiLieu = c.MaTaiLieu WHERE c.MaPhieu = p.MaPhieu) AS titles, " +
            "CASE WHEN p.TrangThai = N'Đã hủy' THEN N'Đã hủy' " +
            "     WHEN EXISTS (SELECT 1 FROM ChiTietMuon c WHERE c.MaPhieu = p.MaPhieu AND c.TrangThai = N'Đang mượn' AND c.NgayHenTra < CAST(GETDATE() AS DATE)) THEN N'Quá hạn' " +
            "     ELSE p.TrangThai END AS status " +
            "FROM PhieuMuon p JOIN DocGia d ON d.MaDG = p.MaDG LEFT JOIN TaiKhoan tk ON tk.MaTK = p.MaTK) x WHERE 1 = 1 ";

    public static List<Map<String, Object>> search(Filter f) {
        StringBuilder sql = new StringBuilder(SLIP_SEL);
        List<Object> p = new ArrayList<>();
        if (!f.slipId().isBlank()) { sql.append("AND CAST(x.id AS VARCHAR(12)) = ? "); p.add(f.slipId().trim()); }
        if (!f.reader().isBlank()) { sql.append("AND (x.readerName LIKE ? OR x.cardNo LIKE ? OR x.phone LIKE ?) "); String l = "%" + f.reader().trim() + "%"; p.add(l); p.add(l); p.add(l); }
        if (!f.doc().isBlank())    { sql.append("AND x.titles LIKE ? "); p.add("%" + f.doc().trim() + "%"); }
        if (!f.staff().isBlank())  { sql.append("AND x.staffName LIKE ? "); p.add("%" + f.staff().trim() + "%"); }
        if (f.from() != null)      { sql.append("AND CAST(x.borrowedAt AS DATE) >= ? "); p.add(f.from()); }
        if (f.to() != null)        { sql.append("AND CAST(x.borrowedAt AS DATE) <= ? "); p.add(f.to()); }
        if (!f.status().isBlank()) { sql.append("AND x.status = ? "); p.add(f.status()); }
        if (f.staffId() > 0)       { sql.append("AND x.staffId = ? "); p.add(f.staffId()); }
        sql.append("ORDER BY x.borrowedAt DESC");
        return Db.rows(sql.toString(), p.toArray());
    }

    /** Phiếu đầy đủ (thông tin chung + các dòng) để xem chi tiết / in. */
    public static Slip slip(int slipId) {
        Map<String, Object> h = Db.row(SLIP_SEL + "AND x.id = ?", slipId);
        return h == null ? null : new Slip(h, lines(slipId));
    }

    /** Thống kê trong ngày của 1 thủ thư: số lượt mượn và số lượt trả đã xử lý. */
    public static Map<String, Object> shiftStats(int staffId) {
        return Db.row("SELECT " +
                "(SELECT COUNT(*) FROM ChiTietMuon c JOIN PhieuMuon p ON p.MaPhieu = c.MaPhieu WHERE p.MaTK = ? AND CAST(p.NgayMuon AS DATE) = CAST(GETDATE() AS DATE) AND c.TrangThai <> N'Đã hủy') AS borrowed, " +
                "(SELECT COUNT(*) FROM ChiTietMuon c WHERE c.MaTKTra = ? AND CAST(c.NgayTra AS DATE) = CAST(GETDATE() AS DATE)) AS returned", staffId, staffId);
    }
}
