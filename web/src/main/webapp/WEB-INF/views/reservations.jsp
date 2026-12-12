<%-- Duyệt/hủy yêu cầu đặt trước sách giấy và yêu cầu cấp quyền tài liệu số từ cổng độc giả. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Đặt trước & cấp quyền tài liệu số"/></jsp:include>
<form method="get" action="${ctx}/reservations" class="mb-3 d-flex gap-2">
    <select name="status" class="form-select" style="max-width:240px" onchange="this.form.submit()"><option value="">Mọi trạng thái</option>
        <c:forEach var="s" items="Chờ duyệt,Sẵn sàng nhận,Hoàn tất,Đã hủy"><option ${param.status == s ? 'selected' : ''}>${s}</option></c:forEach></select>
</form>
<table class="js-table table table-hover align-middle">
    <thead class="table-dark"><tr><th>Mã</th><th>Độc giả</th><th>Tài liệu</th><th>Loại yêu cầu</th><th>Bản sao giữ</th><th>Ngày yêu cầu</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
    <tbody>
    <c:forEach var="r" items="${list}">
        <tr>
            <td>#${r.id}</td><td><c:out value="${r.readerName}"/> <small class="text-secondary">(${r.cardNo})</small></td><td><c:out value="${r.title}"/></td>
            <td>${r.kind == 'IN' ? 'Đặt trước sách giấy' : 'Cấp quyền tài liệu số'}</td><td>${r.barcode}</td>
            <td><fmt:formatDate value="${r.requestedAt}" pattern="dd/MM/yyyy HH:mm"/></td>
            <td><span class="badge ${r.status == 'Chờ duyệt' ? 'text-bg-warning' : r.status == 'Sẵn sàng nhận' ? 'text-bg-info' : r.status == 'Hoàn tất' ? 'text-bg-success' : 'text-bg-secondary'}">${r.status}</span></td>
            <td style="white-space:nowrap">
                <c:if test="${r.status == 'Chờ duyệt'}">
                    <form method="post" action="${ctx}/reservations" class="d-inline"><input type="hidden" name="action" value="approve"><input type="hidden" name="id" value="${r.id}">
                        <button class="btn btn-sm btn-success"><i class="bi bi-check2"></i> Duyệt</button></form>
                </c:if>
                <c:if test="${r.status == 'Chờ duyệt' or r.status == 'Sẵn sàng nhận'}">
                    <form method="post" action="${ctx}/reservations" class="d-inline" onsubmit="return confirm('Hủy yêu cầu này?')"><input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${r.id}">
                        <button class="btn btn-sm btn-outline-danger">Hủy</button></form>
                </c:if>
            </td>
        </tr>
    </c:forEach>
    <c:if test="${empty list}"><tr><td colspan="8" class="text-center text-secondary py-4">Không có yêu cầu nào.</td></tr></c:if>
    </tbody>
</table>
<jsp:include page="footer.jsp"/>
