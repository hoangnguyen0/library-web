<%-- Trang CRUD dùng chung cho mọi danh mục: biểu mẫu và bảng được dựng tự động từ cấu hình Module (lib.web.crud.Modules). --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="${module.title}"/></jsp:include>
<c:set var="editing" value="${not empty item and item[module.pk] > 0}"/>
<div class="row g-3">
<div class="col-xl-4">
    <div class="card"><div class="card-header"><i class="bi bi-${module.icon}"></i> ${editing ? 'Cập nhật' : 'Thêm mới'}</div>
    <div class="card-body">
        <c:if test="${not empty module.note}"><div class="alert alert-info py-2 small">${module.note}</div></c:if>
        <form method="post" action="${ctx}/admin/${module.key}" autocomplete="off">
            <input type="hidden" name="action" value="save">
            <input type="hidden" name="id" value="${editing ? item[module.pk] : 0}">
            <div class="row g-2">
            <c:forEach var="f" items="${module.fields}">
                <c:set var="val" value="${empty item ? f.initial : item[f.name]}"/>
                <div class="${f.wide ? 'col-12' : 'col-md-6 col-xl-12'}">
                <c:choose>
                    <c:when test="${f.type == 'checkbox'}">
                        <div class="form-check mt-2"><input class="form-check-input" type="checkbox" name="${f.name}" id="f_${f.name}" ${(empty item ? f.initial == '1' : item[f.name]) ? 'checked' : ''}>
                            <label class="form-check-label" for="f_${f.name}">${f.label}</label></div>
                    </c:when>
                    <c:otherwise>
                        <label class="form-label mb-1">${f.label}<c:if test="${f.required}"> <span class="text-danger">*</span></c:if></label>
                        <c:choose>
                            <c:when test="${f.type == 'textarea'}"><textarea name="${f.name}" rows="3" class="form-control"><c:out value="${val}"/></textarea></c:when>
                            <c:when test="${f.type == 'select'}">
                                <select name="${f.name}" class="form-select">
                                    <c:forEach var="o" items="${f.options}"><option value="${o[0]}" ${val == o[0] ? 'selected' : ''}>${o[1]}</option></c:forEach>
                                </select>
                            </c:when>
                            <c:when test="${f.type == 'lookup'}">
                                <select name="${f.name}" class="form-select">
                                    <option value="">-- Chọn --</option>
                                    <c:forEach var="o" items="${lookups[f.name]}"><option value="${o[0]}" ${val == o[0] ? 'selected' : ''}><c:out value="${o[1]}"/></option></c:forEach>
                                </select>
                            </c:when>
                            <c:when test="${f.type == 'password'}"><input type="password" name="${f.name}" class="form-control" autocomplete="new-password"></c:when>
                            <c:when test="${f.type == 'int' or f.type == 'money'}"><input type="number" name="${f.name}" class="form-control" step="${f.type == 'money' ? 1000 : 1}" value="<c:out value='${val}'/>"></c:when>
                            <c:when test="${f.type == 'date'}"><input type="date" name="${f.name}" class="form-control" value="<c:out value='${val}'/>"></c:when>
                            <c:otherwise><input type="${f.type == 'email' ? 'email' : 'text'}" name="${f.name}" class="form-control" value="<c:out value='${val}'/>"></c:otherwise>
                        </c:choose>
                        <c:if test="${not empty f.help}"><div class="form-text">${f.help}</div></c:if>
                    </c:otherwise>
                </c:choose>
                </div>
            </c:forEach>
            </div>
            <div class="mt-3"><button class="btn btn-primary"><i class="bi bi-check2"></i> Lưu</button>
                <a class="btn btn-secondary" href="${ctx}/admin/${module.key}">Làm mới</a></div>
        </form>
    </div></div>
</div>
<div class="col-xl-8">
    <form class="input-group mb-3" method="get" action="${ctx}/admin/${module.key}">
        <input name="q" class="form-control" placeholder="Tìm kiếm..." value="<c:out value='${param.q}'/>">
        <button class="btn btn-outline-primary"><i class="bi bi-search"></i> Tìm</button>
    </form>
    <table class="js-table table table-hover align-middle">
        <thead class="table-dark"><tr>
            <c:forEach var="c" items="${module.cols}"><th>${c.label}</th></c:forEach>
            <th>Thao tác</th>
        </tr></thead>
        <tbody>
        <c:forEach var="r" items="${rows}">
            <tr>
                <c:forEach var="c" items="${module.cols}">
                    <c:set var="v" value="${r[c.key]}"/>
                    <c:choose>
                        <c:when test="${c.kind == 'date'}"><td><fmt:formatDate value="${v}" pattern="dd/MM/yyyy"/></td></c:when>
                        <c:when test="${c.kind == 'money'}"><td class="text-end"><fmt:formatNumber value="${v}" pattern="#,##0"/></td></c:when>
                        <c:when test="${c.kind == 'num'}"><td class="text-end">${v}</td></c:when>
                        <c:when test="${c.kind == 'bool'}"><td><span class="badge ${v ? 'text-bg-success' : 'text-bg-secondary'}">${v ? 'Hoạt động' : 'Đã khóa'}</span></td></c:when>
                        <c:when test="${c.kind == 'badge'}"><td><span class="badge ${v == 'Hoạt động' or v == 'Đang lưu hành' or v == 'Sẵn sàng cho mượn' ? 'text-bg-success' : v == 'Bị khóa' or v == 'Ngừng phục vụ' or v == 'Bảo trì/Thanh lý' ? 'text-bg-danger' : 'text-bg-warning'}"><c:out value="${v}"/></span></td></c:when>
                        <c:otherwise><td><c:out value="${v}"/></td></c:otherwise>
                    </c:choose>
                </c:forEach>
                <td style="white-space:nowrap">
                    <a class="btn btn-sm btn-warning" href="${ctx}/admin/${module.key}?edit=${r.id}" title="Sửa"><i class="bi bi-pencil"></i></a>
                    <c:forEach var="a" items="${module.actions}">
                        <form method="post" action="${ctx}/admin/${module.key}" class="d-inline" data-confirm="<c:out value='${a.confirm}'/>" onsubmit="return !this.dataset.confirm || confirm(this.dataset.confirm)">
                            <input type="hidden" name="action" value="${a.id}"><input type="hidden" name="id" value="${r.id}">
                            <button class="btn btn-sm ${a.cssClass}">${a.label}</button></form>
                    </c:forEach>
                    <c:if test="${module.canDelete}">
                    <form method="post" action="${ctx}/admin/${module.key}" class="d-inline" onsubmit="return confirm('Xóa dòng này?')">
                        <input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${r.id}">
                        <button class="btn btn-sm btn-danger" title="Xóa"><i class="bi bi-trash"></i></button></form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty rows}"><tr><td colspan="${fn:length(module.cols) + 1}" class="text-center text-secondary py-4">Không có dữ liệu.</td></tr></c:if>
        </tbody>
    </table>
</div>
</div>
<jsp:include page="footer.jsp"/>
