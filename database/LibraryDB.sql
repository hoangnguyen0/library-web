/*
 * Hệ thống Quản lý Thư viện & Mượn trả Tài liệu số - CSDL SQL Server (2017+).
 * Dùng chung cho 3 phân hệ: Desktop (Swing), Web quản trị (Servlet/JSP + REST API), Cổng độc giả (React).
 *
 * Tài khoản nhân viên mẫu : admin / admin123 (Quản trị viên), thuthu1 / 123456 (Thủ thư), thuthu2 / 123456 (bị khóa)
 * Tài khoản độc giả mẫu   : mã thẻ DG0001..DG0005 (hoặc email), mật khẩu 123456
 * Mật khẩu được băm SHA-256 (hex) - giống hàm Sec.sha256 trong Java.
 */
USE master;
GO
IF DB_ID(N'LibraryDB') IS NOT NULL
BEGIN
    ALTER DATABASE LibraryDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE LibraryDB;
END
GO
CREATE DATABASE LibraryDB;
GO
USE LibraryDB;
GO

/* ===================== 1. BẢNG DANH MỤC ===================== */

CREATE TABLE TaiKhoan (                                   -- nhân viên: Admin / Thủ thư
    MaTK        INT IDENTITY(1,1) PRIMARY KEY,
    Username    VARCHAR(50)   NOT NULL UNIQUE,
    MatKhau     VARCHAR(64)   NOT NULL,
    HoTen       NVARCHAR(100) NOT NULL,
    Email       VARCHAR(100)  NULL,
    SoDienThoai VARCHAR(15)   NULL,
    VaiTro      VARCHAR(10)   NOT NULL CHECK (VaiTro IN ('ADMIN','THUTHU')),
    HoatDong    BIT           NOT NULL DEFAULT 1           -- 0 = bị khóa
);

