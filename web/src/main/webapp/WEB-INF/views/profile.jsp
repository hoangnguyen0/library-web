<%-- Hồ sơ nhân viên và đổi mật khẩu. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="header.jsp"><jsp:param name="title" value="Đổi mật khẩu"/></jsp:include>
<div class="row g-3">
    <div class="col-lg-4"><div class="card"><div class="card-body text-center py-4">
        <div class="avatar mx-auto mb-3" style="width:72px;height:72px;font-size:1.8rem"><c:out value="${fn:toUpperCase(fn:substring(sessionScope.uName, 0, 1))}"/></div>
        <h5 class="mb-0"><c:out value="${sessionScope.uName}"/></h5>
        <span class="badge text-bg-primary mt-2"><c:out value="${sessionScope.uRole}"/></span>
    </div></div></div>
    <div class="col-lg-5"><div class="card"><div class="card-header"><i class="bi bi-key"></i> Đổi mật khẩu</div><div class="card-body">
        <form method="post" action="${ctx}/profile">
            <div class="mb-3"><label class="form-label">Mật khẩu hiện tại</label><input type="password" name="oldPassword" class="form-control" required></div>
            <div class="mb-3"><label class="form-label">Mật khẩu mới (tối thiểu 6 ký tự)</label><input type="password" name="newPassword" class="form-control" minlength="6" required></div>
            <div class="mb-3"><label class="form-label">Nhập lại mật khẩu mới</label><input type="password" name="confirm" class="form-control" required></div>
            <button class="btn btn-primary">Cập nhật mật khẩu</button>
        </form>
    </div></div></div>
</div>
<jsp:include page="footer.jsp"/>
