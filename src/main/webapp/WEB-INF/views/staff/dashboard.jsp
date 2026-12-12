<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="userRole" value="${sessionScope.currentUser.roleName}" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Bảng điều khiển Nhân viên</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <c:choose>
        <c:when test="${userRole == 'ADMIN'}">
            <jsp:include page="../admin/_sidebar.jsp">
                <jsp:param name="activeMenu" value="staff_dashboard" />
            </jsp:include>
        </c:when>
        <c:otherwise>
            <a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
            <aside class="admin-sidebar" aria-label="Điều hướng nhân viên CoreTech">
                <div class="sidebar-top">
                    <a href="${pageContext.request.contextPath}/staff/dashboard" class="sidebar-brand">
                        <span class="brand-mark" aria-hidden="true">CT</span>
                        <span class="brand-text">
                            <span class="brand-name">CORETECH</span>
                            <span class="brand-sub">Khu vực nhân viên</span>
                        </span>
                    </a>
                </div>
                <div class="sidebar-collapsible is-open">
                    <div class="sidebar-user">
                        <div class="sidebar-user-name">
                            <c:out value="${sessionScope.currentUser.fullname}" />
                        </div>
                        <div class="sidebar-user-meta">
                            <span class="sidebar-user-role">
                                <c:out value="${userRole}" />
                            </span>
                        </div>
                    </div>

                    <nav class="sidebar-nav" aria-label="Menu nhân viên">
                        <div class="nav-section-label">Khu vực nhân viên</div>
                        <a href="${pageContext.request.contextPath}/staff/dashboard" class="nav-item active" aria-current="page">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <rect x="3" y="3" width="7" height="7" rx="1"></rect>
                                    <rect x="14" y="3" width="7" height="7" rx="1"></rect>
                                    <rect x="3" y="14" width="7" height="7" rx="1"></rect>
                                    <rect x="14" y="14" width="7" height="7" rx="1"></rect>
                                </svg>
                                <span>Tổng quan nhân viên</span>
                            </span>
                        </a>
                        <c:if test="${userRole == 'SALES'}">
                            <a href="${pageContext.request.contextPath}/staff/sales/orders" class="nav-item">
                                <span class="nav-item-label">
                                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                        <polyline points="14 2 14 8 20 8"></polyline>
                                        <line x1="16" y1="13" x2="8" y2="13"></line>
                                        <line x1="16" y1="17" x2="8" y2="17"></line>
                                    </svg>
                                    <span>Quản lý đơn hàng</span>
                                </span>
                            </a>
                            <a href="${pageContext.request.contextPath}/staff/returns" class="nav-item">
                                <span class="nav-item-label">
                                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                        <polyline points="1 4 1 10 7 10"></polyline>
                                        <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                                    </svg>
                                    <span>Đổi trả &amp; Khiếu nại</span>
                                </span>
                            </a>
                        </c:if>
                        <c:if test="${userRole == 'WAREHOUSE'}">
                            <a href="${pageContext.request.contextPath}/staff/warehouse" class="nav-item">
                                <span class="nav-item-label">
                                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                        <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                        <polyline points="12 12 20 7.5"></polyline>
                                        <polyline points="12 12 12 21"></polyline>
                                        <polyline points="12 12 4 7.5"></polyline>
                                    </svg>
                                    <span>Quản lý kho</span>
                                </span>
                            </a>
                        </c:if>
                        <c:if test="${userRole == 'TECHNICAL'}">
                            <a href="${pageContext.request.contextPath}/staff/technical" class="nav-item">
                                <span class="nav-item-label">
                                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                        <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                    </svg>
                                    <span>Bảo hành &amp; Đổi trả</span>
                                </span>
                            </a>
                        </c:if>
                        <div class="sidebar-divider" role="separator"></div>
                        <a href="${pageContext.request.contextPath}/home" class="nav-item">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M3 10.5L12 3l9 7.5"></path>
                                    <path d="M5 9.5V20a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5"></path>
                                </svg>
                                <span>Về trang chủ</span>
                            </span>
                        </a>
                    </nav>

                    <div class="sidebar-footer">
                        <form class="logout-form" method="post" action="${pageContext.request.contextPath}/logout">
                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                            <button type="submit" class="btn-logout">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
                                    <polyline points="16 17 21 12 16 7"></polyline>
                                    <line x1="21" y1="12" x2="9" y2="12"></line>
                                </svg>
                                <span>Đăng xuất</span>
                            </button>
                        </form>
                    </div>
                </div>
            </aside>
        </c:otherwise>
    </c:choose>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Bảng điều khiển Nhân viên</h1>
                <p class="page-subtitle">
                    Xin chào <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${userRole}" />). Chọn chức năng nghiệp vụ theo vai trò của bạn.
                </p>
            </div>
        </header>

        <section class="dashboard-grid" aria-label="Danh sách phân hệ nhân viên">
            <c:if test="${userRole == 'ADMIN' or userRole == 'SALES'}">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                    <line x1="16" y1="13" x2="8" y2="13"></line>
                                    <line x1="16" y1="17" x2="8" y2="17"></line>
                                </svg>
                            </span>
                            <span class="mode-badge">Sẵn sàng</span>
                        </div>
                        <h2>Quản lý &amp; Xử lý đơn hàng</h2>
                        <p>Tiếp nhận, xác nhận, chuyển giao hàng, hoàn thành hoặc hủy đơn hàng kèm hoàn tồn kho tự động.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/sales/orders" class="btn btn-primary">
                            Mở quản lý đơn hàng
                        </a>
                    </div>
                </article>
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <polyline points="1 4 1 10 7 10"></polyline>
                                    <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                                </svg>
                            </span>
                            <span class="mode-badge">Sẵn sàng</span>
                        </div>
                        <h2>Đổi trả &amp; Khiếu nại</h2>
                        <p>Tiếp nhận yêu cầu đổi trả cơ bản từ khách hàng và chuyển lên Quản trị viên nếu phát sinh khiếu nại phức tạp.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/returns" class="btn btn-primary">
                            Mở đổi trả &amp; khiếu nại
                        </a>
                    </div>
                </article>
            </c:if>

            <c:if test="${userRole == 'ADMIN' or userRole == 'WAREHOUSE'}">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                    <polyline points="12 12 20 7.5"></polyline>
                                    <polyline points="12 12 12 21"></polyline>
                                    <polyline points="12 12 4 7.5"></polyline>
                                </svg>
                            </span>
                            <span class="mode-badge">Sẵn sàng</span>
                        </div>
                        <h2>Quản lý Kho &amp; Tồn kho</h2>
                        <p>Cảnh báo sản phẩm hết/sắp hết hàng, nhập kho lập phiếu tự động và điều chỉnh tồn kho an toàn.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/warehouse" class="btn btn-primary">
                            Mở quản lý kho
                        </a>
                    </div>
                </article>
            </c:if>

            <c:if test="${userRole == 'ADMIN' or userRole == 'TECHNICAL'}">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                </svg>
                            </span>
                            <span class="mode-badge">Sẵn sàng</span>
                        </div>
                        <h2>Bảo hành &amp; Đổi trả</h2>
                        <p>Tiếp nhận, kiểm tra kỹ thuật và cập nhật tiến độ xử lý yêu cầu bảo hành, sửa chữa và đổi trả thiết bị.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/technical" class="btn btn-primary">
                            Mở bảo hành &amp; đổi trả
                        </a>
                    </div>
                </article>
            </c:if>
        </section>
    </main>
</div>
</body>
</html>
