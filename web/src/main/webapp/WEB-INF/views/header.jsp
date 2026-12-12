<%-- Phần đầu dùng chung: head, thanh bên theo vai trò (mục đang mở được tô sáng), thanh trên, thông báo. Tham số: title. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<%-- Đường dẫn gốc của yêu cầu (trước khi forward vào JSP) để biết mục menu nào đang mở --%>
<c:set var="uri" value="${requestScope['jakarta.servlet.forward.request_uri']}"/>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${param.title}"/> · Thư viện</title>
    <script>try { document.documentElement.setAttribute('data-bs-theme', localStorage.getItem('theme') || 'light'); } catch (e) {}</script>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
    <link href="${ctx}/assets/css/app.css" rel="stylesheet">
</head>
<body>
<div class="app">
    <aside class="sidebar" id="sidebar">
        <a class="brand" href="${ctx}/home"><i class="bi bi-book-half"></i> Thư viện số</a>
        <nav class="nav flex-column">
            <a class="nav-link ${fn:endsWith(uri, '/home') ? 'active' : ''}" href="${ctx}/home"><i class="bi bi-speedometer2"></i> Tổng quan</a>
            <div class="nav-section">Kho tài liệu</div>
            <a class="nav-link ${fn:endsWith(uri, '/admin/documents') ? 'active' : ''}" href="${ctx}/admin/documents"><i class="bi bi-book"></i> Tài liệu</a>
            <a class="nav-link ${fn:endsWith(uri, '/admin/genres') ? 'active' : ''}" href="${ctx}/admin/genres"><i class="bi bi-tags"></i> Thể loại</a>
            <a class="nav-link ${fn:endsWith(uri, '/admin/shelves') ? 'active' : ''}" href="${ctx}/admin/shelves"><i class="bi bi-bookshelf"></i> Kệ sách</a>
            <a class="nav-link ${fn:endsWith(uri, '/admin/copies') ? 'active' : ''}" href="${ctx}/admin/copies"><i class="bi bi-upc-scan"></i> Bản sao vật lý</a>
            <div class="nav-section">Nghiệp vụ</div>
            <a class="nav-link ${fn:endsWith(uri, '/admin/readers') ? 'active' : ''}" href="${ctx}/admin/readers"><i class="bi bi-people"></i> Độc giả</a>
            <a class="nav-link ${fn:endsWith(uri, '/loans') ? 'active' : ''}" href="${ctx}/loans"><i class="bi bi-arrow-left-right"></i> Phiếu mượn trả</a>
            <a class="nav-link ${fn:endsWith(uri, '/reservations') ? 'active' : ''}" href="${ctx}/reservations"><i class="bi bi-bookmark-check"></i> Đặt trước / cấp quyền</a>
            <c:if test="${sessionScope.uAdmin}">
                <div class="nav-section">Quản trị</div>
                <a class="nav-link ${fn:endsWith(uri, '/stats') ? 'active' : ''}" href="${ctx}/stats"><i class="bi bi-bar-chart-line"></i> Thống kê</a>
                <a class="nav-link ${fn:endsWith(uri, '/admin/policies') ? 'active' : ''}" href="${ctx}/admin/policies"><i class="bi bi-sliders"></i> Chính sách & phí phạt</a>
                <a class="nav-link ${fn:endsWith(uri, '/admin/accounts') ? 'active' : ''}" href="${ctx}/admin/accounts"><i class="bi bi-person-gear"></i> Tài khoản</a>
            </c:if>
            <div class="nav-section">Liên kết</div>
            <a class="nav-link" href="${ctx}/portal/" target="_blank"><i class="bi bi-box-arrow-up-right"></i> Cổng độc giả</a>
        </nav>
        <div class="user-card mt-auto">
            <div class="avatar"><c:out value="${fn:toUpperCase(fn:substring(sessionScope.uName, 0, 1))}"/></div>
            <div class="overflow-hidden">
                <div class="text-white text-truncate fw-semibold"><c:out value="${sessionScope.uName}"/></div>
                <small class="text-secondary"><c:out value="${sessionScope.uRole}"/></small>
            </div>
        </div>
        <a class="nav-link mt-2 ${fn:endsWith(uri, '/profile') ? 'active' : ''}" href="${ctx}/profile"><i class="bi bi-key"></i> Đổi mật khẩu</a>
        <a class="nav-link" href="${ctx}/logout"><i class="bi bi-box-arrow-right"></i> Đăng xuất</a>
    </aside>

    <div class="content">
        <div class="topbar">
            <button class="btn btn-light d-lg-none" id="menuBtn" type="button"><i class="bi bi-list"></i></button>
            <h1 class="page-title"><c:out value="${param.title}"/></h1>
            <div class="ms-auto d-flex align-items-center gap-2">
                <span class="text-secondary d-none d-md-inline"><i class="bi bi-calendar3"></i> <fmt:formatDate value="<%= new java.util.Date() %>" pattern="dd/MM/yyyy"/></span>
                <button class="btn btn-outline-secondary btn-sm" id="themeBtn" type="button" onclick="toggleTheme()" title="Chế độ sáng/tối"><i class="bi bi-moon-stars"></i></button>
            </div>
        </div>
        <div class="page">
        <c:if test="${not empty sessionScope.flashMsg}">
            <div class="alert alert-success alert-dismissible fade show alert-auto"><i class="bi bi-check-circle"></i> <c:out value="${sessionScope.flashMsg}"/>
                <button class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="flashMsg" scope="session"/>
        </c:if>
        <c:if test="${not empty sessionScope.flashErr}">
            <div class="alert alert-danger alert-dismissible fade show"><i class="bi bi-exclamation-triangle"></i> <c:out value="${sessionScope.flashErr}"/>
                <button class="btn-close" data-bs-dismiss="alert"></button></div>
            <c:remove var="flashErr" scope="session"/>
        </c:if>
        <c:if test="${not empty err}">
            <div class="alert alert-danger"><i class="bi bi-exclamation-triangle"></i> <c:out value="${err}"/></div>
        </c:if>
