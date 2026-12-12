package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.*;
import java.io.IOException;
import java.util.Map;

/** Trang tổng quan (/home): chỉ số nhanh, giao dịch gần đây, phiếu quá hạn và thống kê ca làm việc của người đăng nhập. */
@WebServlet("/home")
public class HomeServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("tq", StatsDao.totals());
        req.setAttribute("recent", LoanService.search(LoanService.Filter.none()).stream().limit(6).toList());
        req.setAttribute("overdue", StatsDao.overdueReaders());
        Map<String, Object> shift = LoanService.shiftStats(me(req).id());
        req.setAttribute("shift", shift);
        req.setAttribute("pending", ReserveDao.list(K.PENDING).size());
        forward(req, resp, "home.jsp");
    }
}
