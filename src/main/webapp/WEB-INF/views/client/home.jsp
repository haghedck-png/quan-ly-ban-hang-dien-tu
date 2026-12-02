<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Trang chủ</title>
    <style>
        body {
            margin: 0;
            min-height: 100vh;
            background-color: #0F172A;
            color: #F8FAFC;
            font-family: system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            padding: 32px;
        }
        .container {
            max-width: 900px;
            margin: 0 auto;
            background-color: #1E293B;
            border: 1px solid #334155;
            border-radius: 12px;
            padding: 32px;
        }
        h1 {
            margin: 0 0 12px;
            color: #10B981;
        }
        .role-tag {
            display: inline-block;
            padding: 6px 12px;
            border-radius: 999px;
            background-color: rgba(16, 185, 129, 0.15);
            color: #10B981;
            font-weight: 600;
            font-size: 14px;
            margin-bottom: 16px;
        }
        p {
            color: #94A3B8;
        }
        .nav {
            display: flex;
            gap: 12px;
            align-items: center;
            flex-wrap: wrap;
            margin-top: 20px;
        }
        .nav a {
            padding: 10px 16px;
            border-radius: 8px;
            text-decoration: none;
            font-weight: 600;
            font-size: 15px;
            border: 1px solid #10B981;
            color: #10B981;
        }
        .nav a.primary {
            background-color: #10B981;
            color: #0F172A;
        }
        .inline-form {
            display: inline;
            margin: 0;
        }
        .btn-logout {
            padding: 10px 16px;
            border-radius: 8px;
            font-family: inherit;
            font-weight: 600;
            font-size: 15px;
            background-color: transparent;
            border: 1px solid #EF4444;
            color: #F87171;
            cursor: pointer;
        }
        .btn-logout:hover {
            background-color: rgba(239, 68, 68, 0.15);
        }
    </style>
</head>
<body>
    <div class="container">
        <h1>CoreTech - Trang chủ Khách hàng</h1>
        <div class="role-tag">
            Vai trò:
            <c:choose>
                <c:when test="${not empty sessionScope.currentUser}">
                    <c:out value="${sessionScope.currentUser.roleName}" />
                    (<c:out value="${sessionScope.currentUser.fullname}" />)
                </c:when>
                <c:otherwise>Khách vãng lai</c:otherwise>
            </c:choose>
        </div>
        <p>Chào mừng bạn đến với hệ thống mua sắm thiết bị công nghệ CoreTech.</p>
        <div class="nav">
            <a class="primary" href="${pageContext.request.contextPath}/home">Trang chủ</a>
            <c:if test="${empty sessionScope.currentUser}">
                <a href="${pageContext.request.contextPath}/login">Đăng nhập</a>
            </c:if>
            <c:if test="${sessionScope.currentUser.roleName == 'ADMIN'}">
                <a href="${pageContext.request.contextPath}/admin/dashboard">Khu vực Admin</a>
            </c:if>
            <c:if test="${sessionScope.currentUser.roleName == 'ADMIN'
                          or sessionScope.currentUser.roleName == 'SALES'
                          or sessionScope.currentUser.roleName == 'WAREHOUSE'
                          or sessionScope.currentUser.roleName == 'TECHNICAL'}">
                <a href="${pageContext.request.contextPath}/staff/dashboard">Khu vực Nhân viên</a>
            </c:if>
            <c:if test="${not empty sessionScope.currentUser}">
                <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
                    <button type="submit" class="btn-logout">Đăng xuất</button>
                </form>
            </c:if>
        </div>
    </div>
</body>
</html>