CREATE TABLE TheLoai (
    MaTL  INT IDENTITY(1,1) PRIMARY KEY,
    TenTL NVARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE TaiLieu (                                    -- đầu tài liệu (sách in, e-book, luận văn)
    MaTaiLieu      INT IDENTITY(1,1) PRIMARY KEY,
    ISBN           VARCHAR(20)    NULL,
    TenTaiLieu     NVARCHAR(300)  NOT NULL,
    MaTL           INT            NOT NULL REFERENCES TheLoai(MaTL),
    TacGia         NVARCHAR(200)  NOT NULL,
    NhaXuatBan     NVARCHAR(150)  NULL,
    NamXuatBan     INT            NULL,
    NgonNgu        NVARCHAR(50)   NULL,
    MoTa           NVARCHAR(MAX)  NULL,
    MucLuc         NVARCHAR(MAX)  NULL,
    AnhBia         NVARCHAR(400)  NULL,                   -- URL ảnh bìa
    LoaiTaiLieu    NVARCHAR(20)   NOT NULL DEFAULT N'Sách in' CHECK (LoaiTaiLieu IN (N'Sách in', N'E-book', N'Luận văn')),
    HinhThuc       NVARCHAR(20)   NOT NULL DEFAULT N'Sách in' CHECK (HinhThuc IN (N'Sách in', N'Tài liệu số', N'Cả hai')),
    DuongDanTep    NVARCHAR(400)  NULL,                   -- tệp số, tính từ thư mục lưu trữ (LIB_STORAGE)
    DinhDangTep    VARCHAR(10)    NULL CHECK (DinhDangTep IN ('PDF','EPUB')),
    DungLuongKB    INT            NULL,
    BanQuyen       NVARCHAR(40)   NOT NULL DEFAULT N'Còn bản quyền',
    CheDoTruyCap   VARCHAR(12)    NOT NULL DEFAULT 'DANG_NHAP' CHECK (CheDoTruyCap IN ('MIEN_PHI','DANG_NHAP','GIOI_HAN')),
    GioiHanDongThoi INT           NOT NULL DEFAULT 5,     -- số người đọc đồng thời tối đa (chế độ GIOI_HAN)
    CaoCap         BIT            NOT NULL DEFAULT 0,     -- tài liệu số cao cấp: tính phí đọc/tải
    GiaBia         DECIMAL(12,0)  NOT NULL DEFAULT 0,     -- dùng tính tiền bồi thường hư hỏng/mất
    TrangThai      NVARCHAR(20)   NOT NULL DEFAULT N'Đang lưu hành' CHECK (TrangThai IN (N'Đang lưu hành', N'Tạm ngưng', N'Ngừng phục vụ')),
    NgayThem       DATETIME       NOT NULL DEFAULT GETDATE()
);

CREATE TABLE KeSach (
    MaKe    INT IDENTITY(1,1) PRIMARY KEY,
    TenKe   NVARCHAR(50)  NOT NULL UNIQUE,
    KhuVuc  NVARCHAR(100) NOT NULL,                       -- ví dụ "Tầng 1 - Khoa học"
    SucChua INT           NOT NULL CHECK (SucChua > 0)
);

CREATE TABLE BanSao (                                     -- bản sao sách vật lý
    MaBanSao       INT IDENTITY(1,1) PRIMARY KEY,
    MaTaiLieu      INT          NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    MaKe           INT          NOT NULL REFERENCES KeSach(MaKe),
    NganKe         NVARCHAR(20) NULL,
    Barcode        VARCHAR(30)  NOT NULL UNIQUE,          -- không trùng mã vạch toàn hệ thống
    TinhTrangVatLy NVARCHAR(20) NOT NULL DEFAULT N'Mới' CHECK (TinhTrangVatLy IN (N'Mới', N'Tốt', N'Hư hỏng nhẹ', N'Hư hỏng nặng')),
    TrangThai      NVARCHAR(30) NOT NULL DEFAULT N'Sẵn sàng cho mượn'
                   CHECK (TrangThai IN (N'Sẵn sàng cho mượn', N'Đang được mượn', N'Đặt trước', N'Bảo trì/Thanh lý'))
);

CREATE TABLE DocGia (
    MaDG        INT IDENTITY(1,1) PRIMARY KEY,
    MaThe       VARCHAR(20)   NOT NULL UNIQUE,            -- mã thẻ thư viện (DG0001...)
    HoTen       NVARCHAR(100) NOT NULL,
    NgaySinh    DATE          NULL,
    GioiTinh    NVARCHAR(5)   NULL CHECK (GioiTinh IN (N'Nam', N'Nữ', N'Khác')),
    SoDienThoai VARCHAR(15)   NOT NULL UNIQUE,
    Email       VARCHAR(100)  NOT NULL UNIQUE,
    LoaiDocGia  NVARCHAR(20)  NOT NULL CHECK (LoaiDocGia IN (N'Sinh viên', N'Giảng viên', N'Bạn đọc tự do')),
    NgayCapThe  DATE          NOT NULL DEFAULT CAST(GETDATE() AS DATE),
    NgayHetHan  DATE          NOT NULL,
    TrangThaiThe NVARCHAR(20) NOT NULL DEFAULT N'Hoạt động' CHECK (TrangThaiThe IN (N'Hoạt động', N'Bị khóa')),
    MatKhau     VARCHAR(64)   NOT NULL,                   -- đăng nhập cổng độc giả
    CHECK (NgayHetHan >= NgayCapThe)
);

-- Chính sách mượn trả theo (loại độc giả, loại tài liệu: sách in / tài liệu số)
CREATE TABLE ChinhSach (
    MaCS            INT IDENTITY(1,1) PRIMARY KEY,
    LoaiDocGia      NVARCHAR(20) NOT NULL CHECK (LoaiDocGia IN (N'Sinh viên', N'Giảng viên', N'Bạn đọc tự do')),
    LoaiTaiLieu     NVARCHAR(20) NOT NULL CHECK (LoaiTaiLieu IN (N'Sách in', N'Tài liệu số')),
    SoSachToiDa     INT           NOT NULL CHECK (SoSachToiDa > 0),
    SoNgayMuonToiDa INT           NOT NULL CHECK (SoNgayMuonToiDa > 0),
    SoLanGiaHanToiDa INT          NOT NULL DEFAULT 1 CHECK (SoLanGiaHanToiDa >= 0),
    DonGiaPhat      DECIMAL(12,0) NOT NULL DEFAULT 0,     -- đ / ngày quá hạn
    PhiMuon         DECIMAL(12,0) NOT NULL DEFAULT 0,     -- phí mỗi lượt mượn
    PhiDatCoc       DECIMAL(12,0) NOT NULL DEFAULT 0,     -- đặt cọc mỗi cuốn (hoàn lại khi trả nguyên vẹn)
    PhiDocSoCaoCap  DECIMAL(12,0) NOT NULL DEFAULT 0,     -- phí đọc/tải tài liệu số cao cấp
    CONSTRAINT UQ_ChinhSach UNIQUE (LoaiDocGia, LoaiTaiLieu)
);

/* ===================== 2. NGHIỆP VỤ MƯỢN TRẢ ===================== */

CREATE TABLE PhieuMuon (
    MaPhieu   INT IDENTITY(1,1) PRIMARY KEY,
    MaDG      INT           NOT NULL REFERENCES DocGia(MaDG),
    MaTK      INT           NULL REFERENCES TaiKhoan(MaTK),   -- thủ thư lập phiếu; NULL = độc giả tự mượn bản số
    NgayMuon  DATETIME      NOT NULL DEFAULT GETDATE(),
    TrangThai NVARCHAR(20)  NOT NULL DEFAULT N'Đang mượn' CHECK (TrangThai IN (N'Đang mượn', N'Đã trả', N'Đã hủy')),
    GhiChu    NVARCHAR(300) NULL
);

CREATE TABLE ChiTietMuon (
    MaCT          INT IDENTITY(1,1) PRIMARY KEY,
    MaPhieu       INT           NOT NULL REFERENCES PhieuMuon(MaPhieu),
    MaDG          INT           NOT NULL REFERENCES DocGia(MaDG),      -- nhắc lại để lập chỉ mục chống trùng
    MaTaiLieu     INT           NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    LoaiMuon      VARCHAR(3)    NOT NULL CHECK (LoaiMuon IN ('IN','SO')),   -- IN = sách in (có bản sao), SO = quyền đọc/tải tài liệu số
    MaBanSao      INT           NULL REFERENCES BanSao(MaBanSao),
    NgayHenTra    DATE          NOT NULL,                              -- với tài liệu số: ngày hết hạn quyền truy cập
    NgayTra       DATETIME      NULL,
    SoLanGiaHan   INT           NOT NULL DEFAULT 0,
    PhiMuon       DECIMAL(12,0) NOT NULL DEFAULT 0,                    -- phí mượn / phí đọc số cao cấp
    TienCoc       DECIMAL(12,0) NOT NULL DEFAULT 0,
    TienPhat      DECIMAL(12,0) NOT NULL DEFAULT 0,                    -- phạt quá hạn
    TienBoiThuong DECIMAL(12,0) NOT NULL DEFAULT 0,                    -- bồi thường hư hỏng / mất
    TinhTrangTra  NVARCHAR(20)  NULL,                                  -- Tốt / Hư hỏng nhẹ / Hư hỏng nặng / Mất
    TrangThai     NVARCHAR(20)  NOT NULL DEFAULT N'Đang mượn' CHECK (TrangThai IN (N'Đang mượn', N'Đã trả', N'Mất', N'Đã hủy')),
    MaTKTra       INT           NULL REFERENCES TaiKhoan(MaTK),        -- thủ thư xử lý việc trả (thống kê ca làm việc)
    CHECK ((LoaiMuon = 'IN' AND MaBanSao IS NOT NULL) OR (LoaiMuon = 'SO' AND MaBanSao IS NULL))
);
-- Một bản sao chỉ nằm trong tối đa 1 dòng "Đang mượn"  => không thể mượn trùng bản sao
CREATE UNIQUE INDEX UX_CTM_BanSao ON ChiTietMuon(MaBanSao) WHERE MaBanSao IS NOT NULL AND TrangThai = N'Đang mượn';
-- Một độc giả không có 2 quyền truy cập đang hiệu lực cho cùng 1 tài liệu số
CREATE UNIQUE INDEX UX_CTM_DocSo ON ChiTietMuon(MaDG, MaTaiLieu) WHERE LoaiMuon = 'SO' AND TrangThai = N'Đang mượn';
CREATE INDEX IX_CTM_Phieu ON ChiTietMuon(MaPhieu);
CREATE INDEX IX_CTM_TaiLieu ON ChiTietMuon(MaTaiLieu);

CREATE TABLE DatTruoc (
    MaDT        INT IDENTITY(1,1) PRIMARY KEY,
    MaDG        INT           NOT NULL REFERENCES DocGia(MaDG),
    MaTaiLieu   INT           NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    LoaiYeuCau  VARCHAR(3)    NOT NULL CHECK (LoaiYeuCau IN ('IN','SO')),   -- IN = đặt trước sách giấy, SO = xin cấp quyền tài liệu số
    MaBanSao    INT           NULL REFERENCES BanSao(MaBanSao),             -- bản sao đang được giữ cho độc giả
    NgayYeuCau  DATETIME      NOT NULL DEFAULT GETDATE(),
    TrangThai   NVARCHAR(20)  NOT NULL DEFAULT N'Chờ duyệt' CHECK (TrangThai IN (N'Chờ duyệt', N'Sẵn sàng nhận', N'Đã hủy', N'Hoàn tất')),
    GhiChu      NVARCHAR(300) NULL
);

/* ===================== 3. CỔNG ĐỘC GIẢ ===================== */

CREATE TABLE DauTrang (                                   -- bookmark tài liệu số
    MaDauTrang INT IDENTITY(1,1) PRIMARY KEY,
    MaDG       INT NOT NULL REFERENCES DocGia(MaDG),
    MaTaiLieu  INT NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    Trang      INT NOT NULL CHECK (Trang > 0),
    GhiChu     NVARCHAR(200) NULL,
    NgayTao    DATETIME NOT NULL DEFAULT GETDATE()
);
CREATE TABLE LichSuDoc (                                  -- mỗi lần mở đọc tài liệu số = 1 dòng (dùng thống kê lượt đọc)
    MaLS       INT IDENTITY(1,1) PRIMARY KEY,
    MaDG       INT NOT NULL REFERENCES DocGia(MaDG),
    MaTaiLieu  INT NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    TrangCuoi  INT NOT NULL DEFAULT 1,
    ThoiDiem   DATETIME NOT NULL DEFAULT GETDATE()
);
CREATE TABLE YeuThich (
    MaDG      INT NOT NULL REFERENCES DocGia(MaDG),
    MaTaiLieu INT NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    PRIMARY KEY (MaDG, MaTaiLieu)
);
CREATE TABLE DanhGia (
    MaDanhGia INT IDENTITY(1,1) PRIMARY KEY,
    MaDG      INT NOT NULL REFERENCES DocGia(MaDG),
    MaTaiLieu INT NOT NULL REFERENCES TaiLieu(MaTaiLieu),
    Diem      INT NOT NULL CHECK (Diem BETWEEN 1 AND 5),
    BinhLuan  NVARCHAR(500) NULL,
    NgayTao   DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT UQ_DanhGia UNIQUE (MaDG, MaTaiLieu)         -- mỗi độc giả đánh giá 1 lần / tài liệu (gửi lại sẽ cập nhật)
);
CREATE TABLE ThongBao (
    MaTB     INT IDENTITY(1,1) PRIMARY KEY,
    MaDG     INT NOT NULL REFERENCES DocGia(MaDG),
    NoiDung  NVARCHAR(300) NOT NULL,
    DaDoc    BIT NOT NULL DEFAULT 0,
    NgayTao  DATETIME NOT NULL DEFAULT GETDATE()
);
GO

/* ===================== 4. DỮ LIỆU MẪU ===================== */
DECLARE @d DATE = CAST(GETDATE() AS DATE);

INSERT INTO TaiKhoan(Username, MatKhau, HoTen, Email, SoDienThoai, VaiTro, HoatDong) VALUES
('admin',   CONVERT(VARCHAR(64), HASHBYTES('SHA2_256','admin123'),2), N'Nguyễn Quản Trị', 'admin@thuvien.vn',  '0900000001', 'ADMIN',  1),
('thuthu1', CONVERT(VARCHAR(64), HASHBYTES('SHA2_256','123456'),2),   N'Trần Thị Thủ Thư', 'thuthu1@thuvien.vn','0900000002', 'THUTHU', 1),
('thuthu2', CONVERT(VARCHAR(64), HASHBYTES('SHA2_256','123456'),2),   N'Lê Văn Bị Khóa',   'thuthu2@thuvien.vn','0900000003', 'THUTHU', 0);

INSERT INTO TheLoai(TenTL) VALUES (N'Công nghệ thông tin'),(N'Kinh tế - Quản trị'),(N'Văn học'),(N'Khoa học tự nhiên'),(N'Ngoại ngữ'),(N'Luận văn - Luận án');

INSERT INTO KeSach(TenKe, KhuVuc, SucChua) VALUES
(N'Kệ A1', N'Tầng 1 - Công nghệ thông tin', 200), (N'Kệ A2', N'Tầng 1 - Khoa học tự nhiên', 200),
(N'Kệ B1', N'Tầng 2 - Kinh tế', 150),             (N'Kệ B2', N'Tầng 2 - Văn học & Ngoại ngữ', 150);

INSERT INTO TaiLieu(ISBN,TenTaiLieu,MaTL,TacGia,NhaXuatBan,NamXuatBan,NgonNgu,MoTa,MucLuc,AnhBia,LoaiTaiLieu,HinhThuc,DuongDanTep,DinhDangTep,DungLuongKB,BanQuyen,CheDoTruyCap,GioiHanDongThoi,CaoCap,GiaBia,TrangThai) VALUES
('9780132350884',N'Clean Code',1,N'Robert C. Martin',N'Prentice Hall',2008,N'Tiếng Anh',N'Cẩm nang viết mã sạch, dễ đọc và dễ bảo trì.',N'1. Clean Code
2. Meaningful Names
3. Functions
4. Comments
5. Formatting',NULL,N'Sách in',N'Cả hai','ebooks/clean-code.pdf','PDF',180,N'Còn bản quyền','GIOI_HAN',2,1,350000,N'Đang lưu hành'),
('9780134685991',N'Effective Java',1,N'Joshua Bloch',N'Addison-Wesley',2018,N'Tiếng Anh',N'Các thực hành tốt nhất khi lập trình Java hiện đại.',N'1. Creating and Destroying Objects
2. Methods Common to All Objects
3. Classes and Interfaces
4. Generics',NULL,N'Sách in',N'Sách in',NULL,NULL,NULL,N'Còn bản quyền','DANG_NHAP',5,0,420000,N'Đang lưu hành'),
('9786041234567',N'Lập trình Java nâng cao',1,N'Nguyễn Văn An',N'NXB Giáo dục',2022,N'Tiếng Việt',N'Giáo trình Java nâng cao: JDBC, Servlet/JSP, Swing.',N'Chương 1. JDBC
Chương 2. Servlet & JSP
Chương 3. Swing
Chương 4. Mô hình MVC',NULL,N'E-book',N'Tài liệu số','ebooks/java-nang-cao.pdf','PDF',150,N'Miễn phí','MIEN_PHI',100,0,120000,N'Đang lưu hành'),
('9786042222222',N'Cơ sở dữ liệu SQL Server',1,N'Trần Minh Khoa',N'NXB Đại học Quốc gia',2021,N'Tiếng Việt',N'Thiết kế và truy vấn CSDL quan hệ với SQL Server.',N'1. Mô hình quan hệ
2. T-SQL
3. Chỉ mục & tối ưu
4. Giao dịch',NULL,N'Sách in',N'Cả hai','ebooks/co-so-du-lieu.pdf','PDF',160,N'Còn bản quyền','DANG_NHAP',10,0,150000,N'Đang lưu hành'),
('9786043333333',N'Kinh tế vi mô',2,N'Phạm Thị Lan',N'NXB Kinh tế',2020,N'Tiếng Việt',N'Nguyên lý kinh tế vi mô cho sinh viên.',N'1. Cung - cầu
2. Hành vi người tiêu dùng
3. Thị trường cạnh tranh',NULL,N'Sách in',N'Sách in',NULL,NULL,NULL,N'Còn bản quyền','DANG_NHAP',5,0,98000,N'Đang lưu hành'),
('9786044444444',N'Quản trị học',2,N'Đỗ Quang Huy',N'NXB Lao động',2019,N'Tiếng Việt',N'Tổng quan về quản trị tổ chức.',NULL,NULL,N'E-book',N'Tài liệu số','ebooks/quan-tri-hoc.pdf','PDF',140,N'Còn bản quyền','GIOI_HAN',3,1,110000,N'Đang lưu hành'),
('9786045555555',N'Dế Mèn phiêu lưu ký',3,N'Tô Hoài',N'NXB Kim Đồng',2015,N'Tiếng Việt',N'Tác phẩm văn học thiếu nhi kinh điển.',NULL,NULL,N'Sách in',N'Sách in',NULL,NULL,NULL,N'Còn bản quyền','DANG_NHAP',5,0,60000,N'Đang lưu hành'),
('9786046666666',N'Giải tích 1',4,N'Lê Hoàng Nam',N'NXB Giáo dục',2018,N'Tiếng Việt',N'Giáo trình giải tích hàm một biến.',N'1. Giới hạn
2. Đạo hàm
3. Tích phân',NULL,N'Sách in',N'Sách in',NULL,NULL,NULL,N'Còn bản quyền','DANG_NHAP',5,0,85000,N'Đang lưu hành'),
('9780194529112',N'English Grammar in Use',5,N'Raymond Murphy',N'Cambridge',2019,N'Tiếng Anh',N'Ngữ pháp tiếng Anh trình độ trung cấp.',NULL,NULL,N'Sách in',N'Cả hai','ebooks/english-grammar.pdf','PDF',130,N'Hết bản quyền','MIEN_PHI',100,0,180000,N'Đang lưu hành'),
(NULL,N'Xây dựng hệ thống quản lý bán vé xem phim',6,N'Nguyễn Anh Hoàng',N'Khoa CNTT',2026,N'Tiếng Việt',N'Luận văn tốt nghiệp ngành Công nghệ thông tin.',NULL,NULL,N'Luận văn',N'Tài liệu số','ebooks/luan-van-ban-ve.pdf','PDF',140,N'Miễn phí','DANG_NHAP',20,0,0,N'Đang lưu hành'),
('9786047777777',N'Sách tạm ngưng (kiểm thử)',3,N'Tác giả Demo',N'NXB Demo',2010,N'Tiếng Việt',N'Dùng để kiểm thử trạng thái Tạm ngưng.',NULL,NULL,N'Sách in',N'Sách in',NULL,NULL,NULL,N'Còn bản quyền','DANG_NHAP',5,0,50000,N'Tạm ngưng');

-- Bản sao: mỗi đầu sách in/cả hai có 3 bản (barcode BC0000nn)
INSERT INTO BanSao(MaTaiLieu, MaKe, NganKe, Barcode, TinhTrangVatLy)
SELECT t.MaTaiLieu, CASE t.MaTL WHEN 1 THEN 1 WHEN 4 THEN 2 WHEN 2 THEN 3 ELSE 4 END, N'Ngăn ' + CAST(n.N AS NVARCHAR(2)),
       'BC' + RIGHT('000000' + CAST(t.MaTaiLieu * 10 + n.N AS VARCHAR(6)), 6), CASE n.N WHEN 1 THEN N'Mới' ELSE N'Tốt' END
FROM TaiLieu t CROSS JOIN (VALUES (1),(2),(3)) n(N)
WHERE t.HinhThuc IN (N'Sách in', N'Cả hai');

INSERT INTO DocGia(MaThe,HoTen,NgaySinh,GioiTinh,SoDienThoai,Email,LoaiDocGia,NgayCapThe,NgayHetHan,TrangThaiThe,MatKhau) VALUES
('DG0001',N'Nguyễn Văn An','2003-05-12',N'Nam','0901111111','sv01@example.com',N'Sinh viên',  DATEADD(MONTH,-6,@d), DATEADD(MONTH,18,@d), N'Hoạt động', CONVERT(VARCHAR(64),HASHBYTES('SHA2_256','123456'),2)),
('DG0002',N'Trần Thị Bình','1985-11-30',N'Nữ','0902222222','gv01@example.com',N'Giảng viên', DATEADD(YEAR,-1,@d),  DATEADD(YEAR,2,@d),   N'Hoạt động', CONVERT(VARCHAR(64),HASHBYTES('SHA2_256','123456'),2)),
('DG0003',N'Lê Hoàng Cường','1995-02-20',N'Nam','0903333333','free01@example.com',N'Bạn đọc tự do', DATEADD(MONTH,-3,@d), DATEADD(MONTH,9,@d), N'Hoạt động', CONVERT(VARCHAR(64),HASHBYTES('SHA2_256','123456'),2)),
('DG0004',N'Phạm Thu Dung','2002-08-08',N'Nữ','0904444444','sv02@example.com',N'Sinh viên',  DATEADD(YEAR,-2,@d),  DATEADD(DAY,-10,@d),   N'Hoạt động', CONVERT(VARCHAR(64),HASHBYTES('SHA2_256','123456'),2)),  -- thẻ hết hạn
('DG0005',N'Võ Minh Đạt','2001-01-01',N'Nam','0905555555','sv03@example.com',N'Sinh viên',  DATEADD(MONTH,-8,@d), DATEADD(MONTH,4,@d),   N'Bị khóa',   CONVERT(VARCHAR(64),HASHBYTES('SHA2_256','123456'),2));       -- thẻ bị khóa

-- Chính sách: 3 loại độc giả x 2 loại tài liệu
INSERT INTO ChinhSach(LoaiDocGia,LoaiTaiLieu,SoSachToiDa,SoNgayMuonToiDa,SoLanGiaHanToiDa,DonGiaPhat,PhiMuon,PhiDatCoc,PhiDocSoCaoCap) VALUES
(N'Sinh viên',     N'Sách in',      5, 14, 1, 2000, 0,     0,     0),
(N'Sinh viên',     N'Tài liệu số',  5,  7, 1, 0,    0,     0,     5000),
(N'Giảng viên',    N'Sách in',     10, 30, 2, 1000, 0,     0,     0),
(N'Giảng viên',    N'Tài liệu số', 10, 14, 2, 0,    0,     0,     0),
(N'Bạn đọc tự do', N'Sách in',      3, 14, 1, 3000, 5000,  50000, 0),
(N'Bạn đọc tự do', N'Tài liệu số',  3,  7, 1, 0,    0,     0,     10000);

-- Phiếu mượn mẫu: 1 đang mượn bình thường, 1 quá hạn, 1 đã trả có phạt, 1 quyền đọc số
DECLARE @p INT;
-- (1) DG0001 mượn Effective Java (bản sao đầu tiên) - còn hạn
INSERT INTO PhieuMuon(MaDG,MaTK,NgayMuon) VALUES (1,2,DATEADD(DAY,-3,GETDATE())); SET @p = SCOPE_IDENTITY();
INSERT INTO ChiTietMuon(MaPhieu,MaDG,MaTaiLieu,LoaiMuon,MaBanSao,NgayHenTra) SELECT TOP 1 @p,1,MaTaiLieu,'IN',MaBanSao,DATEADD(DAY,11,@d) FROM BanSao WHERE MaTaiLieu=2 ORDER BY MaBanSao;
UPDATE BanSao SET TrangThai=N'Đang được mượn' WHERE MaBanSao=(SELECT TOP 1 MaBanSao FROM BanSao WHERE MaTaiLieu=2 ORDER BY MaBanSao);
-- (2) DG0003 mượn Kinh tế vi mô - ĐÃ QUÁ HẠN 6 ngày
INSERT INTO PhieuMuon(MaDG,MaTK,NgayMuon) VALUES (3,2,DATEADD(DAY,-20,GETDATE())); SET @p = SCOPE_IDENTITY();
INSERT INTO ChiTietMuon(MaPhieu,MaDG,MaTaiLieu,LoaiMuon,MaBanSao,NgayHenTra,PhiMuon,TienCoc) SELECT TOP 1 @p,3,MaTaiLieu,'IN',MaBanSao,DATEADD(DAY,-6,@d),5000,50000 FROM BanSao WHERE MaTaiLieu=5 ORDER BY MaBanSao;
UPDATE BanSao SET TrangThai=N'Đang được mượn' WHERE MaBanSao=(SELECT TOP 1 MaBanSao FROM BanSao WHERE MaTaiLieu=5 ORDER BY MaBanSao);
-- (3) DG0002 đã trả Clean Code trễ 4 ngày, bị phạt 4.000đ
INSERT INTO PhieuMuon(MaDG,MaTK,NgayMuon,TrangThai) VALUES (2,2,DATEADD(DAY,-40,GETDATE()),N'Đã trả'); SET @p = SCOPE_IDENTITY();
INSERT INTO ChiTietMuon(MaPhieu,MaDG,MaTaiLieu,LoaiMuon,MaBanSao,NgayHenTra,NgayTra,TienPhat,TinhTrangTra,TrangThai)
SELECT TOP 1 @p,2,MaTaiLieu,'IN',MaBanSao,DATEADD(DAY,-10,@d),DATEADD(DAY,-6,GETDATE()),4000,N'Tốt',N'Đã trả' FROM BanSao WHERE MaTaiLieu=1 ORDER BY MaBanSao DESC;
-- (4) DG0001 được cấp quyền đọc Quản trị học (tài liệu số cao cấp, phí 5.000đ) 7 ngày
INSERT INTO PhieuMuon(MaDG,MaTK,NgayMuon) VALUES (1,2,GETDATE()); SET @p = SCOPE_IDENTITY();
INSERT INTO ChiTietMuon(MaPhieu,MaDG,MaTaiLieu,LoaiMuon,NgayHenTra,PhiMuon) VALUES (@p,1,6,'SO',DATEADD(DAY,7,@d),5000);
-- (5) vài lượt đọc/tải để thống kê "đọc nhiều nhất"
INSERT INTO LichSuDoc(MaDG,MaTaiLieu,TrangCuoi,ThoiDiem) VALUES
(1,3,2,DATEADD(DAY,-1,GETDATE())),(2,3,1,DATEADD(DAY,-2,GETDATE())),(3,3,3,DATEADD(DAY,-5,GETDATE())),(1,4,2,DATEADD(DAY,-3,GETDATE())),(2,10,1,DATEADD(DAY,-8,GETDATE())),(1,6,1,GETDATE());
INSERT INTO DanhGia(MaDG,MaTaiLieu,Diem,BinhLuan) VALUES (1,1,5,N'Rất hữu ích cho lập trình viên.'),(2,1,4,N'Nội dung chất lượng.'),(1,3,5,N'Giáo trình dễ hiểu.');
INSERT INTO DatTruoc(MaDG,MaTaiLieu,LoaiYeuCau,TrangThai) VALUES (2,5,'IN',N'Chờ duyệt');   -- đang chờ Kinh tế vi mô (bản duy nhất đang bị mượn quá hạn... còn 2 bản khác)
INSERT INTO ThongBao(MaDG,NoiDung) VALUES (1,N'Chào mừng bạn đến với Cổng thông tin độc giả!');
GO
SELECT N'Tạo CSDL LibraryDB thành công' AS KetQua;
GO
