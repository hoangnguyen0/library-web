package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.AccountDao;
import lib.core.Db;
import lib.core.Models.Account;
import java.io.IOException;

/** Đăng nhập quản trị (/login): kiểm tra username/mật khẩu, trạng thái hoạt động; lưu thông tin vào Session. */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        if (s != null && s.getAttribute("user") != null) { redirect(req, resp, "/home"); return; }
        forward(req, resp, "login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String u = str(req, "username"), p = req.getParameter("password") == null ? "" : req.getParameter("password");
        if (u.isEmpty() || p.isEmpty()) { req.setAttribute("err", "Vui lòng nhập tên đăng nhập và mật khẩu."); forward(req, resp, "login.jsp"); return; }
        try {
            Account a = AccountDao.login(u, p);
            if (a == null) req.setAttribute("err", "Sai tên đăng nhập hoặc mật khẩu.");
            else if (!a.active()) req.setAttribute("err", "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.");
            else {
                req.getSession();
                req.changeSessionId();                           // đổi Session ID sau khi đăng nhập (chống session fixation)
                HttpSession s = req.getSession();
                s.setAttribute("user", a);
                // Các thuộc tính đơn giản cho JSP (EL của Tomcat 10.1 chưa đọc được record)
                s.setAttribute("uName", a.name());
                s.setAttribute("uRole", a.roleName());
                s.setAttribute("uAdmin", a.isAdmin());
                s.setMaxInactiveInterval(30 * 60);
                redirect(req, resp, "/home");
                return;
            }
        } catch (Db.DbException e) { req.setAttribute("err", "Không kết nối được CSDL: " + e.getMessage()); }
        forward(req, resp, "login.jsp");
    }
}
