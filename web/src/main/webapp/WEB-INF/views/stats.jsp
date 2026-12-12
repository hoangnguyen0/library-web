<%-- Thống kê & báo cáo: tổng quan, lượt mượn/đọc theo ngày-tháng-năm, theo thể loại, top tài liệu, độc giả tích cực / quá hạn (bảng + biểu đồ Chart.js). --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Thống kê & báo cáo"/></jsp:include>
<div class="row g-3 mb-3">
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g1"><i class="bi bi-book"></i></div><div><div class="num">${tq.docs}</div><div class="lbl">Đầu tài liệu</div></div></div></div>
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g2"><i class="bi bi-upc-scan"></i></div><div><div class="num">${tq.copies}</div><div class="lbl">Bản sao</div></div></div></div>
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g4"><i class="bi bi-file-earmark-pdf"></i></div><div><div class="num">${tq.digital}</div><div class="lbl">Tài liệu số</div></div></div></div>
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g3"><i class="bi bi-people"></i></div><div><div class="num">${tq.readers}</div><div class="lbl">Độc giả</div></div></div></div>
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g6"><i class="bi bi-arrow-left-right"></i></div><div><div class="num">${tq.activeLoans}</div><div class="lbl">Đang mượn</div></div></div></div>
    <div class="col-6 col-xl"><div class="card kpi"><div class="ico g5"><i class="bi bi-exclamation-triangle"></i></div><div><div class="num">${tq.overdueLoans}</div><div class="lbl">Quá hạn</div></div></div></div>
    <div class="col-12 col-xl"><div class="card kpi"><div class="ico g4"><i class="bi bi-cash-stack"></i></div><div><div class="num fs-5"><fmt:formatNumber value="${tq.revenue}" pattern="#,##0"/> đ</div><div class="lbl">Doanh thu phí phạt/dịch vụ</div></div></div></div>
</div>
<div class="row g-3 mb-3">
    <div class="col-lg-6"><div class="card"><div class="card-header">Lượt mượn / đọc 30 ngày gần nhất</div><div class="card-body"><canvas id="chDay" height="150"></canvas></div></div></div>
    <div class="col-lg-6"><div class="card"><div class="card-header d-flex justify-content-between"><span>Theo tháng năm ${year}</span>
        <form method="get" action="${ctx}/stats"><input type="number" name="year" value="${year}" class="form-control form-control-sm" style="width:90px" onchange="this.form.submit()"></form></div>
        <div class="card-body"><canvas id="chMonth" height="150"></canvas></div></div></div>
    <div class="col-lg-6"><div class="card"><div class="card-header">Theo thể loại</div><div class="card-body"><canvas id="chGenre" height="150"></canvas></div></div></div>
    <div class="col-lg-6"><div class="card"><div class="card-header">Theo năm</div><div class="card-body"><canvas id="chYear" height="150"></canvas></div></div></div>
</div>
<div class="row g-3">
    <div class="col-lg-6"><h6>🏆 Top 10 tài liệu được mượn/đọc nhiều nhất</h6>
        <table class="table table-sm"><thead class="table-dark"><tr><th>#</th><th>Tài liệu</th><th>Tác giả</th><th class="text-end">Mượn</th><th class="text-end">Đọc</th></tr></thead><tbody>
        <c:forEach var="d" items="${topDocs}" varStatus="s"><tr><td>${s.count}</td><td><c:out value="${d.title}"/></td><td><c:out value="${d.author}"/></td><td class="text-end">${d.borrows}</td><td class="text-end">${d.reads}</td></tr></c:forEach></tbody></table></div>
    <div class="col-lg-6"><h6>⭐ Độc giả mượn tích cực</h6>
        <table class="table table-sm"><thead class="table-dark"><tr><th>#</th><th>Độc giả</th><th>Loại</th><th class="text-end">Lượt mượn</th></tr></thead><tbody>
        <c:forEach var="d" items="${topReaders}" varStatus="s"><tr><td>${s.count}</td><td><c:out value="${d.name}"/> (${d.cardNo})</td><td>${d.type}</td><td class="text-end">${d.borrows}</td></tr></c:forEach></tbody></table></div>
    <div class="col-12"><h6>⏰ Độc giả đang quá hạn</h6>
        <table class="table table-sm"><thead class="table-dark"><tr><th>Độc giả</th><th>SĐT</th><th class="text-end">Số mục</th><th class="text-end">Trễ tối đa (ngày)</th><th class="text-end">Phạt dự kiến (đ)</th></tr></thead><tbody>
        <c:forEach var="o" items="${overdue}"><tr><td><c:out value="${o.name}"/> (${o.cardNo})</td><td>${o.phone}</td><td class="text-end">${o.items}</td><td class="text-end">${o.maxLateDays}</td><td class="text-end"><fmt:formatNumber value="${o.estFine}" pattern="#,##0"/></td></tr></c:forEach>
        <c:if test="${empty overdue}"><tr><td colspan="5" class="text-center text-secondary">Không có.</td></tr></c:if></tbody></table></div>
</div>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
<script>
    // Vẽ biểu đồ 2 chuỗi (mượn, đọc). Nhãn và số liệu do JSP in ra từ danh sách StatsServlet gửi sang.
    function draw(id, type, labels, borrows, reads) {
        new Chart(document.getElementById(id), { type: type,
            data: { labels: labels, datasets: [
                { label: 'Lượt mượn', data: borrows, backgroundColor: '#6366f1', borderColor: '#6366f1', tension: .3 },
                { label: 'Lượt đọc/tải số', data: reads, backgroundColor: '#14b8a6', borderColor: '#14b8a6', tension: .3 }] } });
    }
    draw('chDay', 'line', [<c:forEach var="r" items="${day}" varStatus="s">"<fmt:formatDate value='${r.label}' pattern='dd/MM'/>"${s.last ? '' : ','}</c:forEach>],
        [<c:forEach var="r" items="${day}" varStatus="s">${r.borrows}${s.last ? '' : ','}</c:forEach>], [<c:forEach var="r" items="${day}" varStatus="s">${r.reads}${s.last ? '' : ','}</c:forEach>]);
    draw('chMonth', 'bar', [<c:forEach var="r" items="${month}" varStatus="s">"T${r.label}"${s.last ? '' : ','}</c:forEach>],
        [<c:forEach var="r" items="${month}" varStatus="s">${r.borrows}${s.last ? '' : ','}</c:forEach>], [<c:forEach var="r" items="${month}" varStatus="s">${r.reads}${s.last ? '' : ','}</c:forEach>]);
    draw('chGenre', 'bar', [<c:forEach var="r" items="${genre}" varStatus="s">"<c:out value='${r.label}'/>"${s.last ? '' : ','}</c:forEach>],
        [<c:forEach var="r" items="${genre}" varStatus="s">${r.borrows}${s.last ? '' : ','}</c:forEach>], [<c:forEach var="r" items="${genre}" varStatus="s">${r.reads}${s.last ? '' : ','}</c:forEach>]);
    draw('chYear', 'bar', [<c:forEach var="r" items="${yearly}" varStatus="s">"${r.label}"${s.last ? '' : ','}</c:forEach>],
        [<c:forEach var="r" items="${yearly}" varStatus="s">${r.borrows}${s.last ? '' : ','}</c:forEach>], [<c:forEach var="r" items="${yearly}" varStatus="s">${r.reads}${s.last ? '' : ','}</c:forEach>]);
</script>
<jsp:include page="footer.jsp"/>
