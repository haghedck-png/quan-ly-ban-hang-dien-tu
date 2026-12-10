<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>403 - Truy cập bị từ chối | CoreTech</title>
    <style>
        body {
            margin: 0;
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            background-color: #0F172A;
            color: #F8FAFC;
            font-family: system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
        }
        .card {
            background-color: #1E293B;
            border: 1px solid #334155;
            border-radius: 12px;
            padding: 32px;
            max-width: 480px;
            text-align: center;
        }
        .code {
            font-size: 48px;
            font-weight: 700;
            color: #EF4444;
            margin: 0 0 8px;
        }
        h1 {
            font-size: 22px;
            margin: 0 0 12px;
        }
        p {
            color: #94A3B8;
            line-height: 1.5;
            margin: 0 0 20px;
        }
        .badge {
            display: inline-block;
            padding: 4px 12px;
            border-radius: 999px;
            background-color: rgba(16, 185, 129, 0.15);
            color: #10B981;
            font-size: 13px;
            font-weight: 600;
            margin-bottom: 20px;
        }
        .btn {
            display: inline-block;
            padding: 10px 20px;
            border-radius: 8px;
            background-color: #10B981;
            color: #0F172A;
            font-weight: 600;
            text-decoration: none;
        }
    </style>
</head>
<body>
    <div class="card">
        <div class="code">403</div>
        <c:choose>
            <c:when test="${csrfError}">
                <h1>Yêu cầu bảo mật không hợp lệ</h1>
                <p>Mã xác thực chống giả mạo yêu cầu (CSRF) bị thiếu hoặc đã hết hạn. Vui lòng quay lại và tải lại trang trước khi thực hiện lại thao tác.</p>
            </c:when>
            <c:otherwise>
                <h1>Truy cập bị từ chối</h1>
                <c:if test="${not empty sessionScope.currentUser}">
                    <div class="badge">Vai trò hiện tại: <c:out value="${sessionScope.currentUser.roleName}" /></div>
                </c:if>
                <p>Bạn không có quyền truy cập vào trang này. Vui lòng quay lại khu vực được phép.</p>
            </c:otherwise>
        </c:choose>
        <a class="btn" href="${pageContext.request.contextPath}/home">Về trang chủ</a>
    </div>
</body>
</html>
