package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.*;
import lib.core.Models.Slip;
import java.io.IOException;

/**
 * Quản lý phiếu mượn trả (/loans): tra cứu theo mã phiếu, độc giả, tài liệu, thủ thư, khoảng thời gian, trạng thái;
 * xem chi tiết; hủy phiếu (không cho hủy phiếu đã phát sinh giao dịch trả hoặc đã hoàn tất).
 */
@WebServlet("/loans")
public class LoanAdminServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("detail".equals(str(req, "action"))) {
            Slip s = LoanService.slip(intParam(req, "id", 0));
            if (s == null) { flashErr(req, "Không tìm thấy phiếu mượn."); redirect(req, resp, "/loans"); return; }
            req.setAttribute("slip", s.header());
            req.setAttribute("lines", s.lines());
            forward(req, resp, "loan-detail.jsp");
            return;
        }
        LoanService.Filter f = new LoanService.Filter(str(req, "id"), str(req, "reader"), str(req, "doc"), str(req, "staff"),
                date(req, "from"), date(req, "to"), str(req, "status"), 0);
        req.setAttribute("list", LoanService.search(f));
        forward(req, resp, "loans.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = intParam(req, "id", 0);
        if ("cancel".equals(str(req, "action"))) {
            try { LoanService.cancelSlip(id); flashOk(req, "Đã hủy phiếu #" + id + "; các bản sao được trả về kệ."); }
            catch (BizException e) { flashErr(req, e.getMessage()); }
            catch (Db.DbException e) { flashErr(req, dbMessage(e)); }
        }
        redirect(req, resp, "/loans?action=detail&id=" + id);
    }
}
