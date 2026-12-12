package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.AccountDao;
import java.io.IOException;

/** Hồ sơ nhân viên và đổi mật khẩu (/profile). */
@WebServlet("/profile")
public class ProfileServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException { forward(req, resp, "profile.jsp"); }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String o = nz(req.getParameter("oldPassword")), n = nz(req.getParameter("newPassword")), c = nz(req.getParameter("confirm"));
        String err = null;
        if (n.length() < 6) err = "Mật khẩu mới phải có ít nhất 6 ký tự.";
        else if (!n.equals(c)) err = "Mật khẩu nhập lại không khớp.";
        else if (n.equals(o)) err = "Mật khẩu mới phải khác mật khẩu hiện tại.";
        else if (!AccountDao.changePassword(me(req), o, n)) err = "Mật khẩu hiện tại không đúng.";
        if (err == null) { flashOk(req, "Đã đổi mật khẩu thành công."); redirect(req, resp, "/profile"); return; }
        req.setAttribute("err", err);
        forward(req, resp, "profile.jsp");
    }
    private static String nz(String s) { return s == null ? "" : s; }
}
