package lib.web.api;

import com.google.gson.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.*;
import lib.core.Models.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * REST API cho cổng độc giả (/api/...). Dữ liệu trao đổi dạng JSON, xác thực bằng JWT trong header
 * "Authorization: Bearer <token>". Bảng route ở cuối lớp cho biết từng đường dẫn, phương thức và việc có cần đăng nhập hay không.
 * Mọi nghiệp vụ nằm ở module core (LoanService, ReserveDao, PortalDao...), servlet chỉ điều phối và chuyển đổi JSON.
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Gson GSON = new GsonBuilder().serializeNulls()
            .registerTypeAdapter(java.sql.Date.class, (JsonSerializer<java.sql.Date>) (d, t, c) -> new JsonPrimitive(d.toString()))
            .registerTypeAdapter(Timestamp.class, (JsonSerializer<Timestamp>) (d, t, c) -> new JsonPrimitive(d.toLocalDateTime().toString()))
            .registerTypeAdapter(java.sql.Time.class, (JsonSerializer<java.sql.Time>) (d, t, c) -> new JsonPrimitive(d.toString()))
            .create();
    private static final Path STORAGE = Path.of(System.getenv("LIB_STORAGE") != null ? System.getenv("LIB_STORAGE")
            : System.getProperty("lib.storage", System.getProperty("user.home") + "/library-storage")).toAbsolutePath().normalize();
    private static final long TOKEN_TTL = 8 * 3600;

    /* ----------------------------- Hạ tầng route ----------------------------- */
    /** Lỗi trả về cho client với mã HTTP tương ứng. */
    static final class ApiError extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int status;
        ApiError(int status, String msg) { super(msg); this.status = status; }
    }
    /** Ngữ cảnh 1 yêu cầu: tham số đường dẫn, query string, thân JSON và độc giả đã xác thực. */
    static final class Ctx {
        final HttpServletRequest req; final HttpServletResponse resp; final Matcher m; Reader reader;
        Ctx(HttpServletRequest req, HttpServletResponse resp, Matcher m) { this.req = req; this.resp = resp; this.m = m; }
        int pathId(int i) { return Integer.parseInt(m.group(i)); }
        String q(String n) { String v = req.getParameter(n); return v == null ? "" : v.trim(); }
        int qi(String n, int def) { try { return Integer.parseInt(q(n)); } catch (NumberFormatException e) { return def; } }
        JsonObject body() {
            try { JsonElement e = JsonParser.parseReader(req.getReader()); return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject(); }
            catch (Exception e) { throw new ApiError(400, "Dữ liệu gửi lên không phải JSON hợp lệ."); }
        }
        Reader me() { return reader; }
    }
    @FunctionalInterface interface Handler { Object handle(Ctx c) throws Exception; }
    private record Route(String method, Pattern path, boolean auth, Handler h) { }
    private static final List<Route> ROUTES = new ArrayList<>();
    private static void route(String method, String regex, boolean auth, Handler h) { ROUTES.add(new Route(method, Pattern.compile("^" + regex + "$"), auth, h)); }

    @Override protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        resp.setCharacterEncoding("UTF-8");
        try {
            for (Route r : ROUTES) {
                Matcher m = r.path().matcher(path);
                if (!r.method().equals(req.getMethod()) || !m.matches()) continue;
                Ctx c = new Ctx(req, resp, m);
                c.reader = authenticate(req);
                if (r.auth() && c.reader == null) throw new ApiError(401, "Vui lòng đăng nhập.");
                Object out = r.h().handle(c);
                if (out != null) json(resp, 200, out);        // handler tự ghi phản hồi (vd: tải tệp) thì trả null
                return;
            }
            throw new ApiError(404, "Không tìm thấy đường dẫn API.");
        } catch (ApiError e) { json(resp, e.status, Map.of("error", e.getMessage()));
        } catch (BizException e) { json(resp, 400, Map.of("error", e.getMessage()));
        } catch (NumberFormatException e) { json(resp, 400, Map.of("error", "Tham số không hợp lệ."));
        } catch (Exception e) {
            getServletContext().log("API error", e);
            json(resp, 500, Map.of("error", "Lỗi hệ thống. Vui lòng thử lại sau."));
        }
    }

    private static void json(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(GSON.toJson(body));
    }

    /** Đọc "Authorization: Bearer ..." -> độc giả (null nếu thiếu/sai token). Thẻ bị khóa/hết hạn vẫn đăng nhập được để xem thông tin. */
    private static Reader authenticate(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h == null || !h.startsWith("Bearer ")) return null;
        Integer id = Jwt.verify(h.substring(7).trim());
        return id == null ? null : ReaderDao.findById(id);
    }

    /* ----------------------------- Chuyển đổi dữ liệu ----------------------------- */
    private static Map<String, Object> readerJson(Reader r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id()); m.put("cardNo", r.cardNo()); m.put("name", r.name()); m.put("phone", r.phone()); m.put("email", r.email());
        m.put("type", r.type()); m.put("expiry", r.expiry().toString()); m.put("cardStatus", r.cardStatus());
        m.put("birth", r.birth() == null ? null : r.birth().toString()); m.put("gender", r.gender()); m.put("issued", r.issued().toString());
        m.put("cardError", r.cardError());
        int[] q = ReaderDao.quota(r);
        m.put("quota", Map.of("print", Map.of("used", q[0], "max", q[1]), "digital", Map.of("used", q[2], "max", q[3])));
        m.put("unreadNotifications", PortalDao.notifications(r.id()).stream().filter(n -> Boolean.FALSE.equals(n.get("read"))).count());
        return m;
    }
    private static Map<String, Object> accessJson(Access a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("allowed", a.allowed()); m.put("reason", a.reason()); m.put("canBorrow", a.canBorrow()); m.put("expires", a.expires());
        return m;
    }
    private static String need(JsonObject b, String k) {
        JsonElement e = b.get(k);
        if (e == null || e.isJsonNull() || e.getAsString().isBlank()) throw new BizException("Thiếu trường «" + k + "».");
        return e.getAsString().trim();
    }
    /** Đọc trường số nguyên bắt buộc; thiếu hoặc sai kiểu thì báo 400 thay vì lỗi 500. */
    private static int needInt(JsonObject b, String k) {
        JsonElement e = b.get(k);
        try { if (e != null && !e.isJsonNull()) return e.getAsInt(); } catch (RuntimeException ignored) { }
        throw new BizException("Thiếu hoặc sai trường «" + k + "».");
    }
    private static Map<String, Object> docOr404(int id) {
        Map<String, Object> d = DocDao.findById(id);
        if (d == null || !"Đang lưu hành".equals(d.get("status"))) throw new ApiError(404, "Không tìm thấy tài liệu.");
        return d;
    }

    /* ----------------------------- Bảng route ----------------------------- */
    static {
        // ===== Công khai =====
        route("POST", "/auth/login", false, c -> {
            JsonObject b = c.body();
            Reader r = ReaderDao.login(need(b, "login"), need(b, "password"));
            if (r == null) throw new ApiError(401, "Sai mã thẻ/email hoặc mật khẩu.");
            return Map.of("token", Jwt.sign(r.id(), TOKEN_TTL), "reader", readerJson(r));
        });
        // Độc giả tự đăng ký: tạo thẻ "Bạn đọc tự do" hiệu lực 1 năm rồi đăng nhập luôn.
        route("POST", "/auth/register", false, c -> {
            JsonObject b = c.body();
            Reader r = ReaderDao.selfRegister(need(b, "name"), need(b, "phone"), need(b, "email"), need(b, "password"));
            return Map.of("token", Jwt.sign(r.id(), TOKEN_TTL), "reader", readerJson(r));
        });
        route("GET", "/genres", false, c -> DocDao.genres());
        route("GET", "/home", false, c -> Map.of("newest", DocDao.newest(8), "featured", DocDao.featured(8),
                "popularByGenre", DocDao.popularDigitalByGenre(4), "genres", DocDao.genres()));
        route("GET", "/docs", false, c -> {
            String fmt = c.q("format");
            DocDao.Filter f = new DocDao.Filter(c.q("q"), c.q("author"), c.q("year").isEmpty() ? null : c.qi("year", 0),
                    c.q("genre").isEmpty() ? null : c.qi("genre", 0), "print".equals(fmt) || "digital".equals(fmt) ? fmt : null,
                    "1".equals(c.q("available")), true);
            Page p = DocDao.search(f, Math.max(1, c.qi("page", 1)), Math.min(50, Math.max(1, c.qi("size", 12))));
            return Map.of("total", p.total(), "items", p.items());
        });
        route("GET", "/docs/(\\d+)", false, c -> {
            int id = c.pathId(1);
            Map<String, Object> d = new LinkedHashMap<>(docOr404(id));
            d.put("reviews", PortalDao.reviews(id));
            if (c.me() != null) {
                d.put("access", accessJson(PortalDao.access(c.me().id(), id)));
                d.put("favorite", PortalDao.isFavorite(c.me().id(), id));
                d.put("bookmarks", PortalDao.bookmarks(c.me().id(), id));
            }
            return d;
        });
        route("GET", "/docs/(\\d+)/reviews", false, c -> PortalDao.reviews(c.pathId(1)));

        // ===== Hồ sơ cá nhân =====
        route("GET", "/me", true, c -> readerJson(c.me()));
        route("PUT", "/me", true, c -> {
            JsonObject b = c.body();
            ReaderDao.updateContact(c.me().id(), need(b, "phone"), need(b, "email"));
            return readerJson(ReaderDao.findById(c.me().id()));
        });
        route("PUT", "/me/password", true, c -> {
            JsonObject b = c.body();
            ReaderDao.changePassword(c.me().id(), need(b, "oldPassword"), need(b, "newPassword"));
            return Map.of("ok", true);
        });

        // ===== Tủ sách cá nhân =====
        route("GET", "/me/loans", true, c -> {
            List<Map<String, Object>> lines = LoanService.activeLinesOfReader(c.me().id());
            for (Map<String, Object> l : lines)             // gia hạn trực tuyến: tối đa 1 lần, chưa quá hạn (máy chủ kiểm tra lại đầy đủ khi gia hạn)
                l.put("canRenew", ((Number) l.get("renewals")).intValue() == 0 && ((Number) l.get("lateDays")).intValue() == 0);
            return lines;
        });
        route("GET", "/me/loan-history", true, c -> LoanService.historyOfReader(c.me().id()));
        route("GET", "/me/reservations", true, c -> ReserveDao.forReader(c.me().id()));
        route("GET", "/me/favorites", true, c -> PortalDao.favorites(c.me().id()));
        route("GET", "/me/history", true, c -> PortalDao.readingHistory(c.me().id()));
        route("GET", "/me/notifications", true, c -> PortalDao.notifications(c.me().id()));
        route("POST", "/me/notifications/read", true, c -> { PortalDao.markAllRead(c.me().id()); return Map.of("ok", true); });
        route("POST", "/loans/lines/(\\d+)/renew", true, c ->
                Map.of("newDue", LoanService.renew(c.pathId(1), c.me().id(), true).toString()));

        // ===== Đọc tài liệu số =====
        route("GET", "/docs/(\\d+)/access", true, c -> accessJson(PortalDao.access(c.me().id(), c.pathId(1))));
        route("POST", "/docs/(\\d+)/borrow-digital", true, c -> {          // độc giả tự mượn bản số (kiểm tra hạn mức + số người đọc đồng thời)
            docOr404(c.pathId(1));
            int slip = LoanService.borrow(c.me().id(), null, List.of(), List.of(c.pathId(1)));
            return Map.of("slipId", slip, "access", accessJson(PortalDao.access(c.me().id(), c.pathId(1))));
        });
        route("GET", "/docs/(\\d+)/file", true, c -> {                      // tải/đọc tệp: kiểm tra quyền rồi mới phát tệp
            int id = c.pathId(1);
            Access a = PortalDao.access(c.me().id(), id);
            if (!a.allowed()) throw new ApiError(403, a.reason());
            String rel = DocDao.filePath(id);
            Path file = STORAGE.resolve(rel == null ? "" : rel).normalize();
            if (rel == null || !file.startsWith(STORAGE) || !Files.isRegularFile(file))      // chống đọc file ngoài thư mục lưu trữ
                throw new ApiError(404, "Không tìm thấy tệp tài liệu trên máy chủ.");
            String name = file.getFileName().toString().toLowerCase();
            c.resp.setContentType(name.endsWith(".pdf") ? "application/pdf" : name.endsWith(".epub") ? "application/epub+zip" : "application/octet-stream");
            c.resp.setContentLengthLong(Files.size(file));
            c.resp.setHeader("Content-Disposition", "inline; filename=\"" + id + name.substring(name.lastIndexOf('.')) + "\"");
            c.resp.setHeader("Cache-Control", "private, no-store");
            Files.copy(file, c.resp.getOutputStream());
            return null;
        });
        route("POST", "/docs/(\\d+)/open", true, c -> {                      // ghi nhận 1 lượt đọc
            if (!PortalDao.access(c.me().id(), c.pathId(1)).allowed()) throw new ApiError(403, "Bạn chưa có quyền đọc tài liệu này.");
            PortalDao.recordRead(c.me().id(), c.pathId(1));
            return Map.of("ok", true);
        });
        route("POST", "/docs/(\\d+)/progress", true, c -> { PortalDao.saveProgress(c.me().id(), c.pathId(1), needInt(c.body(), "page")); return Map.of("ok", true); });
        route("GET", "/docs/(\\d+)/bookmarks", true, c -> PortalDao.bookmarks(c.me().id(), c.pathId(1)));
        route("POST", "/docs/(\\d+)/bookmarks", true, c -> {
            JsonObject b = c.body();
            int id = PortalDao.addBookmark(c.me().id(), c.pathId(1), needInt(b, "page"), b.has("note") && !b.get("note").isJsonNull() ? b.get("note").getAsString() : null);
            return Map.of("id", id);
        });
        route("DELETE", "/bookmarks/(\\d+)", true, c -> { PortalDao.deleteBookmark(c.me().id(), c.pathId(1)); return Map.of("ok", true); });

        // ===== Yêu thích, đánh giá =====
        route("PUT", "/docs/(\\d+)/favorite", true, c -> { PortalDao.setFavorite(c.me().id(), c.pathId(1), true); return Map.of("favorite", true); });
        route("DELETE", "/docs/(\\d+)/favorite", true, c -> { PortalDao.setFavorite(c.me().id(), c.pathId(1), false); return Map.of("favorite", false); });
        route("POST", "/docs/(\\d+)/reviews", true, c -> {
            JsonObject b = c.body();
            int rating = needInt(b, "rating");
            if (rating < 1 || rating > 5) throw new BizException("Điểm đánh giá phải từ 1 đến 5.");
            PortalDao.saveReview(c.me().id(), c.pathId(1), rating, b.has("comment") && !b.get("comment").isJsonNull() ? b.get("comment").getAsString().trim() : null);
            return PortalDao.reviews(c.pathId(1));
        });

        // ===== Đặt trước / xin cấp quyền =====
        route("POST", "/reservations", true, c -> {
            JsonObject b = c.body();
            String kind = need(b, "kind");
            if (!kind.equals("IN") && !kind.equals("SO")) throw new BizException("Loại yêu cầu không hợp lệ.");
            return Map.of("id", ReserveDao.create(c.me().id(), needInt(b, "docId"), kind));
        });
        route("DELETE", "/reservations/(\\d+)", true, c -> { ReserveDao.cancel(c.pathId(1), c.me().id()); return Map.of("ok", true); });
    }
}
