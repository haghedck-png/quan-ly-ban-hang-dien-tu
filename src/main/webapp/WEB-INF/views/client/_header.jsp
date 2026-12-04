<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="currentNav" value="${not empty param.activeNav ? param.activeNav : requestScope.activeNav}" />
<a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
<header class="site-header">
    <div class="container header-inner">
        <div class="header-brand-row">
            <a href="${pageContext.request.contextPath}/home" class="site-brand">
                <span class="brand-mark" aria-hidden="true">CT</span>
                <span class="brand-name">CORETECH</span>
            </a>

            <button type="button"
                    id="clientMenuToggle"
                    class="header-menu-toggle"
                    aria-expanded="false"
                    aria-controls="clientHeaderMenu"
                    aria-label="Mở hoặc đóng menu điều hướng">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <line x1="4" y1="6" x2="20" y2="6"></line>
                    <line x1="4" y1="12" x2="20" y2="12"></line>
                    <line x1="4" y1="18" x2="20" y2="18"></line>
                </svg>
            </button>
        </div>

        <div id="clientHeaderMenu" class="header-collapsible">
            <nav class="header-nav" aria-label="Điều hướng chính">
                <a href="${pageContext.request.contextPath}/home"
                   class="header-link ${currentNav == 'home' ? 'active' : ''}"
                   <c:if test="${currentNav == 'home'}">aria-current="page"</c:if>>
                    Trang chủ
                </a>
                <a href="${pageContext.request.contextPath}/products"
                   class="header-link ${currentNav == 'products' ? 'active' : ''}"
                   <c:if test="${currentNav == 'products'}">aria-current="page"</c:if>>
                    Sản phẩm
                </a>
            </nav>

            <form class="header-search" method="get" action="${pageContext.request.contextPath}/products" role="search">
                <label for="headerKeyword" class="sr-only">Tìm kiếm sản phẩm</label>
                <input type="search"
                       id="headerKeyword"
                       name="keyword"
                       class="header-search-input"
                       maxlength="100"
                       placeholder="Tìm sản phẩm, RAM, RTX, SSD..."
                       value="<c:out value='${filterKeyword}' />">
                <button type="submit" class="header-search-btn" aria-label="Tìm kiếm">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="11" cy="11" r="8"></circle>
                        <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                    </svg>
                </button>
            </form>

            <div class="header-actions">
                <c:choose>
                    <c:when test="${empty sessionScope.currentUser}">
                        <a href="${pageContext.request.contextPath}/login" class="btn btn-sm btn-nav-ghost">
                            Đăng nhập
                        </a>
                        <a href="${pageContext.request.contextPath}/register" class="btn btn-sm btn-primary">
                            Đăng ký
                        </a>
                    </c:when>
                    <c:otherwise>
                        <c:if test="${sessionScope.currentUser.roleName == 'ADMIN'}">
                            <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-sm btn-nav-accent">
                                Khu vực Admin
                            </a>
                        </c:if>
                        <c:if test="${sessionScope.currentUser.roleName == 'ADMIN'
                                      or sessionScope.currentUser.roleName == 'SALES'
                                      or sessionScope.currentUser.roleName == 'WAREHOUSE'
                                      or sessionScope.currentUser.roleName == 'TECHNICAL'}">
                            <a href="${pageContext.request.contextPath}/staff/dashboard" class="btn btn-sm btn-nav-ghost">
                                Khu vực Nhân viên
                            </a>
                        </c:if>
                        <span class="user-pill" title="<c:out value='${sessionScope.currentUser.fullname}' /> (<c:out value='${sessionScope.currentUser.roleName}' />)">
                            <c:out value="${sessionScope.currentUser.fullname}" />
                        </span>
                        <form class="inline-form" method="post" action="${pageContext.request.contextPath}/logout">
                            <button type="submit" class="btn btn-sm btn-nav-danger">Đăng xuất</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</header>
<script>
    (function () {
        var btn = document.getElementById('clientMenuToggle');
        var menu = document.getElementById('clientHeaderMenu');
        if (btn && menu) {
            btn.addEventListener('click', function () {
                var open = menu.classList.toggle('is-open');
                btn.setAttribute('aria-expanded', open ? 'true' : 'false');
            });
        }
    })();
</script>
