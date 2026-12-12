<%-- Tra cứu phiếu mượn trả theo mã phiếu, độc giả, tài liệu, thủ thư, khoảng thời gian và trạng thái. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Phiếu mượn trả"/></jsp:include>
<form method="get" action="${ctx}/loans" class="card card-body mb-3">
    <div class="row g-2">
        <div class="col-md-2"><input name="id" class="form-control" placeholder="Mã phiếu" value="<c:out value='${param.id}'/>"></div>
        <div class="col-md-2"><input name="reader" class="form-control" placeholder="Độc giả (tên/mã thẻ/SĐT)" value="<c:out value='${param.reader}'/>"></div>
        <div class="col-md-2"><input name="doc" class="form-control" placeholder="Tài liệu" value="<c:out value='${param.doc}'/>"></div>
        <div class="col-md-2"><input name="staff" class="form-control" placeholder="Thủ thư xử lý" value="<c:out value='${param.staff}'/>"></div>
        <div class="col-md-2"><input type="date" name="from" class="form-control" title="Từ ngày" value="<c:out value='${param.from}'/>"></div>
        <div class="col-md-2"><input type="date" name="to" class="form-control" title="Đến ngày" value="<c:out value='${param.to}'/>"></div>
        <div class="col-md-3"><select name="status" class="form-select"><option value="">Mọi trạng thái</option>
            <c:forEach var="s" items="Đang mượn,Quá hạn,Đã trả,Đã hủy"><option ${param.status == s ? 'selected' : ''}>${s}</option></c:forEach></select></div>
        <div class="col-md-3"><button class="btn btn-primary"><i class="bi bi-search"></i> Tìm kiếm</button> <a class="btn btn-secondary" href="${ctx}/loans">Xóa lọc</a></div>
    </div>
</form>
<table class="js-table table table-hover align-middle">
    <thead class="table-dark"><tr><th>Mã phiếu</th><th>Độc giả</th><th>Tài liệu</th><th>Ngày lập</th><th>Thủ thư</th><th>Phí/Phạt (đ)</th><th>Trạng thái</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="p" items="${list}">
        <tr>
            <td><b>#${p.id}</b></td>
            <td><c:out value="${p.readerName}"/><br><small class="text-secondary">${p.cardNo} · ${p.phone}</small></td>
            <td><c:out value="${p.titles}"/></td>
            <td><fmt:formatDate value="${p.borrowedAt}" pattern="dd/MM/yyyy HH:mm"/></td>
            <td><c:out value="${empty p.staffName ? 'Độc giả tự mượn' : p.staffName}"/></td>
            <td class="text-end"><fmt:formatNumber value="${p.total}" pattern="#,##0"/></td>
            <td><span class="badge ${p.status == 'Đang mượn' ? 'text-bg-primary' : p.status == 'Đã trả' ? 'text-bg-success' : p.status == 'Quá hạn' ? 'text-bg-danger' : 'text-bg-secondary'}">${p.status}</span></td>
            <td><a class="btn btn-sm btn-info" href="${ctx}/loans?action=detail&id=${p.id}">Chi tiết</a></td>
        </tr>
    </c:forEach>
    <c:if test="${empty list}"><tr><td colspan="8" class="text-center text-secondary py-4">Không có phiếu nào phù hợp.</td></tr></c:if>
    </tbody>
</table>
<jsp:include page="footer.jsp"/>
