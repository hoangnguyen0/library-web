package lib.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.StatsDao;
import java.io.IOException;
import java.time.Year;

/** Thống kê & báo cáo (/stats): chỉ số tổng quan, lượt mượn/đọc theo ngày-tháng-năm, theo thể loại, top tài liệu, độc giả tích cực / quá hạn. */
@WebServlet("/stats")
public class StatsServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int year = intParam(req, "year", Year.now().getValue());
        req.setAttribute("year", year);
        req.setAttribute("tq", StatsDao.totals());
        req.setAttribute("day", StatsDao.byDay(30));
        req.setAttribute("month", StatsDao.byMonth(year));
        req.setAttribute("yearly", StatsDao.byYear());
        req.setAttribute("genre", StatsDao.byGenre());
        req.setAttribute("topDocs", StatsDao.topDocs(10));
        req.setAttribute("topReaders", StatsDao.topReaders(10));
        req.setAttribute("overdue", StatsDao.overdueReaders());
        forward(req, resp, "stats.jsp");
    }
}
