<%-- Đăng nhập quản trị: nền gradient, form dạng thẻ, hiện/ẩn mật khẩu. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Đăng nhập · Thư viện</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
    <style>
        body { min-height: 100vh; display: flex; align-items: center; background: radial-gradient(circle at 20% 20%, #0f766e, #0f172a 60%); font-family: "Segoe UI", system-ui, sans-serif; }
        .box { max-width: 900px; border-radius: 20px; overflow: hidden; box-shadow: 0 25px 60px rgba(0,0,0,.45); }
        .hero { background: linear-gradient(160deg, #14b8a6, #6366f1); color: #fff; padding: 3rem 2rem; }
        .hero i { font-size: 3.2rem; }
        .btn-login { background: linear-gradient(135deg, #14b8a6, #6366f1); border: 0; color: #fff; }
        .btn-login:hover { filter: brightness(1.1); color: #fff; }
    </style>
</head>
<body>
<div class="container">
    <div class="row g-0 box mx-auto bg-white">
        <div class="col-md-5 hero d-none d-md-flex flex-column justify-content-center">
            <i class="bi bi-book-half"></i>
            <h3 class="mt-3 fw-bold">Thư viện số</h3>
            <p class="opacity-75 mb-0">Quản lý kho sách, tài liệu số, độc giả, mượn trả và thống kê trong một hệ thống.</p>
        </div>
        <div class="col-md-7 p-4 p-md-5">
            <h4 class="fw-bold mb-1">Đăng nhập quản trị</h4>
            <p class="text-secondary">Dành cho Quản trị viên và Thủ thư</p>
            <c:if test="${not empty err}"><div class="alert alert-danger py-2"><i class="bi bi-exclamation-triangle"></i> <c:out value="${err}"/></div></c:if>
            <form method="post" action="${ctx}/login">
                <div class="mb-3"><label class="form-label">Tên đăng nhập</label>
                    <div class="input-group"><span class="input-group-text"><i class="bi bi-person"></i></span>
                    <input name="username" class="form-control" value="<c:out value='${param.username}'/>" required autofocus></div></div>
                <div class="mb-4"><label class="form-label">Mật khẩu</label>
                    <div class="input-group"><span class="input-group-text"><i class="bi bi-lock"></i></span>
                    <input type="password" id="pw" name="password" class="form-control" required>
                    <button class="btn btn-outline-secondary" type="button" onclick="var p=document.getElementById('pw');p.type=p.type==='password'?'text':'password'"><i class="bi bi-eye"></i></button></div></div>
                <button class="btn btn-login w-100 py-2 fw-semibold">Đăng nhập</button>
            </form>
            <hr><a class="small" href="${ctx}/portal/">Bạn là độc giả? Vào cổng độc giả →</a>
        </div>
    </div>
</div>
</body>
</html>
