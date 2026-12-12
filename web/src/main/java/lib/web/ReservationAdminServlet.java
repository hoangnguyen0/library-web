package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.*;
import java.io.IOException;

/** Duyệt hoặc hủy yêu cầu đặt trước sách giấy / yêu cầu cấp quyền tài liệu số từ cổng độc giả (/reservations). */
@WebServlet("/reservations")
public class ReservationAdminServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("list", ReserveDao.list(str(req, "status")));
        forward(req, resp, "reservations.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = intParam(req, "id", 0);
        try {
            if ("approve".equals(str(req, "action"))) flashOk(req, ReserveDao.approve(id, me(req).id()));
            else if ("cancel".equals(str(req, "action"))) { ReserveDao.cancel(id, null); flashOk(req, "Đã hủy yêu cầu."); }
        } catch (BizException e) { flashErr(req, e.getMessage()); }
        catch (Db.DbException e) { flashErr(req, dbMessage(e)); }
        redirect(req, resp, "/reservations");
    }
}
