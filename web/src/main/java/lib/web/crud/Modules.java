package lib.web.crud;

import lib.core.Db;
import java.time.LocalDate;
import java.util.*;

/** Khai báo toàn bộ chức năng CRUD của trang quản trị (tài khoản, tài liệu, thể loại, kệ, bản sao, độc giả, chính sách). */
public final class Modules {
    private static final Map<String, Module> ALL = new LinkedHashMap<>();
    public static Module get(String key) { return ALL.get(key); }
    private static void reg(Module m) { ALL.put(m.getKey(), m); }

    private static final String[] YES = {"Hoạt động", "Bị khóa"};

    static {
        /* ---------------- Tài khoản nhân viên ---------------- */
        reg(new Module("accounts", "Tài khoản nhân viên", "person-gear", "TaiKhoan", "MaTK",
                "SELECT MaTK AS id, Username, HoTen, Email, SoDienThoai, VaiTro, HoatDong FROM TaiKhoan", "MaTK",
                "Username", "HoTen", "Email", "SoDienThoai")
            .fields(Field.text("Username", "Tên đăng nhập").req().unique().regex("[A-Za-z0-9_]{4,30}", "Tên đăng nhập gồm 4-30 ký tự chữ, số hoặc gạch dưới."),
                    Field.password("MatKhau", "Mật khẩu").req().help("Để trống khi sửa nếu không đổi. Tối thiểu 6 ký tự."),
                    Field.text("HoTen", "Họ tên").req().max(100),
                    Field.email("Email", "Email"), Field.phone("SoDienThoai", "Số điện thoại"),
                    Field.select("VaiTro", "Vai trò", "THUTHU|Thủ thư", "ADMIN|Quản trị viên").req(),
                    Field.checkbox("HoatDong", "Đang hoạt động (bỏ chọn = khóa)").def("1"))
            .cols(Col.of("Mã", "id"), Col.of("Tên đăng nhập", "Username"), Col.of("Họ tên", "HoTen"), Col.of("Email", "Email"),
                  Col.of("SĐT", "SoDienThoai"), Col.of("Vai trò", "VaiTro"), Col.of("Trạng thái", "HoatDong", "bool"))
            .action(new Action("toggle", "Khóa/Mở", "UPDATE TaiKhoan SET HoatDong = 1 - HoatDong WHERE MaTK = ?", "btn-outline-dark", null))
            .guard((act, id, me, v) -> {
                if (id != me.id()) return null;
                if ("delete".equals(act) || "toggle".equals(act)) return "Bạn không thể xóa hoặc khóa chính tài khoản đang đăng nhập.";
                if ("save".equals(act) && v != null && (Boolean.FALSE.equals(v.get("HoatDong")) || !"ADMIN".equals(v.get("VaiTro"))))
                    return "Bạn không thể tự khóa hoặc hạ quyền tài khoản đang đăng nhập.";
                return null;
            }));

        /* ---------------- Thể loại ---------------- */
        reg(new Module("genres", "Thể loại tài liệu", "tags", "TheLoai", "MaTL",
                "SELECT tl.MaTL AS id, tl.TenTL, (SELECT COUNT(*) FROM TaiLieu t WHERE t.MaTL = tl.MaTL) AS soTaiLieu FROM TheLoai tl", "tl.TenTL", "tl.TenTL")
            .fields(Field.text("TenTL", "Tên thể loại").req().unique().max(100))
            .cols(Col.of("Mã", "id"), Col.of("Thể loại", "TenTL"), Col.of("Số tài liệu", "soTaiLieu", "num")));

        /* ---------------- Tài liệu ---------------- */
        reg(new Module("documents", "Danh mục tài liệu", "book", "TaiLieu", "MaTaiLieu",
                "SELECT t.MaTaiLieu AS id, t.ISBN, t.TenTaiLieu, tl.TenTL AS theLoai, t.TacGia, t.NamXuatBan, t.LoaiTaiLieu, t.HinhThuc, t.TrangThai, " +
                "(SELECT COUNT(*) FROM BanSao b WHERE b.MaTaiLieu = t.MaTaiLieu) AS soBanSao FROM TaiLieu t JOIN TheLoai tl ON tl.MaTL = t.MaTL",
                "t.MaTaiLieu DESC", "t.TenTaiLieu", "t.TacGia", "t.ISBN", "tl.TenTL")
            .fields(Field.text("ISBN", "Mã ISBN/ISSN").unique().regex("[0-9Xx\\-]{8,20}", "ISBN chỉ gồm số/chữ X/dấu gạch, 8-20 ký tự."),
                    Field.text("TenTaiLieu", "Tên tài liệu").req().max(300),
                    Field.lookup("MaTL", "Thể loại", "SELECT MaTL, TenTL FROM TheLoai ORDER BY TenTL").req(),
                    Field.text("TacGia", "Tác giả").req().max(200),
                    Field.text("NhaXuatBan", "Nhà xuất bản").max(150),
                    Field.integer("NamXuatBan", "Năm xuất bản").range(1000, 2100),
                    Field.text("NgonNgu", "Ngôn ngữ").max(50),
                    Field.select("LoaiTaiLieu", "Loại tài liệu", "Sách in", "E-book", "Luận văn").req(),
                    Field.select("HinhThuc", "Hình thức", "Sách in", "Tài liệu số", "Cả hai").req(),
                    Field.text("AnhBia", "Ảnh bìa (URL)").max(400),
                    Field.text("DuongDanTep", "Đường dẫn tệp số").max(400).help("Tương đối so với thư mục lưu trữ (LIB_STORAGE), ví dụ ebooks/ten-sach.pdf"),
                    Field.select("DinhDangTep", "Định dạng tệp", "|-- Không có --", "PDF", "EPUB"),
                    Field.integer("DungLuongKB", "Dung lượng tệp (KB)").range(0, 10000000),
                    Field.select("BanQuyen", "Bản quyền", "Còn bản quyền", "Miễn phí", "Hết bản quyền").req(),
                    Field.select("CheDoTruyCap", "Chế độ truy cập số", "MIEN_PHI|Miễn phí", "DANG_NHAP|Yêu cầu đăng nhập", "GIOI_HAN|Giới hạn lượt mượn đồng thời").req(),
                    Field.integer("GioiHanDongThoi", "Số người đọc đồng thời tối đa").range(1, 100000).req().def("5"),
                    Field.money("GiaBia", "Giá bìa (đ) - tính bồi thường").req().def("0"),
                    Field.checkbox("CaoCap", "Tài liệu số cao cấp (thu phí đọc/tải)"),
                    Field.select("TrangThai", "Trạng thái lưu hành", "Đang lưu hành", "Tạm ngưng", "Ngừng phục vụ").req(),
                    Field.textarea("MoTa", "Mô tả tóm tắt"), Field.textarea("MucLuc", "Mục lục (mỗi dòng một mục)"))
            .cols(Col.of("Mã", "id"), Col.of("ISBN", "ISBN"), Col.of("Tên tài liệu", "TenTaiLieu"), Col.of("Thể loại", "theLoai"), Col.of("Tác giả", "TacGia"),
                  Col.of("Năm", "NamXuatBan"), Col.of("Hình thức", "HinhThuc"), Col.of("Bản sao", "soBanSao", "num"), Col.of("Trạng thái", "TrangThai", "badge"))
            .validator((v, id) -> {
                String path = (String) v.get("DuongDanTep"), hinhThuc = (String) v.get("HinhThuc");
                if (!"Sách in".equals(hinhThuc) && path == null) return "Tài liệu số cần nhập đường dẫn tệp số.";
                if ("Sách in".equals(hinhThuc) && path != null) return "Hình thức «Sách in» không có tệp số: hãy xóa đường dẫn hoặc chọn «Tài liệu số/Cả hai».";
                if (path != null && v.get("DinhDangTep") == null) return "Hãy chọn định dạng tệp số (PDF/EPUB).";
                return null;
            }));

        /* ---------------- Kệ sách ---------------- */
        reg(new Module("shelves", "Khu vực / Kệ sách", "bookshelf", "KeSach", "MaKe",
                "SELECT k.MaKe AS id, k.TenKe, k.KhuVuc, k.SucChua, (SELECT COUNT(*) FROM BanSao b WHERE b.MaKe = k.MaKe) AS daChua FROM KeSach k",
                "k.TenKe", "k.TenKe", "k.KhuVuc")
            .fields(Field.text("TenKe", "Tên kệ").req().unique().max(50), Field.text("KhuVuc", "Tầng / Khu vực").req().max(100),
                    Field.integer("SucChua", "Sức chứa (cuốn)").req().range(1, 100000))
            .cols(Col.of("Mã", "id"), Col.of("Tên kệ", "TenKe"), Col.of("Tầng/Khu vực", "KhuVuc"), Col.of("Sức chứa", "SucChua", "num"), Col.of("Đang chứa", "daChua", "num")));

        /* ---------------- Bản sao ---------------- */
        reg(new Module("copies", "Bản sao sách vật lý", "upc-scan", "BanSao", "MaBanSao",
                "SELECT b.MaBanSao AS id, b.Barcode, t.TenTaiLieu, k.TenKe, k.KhuVuc, b.NganKe, b.TinhTrangVatLy, b.TrangThai " +
                "FROM BanSao b JOIN TaiLieu t ON t.MaTaiLieu = b.MaTaiLieu JOIN KeSach k ON k.MaKe = b.MaKe",
                "b.MaBanSao DESC", "b.Barcode", "t.TenTaiLieu", "k.TenKe")
            .fields(Field.lookup("MaTaiLieu", "Tài liệu", "SELECT MaTaiLieu, TenTaiLieu FROM TaiLieu WHERE HinhThuc IN (N'Sách in', N'Cả hai') ORDER BY TenTaiLieu").req(),
                    Field.lookup("MaKe", "Kệ sách", "SELECT MaKe, TenKe + N' - ' + KhuVuc FROM KeSach ORDER BY TenKe").req(),
                    Field.text("NganKe", "Ngăn kệ").max(20),
                    Field.text("Barcode", "Mã vạch (Barcode)").req().unique().regex("[A-Za-z0-9\\-]{4,30}", "Mã vạch gồm 4-30 ký tự chữ/số/gạch ngang."),
                    Field.select("TinhTrangVatLy", "Tình trạng vật lý", "Mới", "Tốt", "Hư hỏng nhẹ", "Hư hỏng nặng").req(),
                    Field.select("TrangThai", "Trạng thái lưu thông", "Sẵn sàng cho mượn", "Đang được mượn", "Đặt trước", "Bảo trì/Thanh lý").req())
            .cols(Col.of("Mã", "id"), Col.of("Barcode", "Barcode"), Col.of("Tài liệu", "TenTaiLieu"), Col.of("Kệ", "TenKe"), Col.of("Khu vực", "KhuVuc"),
                  Col.of("Ngăn", "NganKe"), Col.of("Tình trạng", "TinhTrangVatLy"), Col.of("Lưu thông", "TrangThai", "badge"))
            .note("Trạng thái «Đang được mượn» và «Đặt trước» do nghiệp vụ mượn trả/đặt trước tự cập nhật, không sửa tay.")
            .validator((v, id) -> {
                String newSt = (String) v.get("TrangThai");
                String oldSt = id == 0 ? null : Db.one("SELECT TrangThai FROM BanSao WHERE MaBanSao = ?", rs -> rs.getString(1), id);
                boolean sys = "Đang được mượn".equals(newSt) || "Đặt trước".equals(newSt);
                if (id == 0 && sys) return "Bản sao mới phải ở trạng thái «Sẵn sàng cho mượn» hoặc «Bảo trì/Thanh lý».";
                if (id > 0 && sys && !newSt.equals(oldSt)) return "Không thể chuyển tay sang «" + newSt + "»: trạng thái này do phiếu mượn/đặt trước quản lý.";
                if (id > 0 && ("Đang được mượn".equals(oldSt) || "Đặt trước".equals(oldSt)) && !newSt.equals(oldSt))
                    return "Bản sao đang «" + oldSt + "»: hãy xử lý trả/hủy phiếu trước khi đổi trạng thái.";
                if (id == 0 && Db.num("SELECT COUNT(*) FROM BanSao WHERE MaKe = ?", v.get("MaKe")) >= Db.num("SELECT SucChua FROM KeSach WHERE MaKe = ?", v.get("MaKe")))
                    return "Kệ đã đầy (đạt sức chứa tối đa).";
                return null;
            }));

        /* ---------------- Độc giả ---------------- */
        reg(new Module("readers", "Độc giả & thẻ thư viện", "people", "DocGia", "MaDG",
                "SELECT MaDG AS id, MaThe, HoTen, GioiTinh, SoDienThoai, Email, LoaiDocGia, NgayCapThe, NgayHetHan, TrangThaiThe FROM DocGia", "MaDG DESC",
                "MaThe", "HoTen", "SoDienThoai", "Email")
            .fields(Field.text("MaThe", "Mã thẻ").unique().regex("[A-Za-z0-9]{3,20}", "Mã thẻ gồm 3-20 ký tự chữ/số.").help("Để trống để tự sinh (DGxxxx)."),
                    Field.text("HoTen", "Họ tên").req().max(100),
                    Field.date("NgaySinh", "Ngày sinh"), Field.select("GioiTinh", "Giới tính", "|--", "Nam", "Nữ", "Khác"),
                    Field.phone("SoDienThoai", "Số điện thoại").req().unique(), Field.email("Email", "Email").req().unique(),
                    Field.select("LoaiDocGia", "Loại độc giả", "Sinh viên", "Giảng viên", "Bạn đọc tự do").req(),
                    Field.date("NgayCapThe", "Ngày cấp thẻ").req().def(() -> LocalDate.now().toString()),
                    Field.date("NgayHetHan", "Ngày hết hạn thẻ").req().def(() -> LocalDate.now().plusYears(1).toString()),
                    Field.select("TrangThaiThe", "Trạng thái thẻ", "Hoạt động", "Bị khóa").req(),
                    Field.password("MatKhau", "Mật khẩu cổng độc giả").help("Để trống: thêm mới dùng 123456; sửa thì giữ nguyên."))
            .cols(Col.of("Mã thẻ", "MaThe"), Col.of("Họ tên", "HoTen"), Col.of("SĐT", "SoDienThoai"), Col.of("Email", "Email"), Col.of("Loại", "LoaiDocGia"),
                  Col.of("Hết hạn", "NgayHetHan", "date"), Col.of("Trạng thái", "TrangThaiThe", "badge"))
            .action(new Action("renew", "Gia hạn thẻ +1 năm", "UPDATE DocGia SET NgayHetHan = DATEADD(YEAR, 1, CASE WHEN NgayHetHan < CAST(GETDATE() AS DATE) THEN CAST(GETDATE() AS DATE) ELSE NgayHetHan END) WHERE MaDG = ?", "btn-outline-success", "Gia hạn thẻ thêm 1 năm?"))
            .action(new Action("lock", "Khóa/Mở thẻ", "UPDATE DocGia SET TrangThaiThe = CASE WHEN TrangThaiThe = N'Hoạt động' THEN N'Bị khóa' ELSE N'Hoạt động' END WHERE MaDG = ?", "btn-outline-dark", null))
            .prepare((v, id) -> {
                if (id == 0 && v.get("MaThe") == null)
                    v.put("MaThe", String.format("DG%04d", Db.num("SELECT ISNULL(MAX(CAST(SUBSTRING(MaThe, 3, 10) AS INT)), 0) + 1 FROM DocGia WHERE MaThe LIKE 'DG[0-9]%'")));
                if (id == 0 && v.get("MatKhau") == null) v.put("MatKhau", "123456");
            })
            .validator((v, id) -> {
                java.sql.Date a = (java.sql.Date) v.get("NgayCapThe"), b = (java.sql.Date) v.get("NgayHetHan");
                if (b.before(a)) return "Ngày hết hạn phải sau hoặc bằng ngày cấp thẻ.";
                return null;
            }));

        /* ---------------- Chính sách mượn trả ---------------- */
        reg(new Module("policies", "Chính sách mượn trả & biểu phí phạt", "sliders", "ChinhSach", "MaCS",
                "SELECT MaCS AS id, LoaiDocGia, LoaiTaiLieu, SoSachToiDa, SoNgayMuonToiDa, SoLanGiaHanToiDa, DonGiaPhat, PhiMuon, PhiDatCoc, PhiDocSoCaoCap FROM ChinhSach",
                "LoaiDocGia, LoaiTaiLieu", "LoaiDocGia", "LoaiTaiLieu")
            .fields(Field.select("LoaiDocGia", "Loại độc giả", "Sinh viên", "Giảng viên", "Bạn đọc tự do").req(),
                    Field.select("LoaiTaiLieu", "Loại tài liệu", "Sách in", "Tài liệu số").req(),
                    Field.integer("SoSachToiDa", "Số tài liệu mượn tối đa").req().range(1, 1000),
                    Field.integer("SoNgayMuonToiDa", "Số ngày mượn tối đa").req().range(1, 365),
                    Field.integer("SoLanGiaHanToiDa", "Số lần gia hạn tối đa").req().range(0, 20),
                    Field.money("DonGiaPhat", "Đơn giá phạt quá hạn (đ/ngày)").req().def("0"),
                    Field.money("PhiMuon", "Phí mỗi lượt mượn (đ)").req().def("0"),
                    Field.money("PhiDatCoc", "Đặt cọc mỗi cuốn (đ)").req().def("0"),
                    Field.money("PhiDocSoCaoCap", "Phí đọc/tải tài liệu số cao cấp (đ)").req().def("0"))
            .cols(Col.of("Loại độc giả", "LoaiDocGia"), Col.of("Loại tài liệu", "LoaiTaiLieu"), Col.of("Tối đa", "SoSachToiDa", "num"), Col.of("Số ngày", "SoNgayMuonToiDa", "num"),
                  Col.of("Gia hạn", "SoLanGiaHanToiDa", "num"), Col.of("Phạt/ngày", "DonGiaPhat", "money"), Col.of("Phí mượn", "PhiMuon", "money"),
                  Col.of("Đặt cọc", "PhiDatCoc", "money"), Col.of("Phí số cao cấp", "PhiDocSoCaoCap", "money"))
            .validator((v, id) -> Db.num("SELECT COUNT(*) FROM ChinhSach WHERE LoaiDocGia = ? AND LoaiTaiLieu = ? AND MaCS <> ?", v.get("LoaiDocGia"), v.get("LoaiTaiLieu"), id) > 0
                    ? "Đã có chính sách cho cặp «" + v.get("LoaiDocGia") + " / " + v.get("LoaiTaiLieu") + "». Hãy sửa chính sách đó." : null));
    }
}
