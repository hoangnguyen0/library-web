<%-- Chi tiết phiếu mượn: thông tin chung, từng dòng (bản sao/tài liệu số), hạn trả, phạt; nút hủy phiếu khi hợp lệ. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Chi tiết phiếu mượn"/></jsp:include>
<%-- Chỉ được hủy khi phiếu chưa hoàn tất và chưa có dòng nào được trả --%>
<c:set var="canCancel" value="${slip.status == 'Đang mượn' or slip.status == 'Quá hạn'}"/>
<c:forEach var="l" items="${lines}"><c:if test="${l.status != 'Đang mượn'}"><c:set var="canCancel" value="false"/></c:if></c:forEach>
<div class="no-print mb-3"><a href="${ctx}/loans" class="btn btn-sm btn-outline-secondary"><i class="bi bi-arrow-left"></i> Quay lại</a>
    <button class="btn btn-sm btn-outline-primary" onclick="window.print()"><i class="bi bi-printer"></i> In phiếu</button></div>
<div class="card mb-3"><div class="card-header d-flex justify-content-between">
    <b>Phiếu mượn #${slip.id}</b>
    <span class="badge ${slip.status == 'Đang mượn' ? 'text-bg-primary' : slip.status == 'Đã trả' ? 'text-bg-success' : slip.status == 'Quá hạn' ? 'text-bg-danger' : 'text-bg-secondary'}">${slip.status}</span></div>
    <div class="card-body"><dl class="row mb-0">
        <dt class="col-sm-3">Độc giả</dt><dd class="col-sm-9"><c:out value="${slip.readerName}"/> (${slip.cardNo}) · ${slip.phone}</dd>
        <dt class="col-sm-3">Ngày lập</dt><dd class="col-sm-9"><fmt:formatDate value="${slip.borrowedAt}" pattern="dd/MM/yyyy HH:mm"/></dd>
        <dt class="col-sm-3">Thủ thư</dt><dd class="col-sm-9"><c:out value="${empty slip.staffName ? 'Độc giả tự mượn bản số' : slip.staffName}"/></dd>
        <dt class="col-sm-3">Tổng phí/phạt</dt><dd class="col-sm-9 fw-bold"><fmt:formatNumber value="${slip.total}" pattern="#,##0"/> đ</dd>
    </dl></div></div>
<table class="table align-middle">
    <thead class="table-dark"><tr><th>Tài liệu</th><th>Loại</th><th>Barcode</th><th>Hạn trả</th><th>Ngày trả</th><th>Gia hạn</th><th class="text-end">Phí</th><th class="text-end">Phạt</th><th class="text-end">Bồi thường</th><th>Trạng thái</th></tr></thead>
    <tbody>
    <c:forEach var="l" items="${lines}">
        <tr class="${l.status == 'Đang mượn' and l.lateDays > 0 ? 'table-danger' : ''}">
            <td><c:out value="${l.title}"/></td><td>${l.kind == 'IN' ? 'Sách in' : 'Tài liệu số'}</td><td>${l.barcode}</td>
            <td><fmt:formatDate value="${l.due}" pattern="dd/MM/yyyy"/><c:if test="${l.status == 'Đang mượn' and l.lateDays > 0}"><br><small class="text-danger">Trễ ${l.lateDays} ngày</small></c:if></td>
            <td><fmt:formatDate value="${l.returnedAt}" pattern="dd/MM/yyyy HH:mm"/></td><td>${l.renewals}</td>
            <td class="text-end"><fmt:formatNumber value="${l.fee}" pattern="#,##0"/></td>
            <td class="text-end"><fmt:formatNumber value="${l.status == 'Đang mượn' ? l.estFine : l.fine}" pattern="#,##0"/></td>
            <td class="text-end"><fmt:formatNumber value="${l.compensation}" pattern="#,##0"/></td>
            <td>${l.status}<c:if test="${not empty l.condition}"> <small class="text-secondary">(${l.condition})</small></c:if></td>
        </tr>
    </c:forEach>
    </tbody>
</table>
<c:if test="${canCancel}">
    <form method="post" action="${ctx}/loans" class="no-print" onsubmit="return confirm('Hủy phiếu này? Các bản sao sẽ được trả về kệ.')">
        <input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${slip.id}">
        <button class="btn btn-danger"><i class="bi bi-x-circle"></i> Hủy phiếu</button></form>
</c:if>
<c:if test="${not canCancel and slip.status != 'Đã hủy'}"><p class="text-secondary no-print"><i class="bi bi-info-circle"></i> Phiếu đã phát sinh giao dịch trả hoặc đã hoàn tất nên không thể hủy.</p></c:if>
<jsp:include page="footer.jsp"/>
