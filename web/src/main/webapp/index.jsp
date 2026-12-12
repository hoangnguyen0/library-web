<%-- Trang vào: chuyển sang bảng điều khiển quản trị (bộ lọc sẽ đưa về /login nếu chưa đăng nhập). Cổng độc giả nằm ở /portal/ --%>
<% response.sendRedirect(request.getContextPath() + "/home"); %>
