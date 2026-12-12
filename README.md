# 📚 Hệ thống Quản lý Thư viện & Mượn trả Tài liệu số

Ba phân hệ dùng chung **một cơ sở dữ liệu SQL Server** và **một lớp nghiệp vụ** (`core`):

| Phân hệ | Công nghệ | Người dùng |
|---|---|---|
| **Desktop** | Java Swing (FlatLaf) | Thủ thư tại quầy |
| **Web quản trị** | Java Servlet/JSP (MVC) + Servlet Filter, Bootstrap, Chart.js | Quản trị viên, Thủ thư |
| **REST API + Cổng độc giả** | Servlet + JWT (HS256) · ReactJS SPA (Vite, react-pdf) | Độc giả |

```
┌────────────┐   ┌──────────────────────────────┐   ┌──────────────────────┐
│ Desktop    │   │ Web (Tomcat 10.1/11)         │   │ Cổng độc giả (React) │
│ Swing      │   │  /library/        JSP admin  │   │  /library/portal/    │
│            │   │  /library/api/*   REST + JWT │◄──┤  fetch + Bearer token│
└─────┬──────┘   └──────────────┬───────────────┘   └──────────────────────┘
      │      dùng chung         │
      └───────►  core (DAO + nghiệp vụ mượn/trả/gia hạn/đặt trước)  ◄───────┘
                                │ JDBC
                          SQL Server (LibraryDB)
```

Toàn bộ quy tắc nghiệp vụ (hạn mức, tính phạt, gia hạn, giữ sách đặt trước, kiểm soát quyền đọc số) nằm ở **một nơi** — module `core` — nên 3 ứng dụng luôn cho kết quả nhất quán.

## Chạy nhanh bằng Docker

```bash
cp .env.example .env            # đổi DB_PASSWORD và LIB_JWT_SECRET
docker compose up --build
```
- Web quản trị: http://localhost:8080/library/ — `admin / admin123` (Quản trị), `thuthu1 / 123456` (Thủ thư)
- Cổng độc giả: http://localhost:8080/library/portal/ — `DG0001 / 123456` (còn `DG0002`, `DG0003`; `DG0004` thẻ hết hạn, `DG0005` thẻ bị khóa)
- SQL Server mở cổng `1433` (user `sa`, mật khẩu trong `.env`) để Desktop trên máy bạn kết nối.

## Chạy thủ công (không Docker)

**Yêu cầu:** JDK 17+, Maven 3.9+, Node 20+, SQL Server 2017+ (Express được), Tomcat 10.1 hoặc 11.

1. **CSDL** — bật TCP/IP cổng 1433 và đăng nhập Mixed Mode (`sa`/`123456` theo đề). Chạy `database/LibraryDB.sql` trong SSMS.
   Nếu chạy bằng `sqlcmd` thì thêm cờ `-I`. Cấu hình kết nối sửa trong `core/src/main/resources/db.properties` hoặc biến môi trường `DB_URL`, `DB_USER`, `DB_PASSWORD`.
2. **Tệp tài liệu số** — đặt thư mục lưu trữ bằng biến môi trường `LIB_STORAGE` (mặc định `~/library-storage`) và chép `sample-data/ebooks/` vào đó:
   `cp -r sample-data/ebooks ~/library-storage/`
3. **Cổng độc giả + Web:**
   ```bash
   cd portal && npm ci && npm run build && cd ..     # build ra web/src/main/webapp/portal
   mvn -B package -DskipTests                         # sinh web/target/library.war và desktop/target/library-desktop.jar
   cp web/target/library.war $TOMCAT_HOME/webapps/    # rồi khởi động Tomcat
   ```
   Mở http://localhost:8080/library/ (đặt `LIB_JWT_SECRET` trước khi khởi động Tomcat).
4. **Desktop:** `java -jar desktop/target/library-desktop.jar` (đăng nhập `thuthu1 / 123456`).
5. **Phát triển giao diện React:** `cd portal && npm run dev` (proxy `/api` sang Tomcat tại `http://localhost:8080/library`).

## Chức năng

