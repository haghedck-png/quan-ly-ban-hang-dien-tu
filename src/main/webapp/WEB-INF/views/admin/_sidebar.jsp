<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="currentMenu" value="${not empty param.activeMenu ? param.activeMenu : requestScope.activeMenu}" />
<a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
<aside class="admin-sidebar" aria-label="Điều hướng quản trị CoreTech">
    <div class="sidebar-top">
        <a href="${pageContext.request.contextPath}/admin/dashboard" class="sidebar-brand">
            <span class="brand-mark" aria-hidden="true">CT</span>
            <span class="brand-text">
                <span class="brand-name">CORETECH</span>
                <span class="brand-sub">Bảng quản trị</span>
            </span>
        </a>
        <button type="button"
                id="sidebarToggle"
                class="sidebar-toggle"
                aria-expanded="false"
                aria-controls="adminSidebarContent"
                aria-label="Mở hoặc đóng menu quản trị">
            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                <line x1="4" y1="6" x2="20" y2="6"></line>
                <line x1="4" y1="12" x2="20" y2="12"></line>
                <line x1="4" y1="18" x2="20" y2="18"></line>
            </svg>
        </button>
    </div>

    <div id="adminSidebarContent" class="sidebar-collapsible">
        <div class="sidebar-user">
            <div class="sidebar-user-name">
                <c:out value="${sessionScope.currentUser.fullname}" />
            </div>
            <div class="sidebar-user-meta">
                <span class="sidebar-user-role">
                    <c:out value="${sessionScope.currentUser.roleName}" />
                </span>
            </div>
        </div>

        <nav class="sidebar-nav" aria-label="Menu chức năng chính">
            <div class="nav-section-label">Quản trị hệ thống</div>

            <a href="${pageContext.request.contextPath}/admin/dashboard"
               class="nav-item ${currentMenu == 'dashboard' ? 'active' : ''}"
               <c:if test="${currentMenu == 'dashboard'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="3" y="3" width="7" height="7" rx="1"></rect>
                        <rect x="14" y="3" width="7" height="7" rx="1"></rect>
                        <rect x="3" y="14" width="7" height="7" rx="1"></rect>
                        <rect x="14" y="14" width="7" height="7" rx="1"></rect>
                    </svg>
                    <span>Tổng quan</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/categories"
               class="nav-item ${currentMenu == 'categories' ? 'active' : ''}"
               <c:if test="${currentMenu == 'categories'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7z"></path>
                    </svg>
                    <span>Quản lý danh mục</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/products"
               class="nav-item ${currentMenu == 'products' ? 'active' : ''}"
               <c:if test="${currentMenu == 'products'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                        <polyline points="12 12 20 7.5"></polyline>
                        <polyline points="12 12 12 21"></polyline>
                        <polyline points="12 12 4 7.5"></polyline>
                    </svg>
                    <span>Quản lý sản phẩm</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/users"
               class="nav-item ${currentMenu == 'users' ? 'active' : ''}"
               <c:if test="${currentMenu == 'users'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path>
                        <circle cx="9" cy="7" r="4"></circle>
                        <path d="M22 21v-2a4 4 0 0 0-3-3.87"></path>
                        <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
                    </svg>
                    <span>Quản lý người dùng</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/promotions"
               class="nav-item ${currentMenu == 'promotions' ? 'active' : ''}"
               <c:if test="${currentMenu == 'promotions'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z"></path>
                        <line x1="7" y1="7" x2="7.01" y2="7"></line>
                    </svg>
                    <span>Mã giảm giá / Voucher</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/suppliers"
               class="nav-item ${currentMenu == 'suppliers' ? 'active' : ''}"
               <c:if test="${currentMenu == 'suppliers'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="1" y="3" width="15" height="13" rx="1"></rect>
                        <polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon>
                        <circle cx="5.5" cy="18.5" r="2.5"></circle>
                        <circle cx="18.5" cy="18.5" r="2.5"></circle>
                    </svg>
                    <span>Nhà cung cấp</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/admin/reviews"
               class="nav-item ${currentMenu == 'reviews' ? 'active' : ''}"
               <c:if test="${currentMenu == 'reviews'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                    </svg>
                    <span>Đánh giá</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/staff/sales/orders"
               class="nav-item ${currentMenu == 'sales_orders' ? 'active' : ''}"
               <c:if test="${currentMenu == 'sales_orders'}">aria-current="page"</c:if>>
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

            <a href="${pageContext.request.contextPath}/staff/warehouse"
               class="nav-item ${currentMenu == 'warehouse' ? 'active' : ''}"
               <c:if test="${currentMenu == 'warehouse'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"></path>
                        <path d="m3.3 7 8.7 5 8.7-5"></path>
                        <path d="M12 22V12"></path>
                    </svg>
                    <span>Quản lý kho</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/staff/returns"
               class="nav-item ${currentMenu == 'returns' ? 'active' : ''}"
               <c:if test="${currentMenu == 'returns'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <polyline points="1 4 1 10 7 10"></polyline>
                        <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                    </svg>
                    <span>Đổi trả &amp; Khiếu nại</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/staff/consultations"
               class="nav-item ${currentMenu == 'consultations' ? 'active' : ''}"
               <c:if test="${currentMenu == 'consultations'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
                    </svg>
                    <span>Tư vấn cấu hình PC</span>
                </span>
            </a>

            <a href="${pageContext.request.contextPath}/staff/technical"
               class="nav-item ${currentMenu == 'technical' ? 'active' : ''}"
               <c:if test="${currentMenu == 'technical'}">aria-current="page"</c:if>>
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                    </svg>
                    <span>Bảo hành kỹ thuật</span>
                </span>
            </a>

            <div class="sidebar-divider" role="separator"></div>
            <div class="nav-section-label">Điều hướng nhanh</div>

            <a href="${pageContext.request.contextPath}/staff/dashboard" class="nav-item">
                <span class="nav-item-label">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="2" y="7" width="20" height="14" rx="2"></rect>
                        <path d="M16 7V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2"></path>
                    </svg>
                    <span>Khu vực nhân viên</span>
                </span>
            </a>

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
<script>
    (function () {
        var toggleBtn = document.getElementById('sidebarToggle');
        var sidebarContent = document.getElementById('adminSidebarContent');
        if (toggleBtn && sidebarContent) {
            toggleBtn.addEventListener('click', function () {
                var isOpen = sidebarContent.classList.toggle('is-open');
                toggleBtn.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
            });
        }
    })();
</script>
