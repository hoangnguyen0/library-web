package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lib.core.Db;
import lib.core.Models.Account;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;

/** Lớp cha của các Servlet trang quản trị: đọc tham số, thông báo flash (Post-Redirect-Get), forward/redirect. */
public abstract class BaseServlet extends HttpServlet {
    protected Account me(HttpServletRequest r) { return (Account) r.getSession().getAttribute("user"); }

    protected void flashOk(HttpServletRequest r, String m)  { r.getSession().setAttribute("flashMsg", m); }
    protected void flashErr(HttpServletRequest r, String m) { r.getSession().setAttribute("flashErr", m); }

    protected String str(HttpServletRequest r, String n) { String v = r.getParameter(n); return v == null ? "" : v.trim(); }
    protected int intParam(HttpServletRequest r, String n, int def) {
        try { return Integer.parseInt(str(r, n)); } catch (NumberFormatException e) { return def; }
    }
    protected LocalDate date(HttpServletRequest r, String n) {
        try { String v = str(r, n); return v.isEmpty() ? null : LocalDate.parse(v); } catch (Exception e) { return null; }
    }
    protected void forward(HttpServletRequest rq, HttpServletResponse rs, String view) throws ServletException, IOException {
        rq.getRequestDispatcher("/WEB-INF/views/" + view).forward(rq, rs);
    }
    protected void redirect(HttpServletRequest rq, HttpServletResponse rs, String path) throws IOException {
        rs.sendRedirect(rq.getContextPath() + path);
    }
    /** Dịch lỗi SQL Server thành thông báo dễ hiểu. */
    protected String dbMessage(Db.DbException e) {
        if (e.isInUse()) return "Không thể thực hiện vì dữ liệu này đang được sử dụng ở nơi khác (phiếu mượn, bản sao, tài liệu...).";
        if (e.isDuplicate()) return "Dữ liệu bị trùng với bản ghi đã có.";
        return "Lỗi cơ sở dữ liệu: " + e.getMessage();
    }
    protected static Date sqlDate(LocalDate d) { return d == null ? null : Date.valueOf(d); }
}