### A. Desktop (Thủ thư)
- **Đăng nhập** kiểm tra mật khẩu (SHA-256) và trạng thái *Hoạt động / Bị khóa*; phân quyền Thủ thư / Quản trị viên.
- **Tra cứu tài liệu**: tìm theo tên, tác giả, ISBN/ISSN, thể loại; chi tiết + xem trước thông tin tệp số (định dạng, dung lượng, bản quyền, chế độ truy cập).
- **Bản sao & kệ**: mã vạch, khu vực, kệ, ngăn, tình trạng vật lý, trạng thái lưu thông (Sẵn sàng / Đang mượn / Đặt trước / Bảo trì); tra nhanh bằng mã vạch.
- **Lập phiếu mượn**: quét/nhập mã thẻ, đăng ký thẻ mới tại quầy; chọn nhiều bản sao (chỉ bản sao sẵn sàng, hoặc đang giữ riêng cho chính độc giả) và/hoặc cấp quyền đọc số; tự tính ngày hẹn trả, phí mượn, đặt cọc theo chính sách; kiểm tra hạn mức.
- **Trả & gia hạn**: trả từng cuốn/toàn bộ phiếu, kiểm tra tình trạng khi trả; **tự tính phạt quá hạn** (ngày trễ × đơn giá) và **bồi thường** hư hỏng/mất (20% / 50% / 100% giá bìa); gia hạn (chưa quá hạn, chưa có người đặt trước); bản sao quay về "Sẵn sàng" và được **giữ ngay cho người đặt trước**.
- **In phiếu / biên lai** (máy in) hoặc **xuất PDF**; **lịch sử mượn trả** với bộ lọc đầy đủ, xuất CSV, thống kê lượt mượn/trả trong ca.

### B. Web quản trị (Admin, Thủ thư)
- Đăng nhập bằng Session; phân quyền bằng `AuthFilter` (Thủ thư không vào Tài khoản / Chính sách / Thống kê).
- CRUD: tài khoản (khóa/mở khóa), tài liệu (số + in), thể loại, kệ sách, **bản sao** (chống trùng mã vạch, kiểm tra sức chứa kệ), độc giả (gia hạn/khóa thẻ), **chính sách mượn trả & biểu phí phạt** theo (loại độc giả × loại tài liệu).
  Các màn CRUD dựng tự động từ khai báo trong `Modules.java` (một Servlet + một JSP dùng chung).
- Phiếu mượn trả: tra cứu theo mã phiếu / độc giả / tài liệu / thủ thư / khoảng thời gian / trạng thái; **không cho hủy phiếu đã phát sinh trả**; duyệt/hủy yêu cầu đặt trước & cấp quyền số.
- Thống kê: tổng quan, lượt mượn/đọc theo ngày-tháng-năm, theo thể loại, top tài liệu, độc giả tích cực, độc giả quá hạn (bảng + biểu đồ Chart.js); chế độ sáng/tối.

### C. Cổng độc giả (React SPA)
- **Đăng ký tài khoản** ngay trên cổng (`/portal/#/register`, API `POST /auth/register`): cấp mã thẻ DGxxxx loại *Bạn đọc tự do*, hiệu lực 1 năm, tự đăng nhập. Đăng nhập mã thẻ/email + mật khẩu (**JWT**); hồ sơ, hạn mức còn lại, cập nhật liên hệ, đổi mật khẩu.
- Trang chủ (mới, nổi bật, đọc nhiều theo thể loại); tìm kiếm nâng cao (từ khóa, tác giả, năm, định dạng, thể loại, sẵn sàng) lưu trên URL; chi tiết tài liệu kèm mục lục, đánh giá/bình luận, số bản trên kệ.
- **Trình đọc PDF** ngay trên trình duyệt (react-pdf), kiểm soát quyền ở máy chủ (hạn thẻ, **giới hạn người đọc đồng thời**, thời hạn quyền), **dấu trang**, nhớ trang đọc cuối.
- Đặt trước sách giấy / xin cấp quyền số, theo dõi trạng thái, **thông báo khi sách sẵn sàng**; Tủ sách (đếm ngược hạn trả, **gia hạn trực tuyến 1 lần**), lịch sử mượn/phạt, yêu thích, lịch sử đọc.

