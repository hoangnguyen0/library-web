<%-- Tổng quan: chỉ số nhanh, thống kê ca làm việc, yêu cầu chờ duyệt, phiếu gần đây, độc giả quá hạn. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Tổng quan"/></jsp:include>
<div class="row g-3 mb-3">
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g1"><i class="bi bi-book"></i></div><div><div class="num">${tq.docs}</div><div class="lbl">Đầu tài liệu</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g2"><i class="bi bi-upc-scan"></i></div><div><div class="num">${tq.copies}</div><div class="lbl">Bản sao vật lý</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g4"><i class="bi bi-file-earmark-pdf"></i></div><div><div class="num">${tq.digital}</div><div class="lbl">Tài liệu số</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g3"><i class="bi bi-people"></i></div><div><div class="num">${tq.readers}</div><div class="lbl">Độc giả</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g6"><i class="bi bi-arrow-left-right"></i></div><div><div class="num">${tq.activeLoans}</div><div class="lbl">Phiếu đang mượn</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g5"><i class="bi bi-exclamation-triangle"></i></div><div><div class="num">${tq.overdueLoans}</div><div class="lbl">Phiếu quá hạn</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g1"><i class="bi bi-bookmark-check"></i></div><div><div class="num">${pending}</div><div class="lbl">Yêu cầu chờ duyệt</div></div></div></div>
    <div class="col-6 col-xl-3"><div class="card kpi"><div class="ico g4"><i class="bi bi-cash-stack"></i></div><div><div class="num fs-5"><fmt:formatNumber value="${tq.revenue}" pattern="#,##0"/> đ</div><div class="lbl">Doanh thu phí phạt/dịch vụ</div></div></div></div>
</div>
<div class="alert alert-light border"><i class="bi bi-person-check"></i> Ca làm việc hôm nay của bạn: đã xử lý <b>${shift.borrowed}</b> lượt mượn và <b>${shift.returned}</b> lượt trả.</div>
<div class="row g-3">
    <div class="col-lg-7"><div class="card h-100"><div class="card-header"><i class="bi bi-clock-history"></i> Phiếu gần đây</div>
        <ul class="list-group list-group-flush">
        <c:forEach var="p" items="${recent}">
            <li class="list-group-item d-flex justify-content-between align-items-center">
                <div><a href="${ctx}/loans?action=detail&id=${p.id}"><b>#${p.id}</b></a> · <c:out value="${p.readerName}"/><br><small class="text-secondary"><c:out value="${p.titles}"/></small></div>
                <span class="badge ${p.status == 'Đang mượn' ? 'text-bg-primary' : p.status == 'Đã trả' ? 'text-bg-success' : p.status == 'Quá hạn' ? 'text-bg-danger' : 'text-bg-secondary'}">${p.status}</span>
            </li>
        </c:forEach>
        <c:if test="${empty recent}"><li class="list-group-item text-center text-secondary py-4">Chưa có phiếu mượn.</li></c:if>
        </ul></div></div>
    <div class="col-lg-5"><div class="card h-100"><div class="card-header"><i class="bi bi-exclamation-triangle"></i> Độc giả đang quá hạn</div>
        <ul class="list-group list-group-flush">
        <c:forEach var="o" items="${overdue}">
            <li class="list-group-item d-flex justify-content-between"><span><b><c:out value="${o.name}"/></b> (${o.cardNo})<br><small class="text-secondary">${o.items} mục · trễ tối đa ${o.maxLateDays} ngày</small></span>
                <span class="text-danger fw-semibold"><fmt:formatNumber value="${o.estFine}" pattern="#,##0"/> đ</span></li>
        </c:forEach>
        <c:if test="${empty overdue}"><li class="list-group-item text-center text-secondary py-4">Không có độc giả quá hạn 🎉</li></c:if>
        </ul></div></div>
</div>
<jsp:include page="footer.jsp"/>
