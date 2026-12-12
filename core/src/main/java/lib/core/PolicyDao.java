package lib.core;

import lib.core.Models.Policy;

/** Chính sách mượn trả theo (loại độc giả, loại tài liệu). Nếu quản trị chưa cấu hình thì dùng mặc định: 5 cuốn, 14/7 ngày. */
public final class PolicyDao {
    public static Policy find(String readerType, String docType) {
        Policy p = Db.one("SELECT SoSachToiDa, SoNgayMuonToiDa, SoLanGiaHanToiDa, DonGiaPhat, PhiMuon, PhiDatCoc, PhiDocSoCaoCap " +
                        "FROM ChinhSach WHERE LoaiDocGia = ? AND LoaiTaiLieu = ?",
                rs -> new Policy(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getLong(4), rs.getLong(5), rs.getLong(6), rs.getLong(7)),
                readerType, docType);
        if (p != null) return p;
        return K.PRINT.equals(docType) ? new Policy(5, 14, 1, 2000, 0, 0, 0) : new Policy(5, 7, 1, 0, 0, 0, 0);
    }
}