## REST API (rút gọn)

Gốc: `/library/api`. Xác thực: `Authorization: Bearer <JWT>` (token từ `POST /auth/login`, hiệu lực 8 giờ).

| Phương thức & đường dẫn | Cần đăng nhập | Mô tả |
|---|:-:|---|
| `POST /auth/login` `{login, password}` | | Đăng nhập, trả `token` + hồ sơ |
| `GET /home`, `GET /genres`, `GET /docs?q&author&year&genre&format&available&page&size` | | Khám phá & tìm kiếm |
| `GET /docs/{id}` | (tùy chọn) | Chi tiết; có đăng nhập thì kèm `access`, `favorite`, `bookmarks` |
| `GET /docs/{id}/file` | ✔ | Phát tệp PDF/EPUB sau khi kiểm tra quyền |
| `POST /docs/{id}/borrow-digital` | ✔ | Tự mượn bản số (kiểm tra hạn mức + số người đồng thời) |
| `GET/POST /docs/{id}/bookmarks`, `DELETE /bookmarks/{id}` | ✔ | Dấu trang |
| `POST /docs/{id}/open`, `POST /docs/{id}/progress` | ✔ | Ghi nhận lượt đọc / trang đọc |
| `PUT/DELETE /docs/{id}/favorite`, `POST /docs/{id}/reviews` | ✔ | Yêu thích, đánh giá |
| `POST /reservations`, `DELETE /reservations/{id}` | ✔ | Đặt trước / xin cấp quyền / hủy |
| `GET /me`, `PUT /me`, `PUT /me/password` | ✔ | Hồ sơ |
| `GET /me/loans`, `/me/loan-history`, `/me/reservations`, `/me/favorites`, `/me/history`, `/me/notifications` | ✔ | Tủ sách cá nhân |
| `POST /loans/lines/{id}/renew` | ✔ | Gia hạn trực tuyến (tối đa 1 lần) |

## Bảo mật & quyết định thiết kế
- Mật khẩu băm **SHA-256**; mọi truy vấn dùng `PreparedStatement` (chống SQL Injection); `Session` được đổi ID sau đăng nhập; JWT ký HS256 (so khớp chữ ký thời gian không đổi), khóa lấy từ `LIB_JWT_SECRET`.
- Tệp số **không** có URL công khai: chỉ phát qua `/docs/{id}/file` sau khi kiểm tra quyền; đường dẫn được chuẩn hóa để chống đọc file ngoài thư mục lưu trữ.
- **Chống mượn trùng** bằng chỉ mục duy nhất có điều kiện của CSDL (`UX_CTM_BanSao`, `UX_CTM_DocSo`) — đúng ngay cả khi nhiều thủ thư thao tác cùng lúc; mọi thao tác ghi nhiều bảng chạy trong **một giao dịch**.
- SHA-256 không muối chỉ phù hợp đồ án/demo; môi trường thật nên dùng bcrypt/Argon2.
- Ràng buộc đã biết: giữ sách đặt trước chưa có thời hạn hết hiệu lực; phí đọc số cao cấp được ghi nhận nhưng chưa có cổng thanh toán.

## Cấu trúc thư mục
```
database/LibraryDB.sql     Lược đồ + dữ liệu mẫu (SQL Server 2017+)
sample-data/ebooks/        PDF mẫu cho tài liệu số
core/                      DAO + nghiệp vụ (LoanService, ReserveDao, PortalDao, StatsDao...)
desktop/                   Ứng dụng Swing
web/                       Servlet/JSP admin, REST API (ApiServlet, Jwt), framework CRUD (lib.web.crud)
portal/                    Cổng độc giả React (build vào web/.../portal)
docker/, Dockerfile, docker-compose.yml, .github/workflows/ci.yml
```

## Đưa lên GitHub
```bash
git init && git add . && git commit -m "Library system"
git branch -M main
git remote add origin https://github.com/<ban>/library-system.git
git push -u origin main
```
GitHub Actions (`ci.yml`) sẽ tự build React + Maven và đính kèm `library.war`, `library-desktop.jar` vào mỗi lần chạy.
