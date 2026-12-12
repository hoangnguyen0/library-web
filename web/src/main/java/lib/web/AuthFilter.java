package lib.web;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import lib.core.Models.Account;
import java.io.IOException;
import java.util.List;

/**
 * Bộ lọc bảo vệ trang quản trị: đặt UTF-8, bắt buộc đăng nhập (Session) và phân quyền theo vai trò.
 *  - ADMIN: dùng mọi chức năng.   - THUTHU: không vào Tài khoản, Chính sách, Thống kê.
 * /api/* (REST, xác thực bằng JWT) và /portal/* (cổng độc giả React) không đi qua bộ lọc này.
 */
@WebFilter("/*")
public class AuthFilter implements Filter {
    private static final List<String> ADMIN_ONLY = List.of("/admin/accounts", "/admin/policies", "/stats");

    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) rq;
        HttpServletResponse resp = (HttpServletResponse) rs;
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (path.equals("/") || path.equals("/index.jsp") || path.equals("/login") || path.startsWith("/assets/")
                || path.startsWith("/api/") || path.equals("/api") || path.startsWith("/portal")) {
            chain.doFilter(rq, rs);
            return;
        }
        HttpSession session = req.getSession(false);
        Account user = session == null ? null : (Account) session.getAttribute("user");
        if (user == null) { resp.sendRedirect(req.getContextPath() + "/login"); return; }
        if (!user.isAdmin() && ADMIN_ONLY.stream().anyMatch(path::startsWith)) {
            session.setAttribute("flashErr", "Bạn không có quyền truy cập chức năng này (chỉ dành cho Quản trị viên).");
            resp.sendRedirect(req.getContextPath() + "/home");
            return;
        }
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");   // không cho Back xem lại trang sau khi đăng xuất
        chain.doFilter(rq, rs);
    }
}
