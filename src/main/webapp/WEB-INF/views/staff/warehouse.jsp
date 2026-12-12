<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Quản lý Kho &amp; Tồn kho</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=5">
</head>
<body>
<div class="admin-layout">
    <c:choose>
        <c:when test="${isAdmin}">
            <jsp:include page="../admin/_sidebar.jsp">
                <jsp:param name="activeMenu" value="warehouse" />
            </jsp:include>
        </c:when>
        <c:otherwise>
            <a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
            <aside class="admin-sidebar" aria-label="Điều hướng nhân viên kho CoreTech">
                <div class="sidebar-top">
                    <a href="${pageContext.request.contextPath}/staff/dashboard" class="sidebar-brand">
                        <span class="brand-mark" aria-hidden="true">CT</span>
                        <span class="brand-text">
                            <span class="brand-name">CORETECH</span>
                            <span class="brand-sub">Khu vực kho hàng</span>
                        </span>
                    </a>
                    <button type="button"
                            id="whSidebarToggle"
                            class="sidebar-toggle"
                            aria-expanded="false"
                            aria-controls="whSidebarContent"
                            aria-label="Mở hoặc đóng menu điều hướng">
                        <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                            <line x1="4" y1="6" x2="20" y2="6"></line>
                            <line x1="4" y1="12" x2="20" y2="12"></line>
                            <line x1="4" y1="18" x2="20" y2="18"></line>
                        </svg>
                    </button>
                </div>

                <div id="whSidebarContent" class="sidebar-collapsible">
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

                    <nav class="sidebar-nav" aria-label="Menu nhân viên kho">
                        <div class="nav-section-label">Nghiệp vụ kho hàng</div>
                        <a href="${pageContext.request.contextPath}/staff/dashboard" class="nav-item">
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
                        <a href="${pageContext.request.contextPath}/staff/warehouse"
                           class="nav-item active"
                           aria-current="page">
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

                        <div class="sidebar-divider" role="separator"></div>
                        <div class="nav-section-label">Điều hướng nhanh</div>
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
                <h1 class="page-title">Quản lý Kho, Kiểm kê &amp; Cảnh báo tồn kho</h1>
                <p class="page-subtitle">
                    Theo dõi sản phẩm hết/sắp hết, nhập kho lập phiếu tự động, kiểm kê thực tế có lưu lịch sử và đối chiếu xuất kho.
                </p>
            </div>
        </header>

        <c:url var="urlOutOfStock" value="/staff/warehouse"><c:param name="stockFilter" value="out" /></c:url>
        <c:url var="urlLowStock" value="/staff/warehouse"><c:param name="stockFilter" value="low" /></c:url>
        <c:url var="urlInStock" value="/staff/warehouse"><c:param name="stockFilter" value="in" /></c:url>
        <c:url var="urlAllStock" value="/staff/warehouse" />

        <section class="stats-strip stats-strip-4" aria-label="Thống kê nhanh tồn kho">
            <a href="<c:out value='${urlOutOfStock}' />"
               class="stat-card stat-card-link ${filterStock == 'out' or filterStock == 'out_of_stock' ? 'is-active' : ''}">
                <span class="stat-label">Hết hàng (tồn = 0)</span>
                <span class="stat-value stat-value-danger">
                    <c:out value="${not empty stats['outOfStockCount'] ? stats['outOfStockCount'] : 0}" />
                </span>
            </a>
            <a href="<c:out value='${urlLowStock}' />"
               class="stat-card stat-card-link ${filterStock == 'low' or filterStock == 'low_stock' ? 'is-active' : ''}">
                <span class="stat-label">Sắp hết hàng (1–5)</span>
                <span class="stat-value stat-value-warning">
                    <c:out value="${not empty stats['lowStockCount'] ? stats['lowStockCount'] : 0}" />
                </span>
            </a>
            <a href="<c:out value='${urlInStock}' />"
               class="stat-card stat-card-link ${filterStock == 'in' or filterStock == 'in_stock' ? 'is-active' : ''}">
                <span class="stat-label">Ổn định (&gt; 5)</span>
                <span class="stat-value accent">
                    <c:out value="${not empty stats['inStockCount'] ? stats['inStockCount'] : 0}" />
                </span>
            </a>
            <a href="<c:out value='${urlAllStock}' />"
               class="stat-card stat-card-link ${filterStock == 'all' ? 'is-active' : ''}">
                <span class="stat-label">Tổng mặt hàng / Tồn kho</span>
                <span class="stat-value">
                    <c:out value="${not empty stats['totalProducts'] ? stats['totalProducts'] : 0}" />
                    <span class="stat-sub-inline">(<c:out value="${not empty stats['totalUnits'] ? stats['totalUnits'] : 0}" /> đv)</span>
                </span>
            </a>
        </section>

        <c:if test="${not empty successNotice or param.message == 'restocked' or param.message == 'adjusted' or param.message == 'audited'}">
            <div class="alert alert-success" role="status" aria-live="polite">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span>
                    <c:choose>
                        <c:when test="${not empty successNotice}"><c:out value="${successNotice}" /></c:when>
                        <c:when test="${param.message == 'restocked'}">Nhập kho và lập phiếu nhập thành công.</c:when>
                        <c:when test="${param.message == 'audited'}">Ghi nhận kiểm kê tồn kho thực tế thành công.</c:when>
                        <c:otherwise>Điều chỉnh giảm tồn kho thành công.</c:otherwise>
                    </c:choose>
                </span>
            </div>
        </c:if>

        <c:choose>
            <c:when test="${not empty error}">
                <div id="serverErrorAlert" class="alert alert-error" role="alert" tabindex="-1">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span><c:out value="${error}" /></span>
                </div>
            </c:when>
            <c:when test="${param.error == 'invalid_input' or param.error == 'invalid_action'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Dữ liệu thao tác kho không hợp lệ, vui lòng kiểm tra lại.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'system_error'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Hệ thống đang bận hoặc có lỗi dữ liệu khi cập nhật kho, vui lòng thử lại sau.</span>
                </div>
            </c:when>
        </c:choose>

        <section id="stockAuditCard" class="card audit-panel-card" aria-labelledby="auditFormTitle" hidden>
            <div class="card-header">
                <h2 id="auditFormTitle" class="card-title">Kiểm kê &amp; Điều chỉnh tồn kho thực tế</h2>
                <button type="button" id="cancelAuditBtn" class="btn btn-sm btn-secondary">Đóng</button>
            </div>
            <div class="card-body">
                <form method="post" action="${pageContext.request.contextPath}/staff/warehouse" class="audit-form-grid">
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                    <input type="hidden" name="action" value="audit_stock">
                    <input type="hidden" id="auditProductId" name="productId" value="">

                    <div class="audit-meta-item">
                        <span class="order-meta-label">Sản phẩm kiểm kê</span>
                        <strong id="auditProductName" class="order-meta-val">—</strong>
                    </div>
                    <div class="audit-meta-item">
                        <span class="order-meta-label">Tồn hệ thống hiện tại</span>
                        <strong id="auditSystemQty" class="order-meta-val">0</strong>
                    </div>
                    <div class="filter-field">
                        <label for="auditActualQuantity" class="form-label">Tồn thực tế đếm được <span class="required-mark">*</span></label>
                        <input type="number" id="auditActualQuantity" name="actualQuantity" class="form-control" min="0" max="1000000" required>
                    </div>
                    <div class="filter-field audit-note-col">
                        <label for="auditNoteInput" class="form-label">Lý do điều chỉnh (bắt buộc nếu có chênh lệch, tối đa 500 ký tự)</label>
                        <input type="text" id="auditNoteInput" name="note" class="form-control" maxlength="500"
                               placeholder="Ví dụ: Kiểm kê định kỳ cuối tháng, phát hiện 1 hộp móp lưu kho chờ đổi trả NCC...">
                    </div>
                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Xác nhận kiểm kê</button>
                    </div>
                </form>
            </div>
        </section>

        <section class="card filter-card" aria-label="Bộ lọc tồn kho">
            <div class="card-body">
                <form class="filter-form" method="get" action="${pageContext.request.contextPath}/staff/warehouse">
                    <div class="filter-field">
                        <label for="wh_keyword" class="form-label">Tìm theo tên sản phẩm hoặc thông số</label>
                        <input type="text"
                               id="wh_keyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Ví dụ: MSI Katana, iPhone, RTX 4060..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-field">
                        <label for="wh_category" class="form-label">Danh mục</label>
                        <select id="wh_category" name="categoryId" class="form-control">
                            <option value="">-- Tất cả danh mục --</option>
                            <c:forEach var="cat" items="${categories}">
                                <c:set var="catIdStr">${cat.categoryId}</c:set>
                                <option value="<c:out value='${cat.categoryId}' />"
                                        <c:if test="${filterCategoryId eq catIdStr}">selected</c:if>>
                                    <c:if test="${not empty cat.parentId}">↳ </c:if><c:out value="${cat.categoryName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-field">
                        <label for="wh_stockFilter" class="form-label">Mức tồn kho</label>
                        <select id="wh_stockFilter" name="stockFilter" class="form-control">
                            <option value="all" <c:if test="${filterStock == 'all'}">selected</c:if>>Tất cả mức tồn</option>
                            <option value="out" <c:if test="${filterStock == 'out' or filterStock == 'out_of_stock'}">selected</c:if>>Hết hàng (= 0)</option>
                            <option value="low" <c:if test="${filterStock == 'low' or filterStock == 'low_stock'}">selected</c:if>>Sắp hết (1–5)</option>
                            <option value="in" <c:if test="${filterStock == 'in' or filterStock == 'in_stock'}">selected</c:if>>Ổn định (&gt; 5)</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/staff/warehouse" class="btn btn-secondary">Xóa bộ lọc</a>
                    </div>
                </form>
            </div>
        </section>

        <section class="card" aria-labelledby="inventoryTableTitle">
            <div class="card-header">
                <h2 id="inventoryTableTitle" class="card-title">Danh sách tồn kho (ưu tiên hết / sắp hết lên đầu)</h2>
                <span class="badge-parent">Tìm thấy: <c:out value="${totalItems}" /> sản phẩm</span>
            </div>

            <div class="table-wrap">
                <table class="admin-table">
                    <thead>
                    <tr>
                        <th scope="col">ID</th>
                        <th scope="col">Sản phẩm</th>
                        <th scope="col">Danh mục</th>
                        <th scope="col">Giá bán</th>
                        <th scope="col">Kinh doanh</th>
                        <th scope="col">Tồn kho</th>
                        <th scope="col" class="col-actions">Nhập / Giảm / Kiểm kê</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty products}">
                            <tr>
                                <td colspan="7" class="empty-state">
                                    Không có sản phẩm nào khớp với bộ lọc tồn kho hiện tại.
                                </td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="p" items="${products}">
                                <tr>
                                    <td class="col-id">#<c:out value="${p.productId}" /></td>
                                    <td class="product-cell">
                                        <div class="product-name"><c:out value="${p.productName}" /></div>
                                        <c:if test="${not empty p.specs}">
                                            <div class="product-specs" title="<c:out value='${p.specs}' />">
                                                <c:out value="${p.specs}" />
                                            </div>
                                        </c:if>
                                    </td>
                                    <td><span class="badge-parent"><c:out value="${p.categoryName}" /></span></td>
                                    <td class="price-cell">
                                        <fmt:formatNumber value="${p.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${p.available}">
                                                <span class="status-badge status-available">Đang bán</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="status-badge status-unavailable">Ngừng bán</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <div class="status-stack">
                                            <c:choose>
                                                <c:when test="${p.stockQuantity == 0}">
                                                    <span class="status-badge status-unavailable">Hết hàng (0)</span>
                                                </c:when>
                                                <c:when test="${p.stockQuantity <= 5}">
                                                    <span class="status-badge status-out-of-stock">
                                                        Sắp hết (<c:out value="${p.stockQuantity}" />)
                                                    </span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge status-available">
                                                        Ổn định (<c:out value="${p.stockQuantity}" />)
                                                    </span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </td>
                                    <td class="col-actions">
                                        <div class="wh-actions-stack">
                                            <form class="wh-inline-form" method="post" action="${pageContext.request.contextPath}/staff/warehouse">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                <input type="hidden" name="action" value="restock">
                                                <input type="hidden" name="productId" value="<c:out value='${p.productId}' />">
                                                <c:if test="${not empty suppliers}">
                                                    <label for="sup-<c:out value='${p.productId}' />" class="sr-only">
                                                        Nhà cung cấp cho <c:out value="${p.productName}" />
                                                    </label>
                                                    <select id="sup-<c:out value='${p.productId}' />"
                                                            name="supplierId"
                                                            class="form-control wh-supplier-select"
                                                            title="Nhà cung cấp nhập hàng">
                                                        <c:forEach var="sp" items="${suppliers}">
                                                            <option value="<c:out value='${sp.supplierId}' />">
                                                                <c:out value="${sp.supplierName}" />
                                                            </option>
                                                        </c:forEach>
                                                    </select>
                                                </c:if>
                                                <label for="in-<c:out value='${p.productId}' />" class="sr-only">Số lượng nhập</label>
                                                <input type="number" id="in-<c:out value='${p.productId}' />" name="quantity"
                                                       class="form-control wh-qty-input" value="5" min="1" max="10000" required>
                                                <button type="submit" class="btn btn-sm btn-toggle-on">+ Nhập</button>
                                            </form>

                                            <div class="wh-secondary-row">
                                                <form class="wh-inline-form" method="post" action="${pageContext.request.contextPath}/staff/warehouse">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="adjust_down">
                                                    <input type="hidden" name="productId" value="<c:out value='${p.productId}' />">
                                                    <label for="out-<c:out value='${p.productId}' />" class="sr-only">Số lượng giảm</label>
                                                    <input type="number" id="out-<c:out value='${p.productId}' />" name="quantity"
                                                           class="form-control wh-qty-input" value="1" min="1"
                                                           max="<c:out value='${p.stockQuantity > 0 ? p.stockQuantity : 1}' />"
                                                           <c:if test="${p.stockQuantity == 0}">disabled</c:if> required>
                                                    <button type="submit" class="btn btn-sm btn-danger"
                                                            <c:if test="${p.stockQuantity == 0}">disabled</c:if>>- Giảm</button>
                                                </form>

                                                <button type="button"
                                                        class="btn btn-sm btn-edit js-open-audit-btn"
                                                        data-product-id="<c:out value='${p.productId}' />"
                                                        data-product-name="<c:out value='${p.productName}' />"
                                                        data-system-qty="<c:out value='${p.stockQuantity}' />">
                                                    Kiểm kê
                                                </button>
                                            </div>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>

            <c:if test="${totalPages > 1}">
                <nav class="pagination-bar" aria-label="Phân trang danh sách tồn kho">
                    <div class="pagination-info">
                        Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                        (Tổng <c:out value="${totalItems}" /> sản phẩm)
                    </div>
                    <ul class="pagination-list">
                        <c:forEach begin="1" end="${totalPages}" var="pg">
                            <li>
                                <c:choose>
                                    <c:when test="${pg == currentPage}">
                                        <span class="page-link active" aria-current="page"><c:out value="${pg}" /></span>
                                    </c:when>
                                    <c:otherwise>
                                        <c:url var="pageUrl" value="/staff/warehouse">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                            <c:if test="${filterStock != 'all'}"><c:param name="stockFilter" value="${filterStock}" /></c:if>
                                            <c:param name="page" value="${pg}" />
                                        </c:url>
                                        <a href="<c:out value='${pageUrl}' />" class="page-link"><c:out value="${pg}" /></a>
                                    </c:otherwise>
                                </c:choose>
                            </li>
                        </c:forEach>
                    </ul>
                </nav>
            </c:if>
        </section>

        <section class="card wh-receipts-card" aria-labelledby="warehouseHistoryTitle">
            <div class="card-header wh-tabs-header">
                <h2 id="warehouseHistoryTitle" class="card-title">Lịch sử biến động kho</h2>
                <div class="wh-tabs-bar" role="tablist" aria-label="Nhật ký kho hàng">
                    <button type="button" class="wh-tab-btn is-active" role="tab" aria-selected="true" data-tab="receipts">
                        Nhập kho (<c:out value="${fn:length(recentReceipts)}" />)
                    </button>
                    <button type="button" class="wh-tab-btn" role="tab" aria-selected="false" data-tab="shipments">
                        Xuất kho (<c:out value="${fn:length(recentShipments)}" />)
                    </button>
                    <button type="button" class="wh-tab-btn" role="tab" aria-selected="false" data-tab="audits">
                        Kiểm kê (<c:out value="${fn:length(recentAudits)}" />)
                    </button>
                </div>
            </div>

            <div class="wh-tab-panel" data-panel="receipts">
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">Mã phiếu</th>
                            <th scope="col">Ngày nhập</th>
                            <th scope="col">Nhà cung cấp</th>
                            <th scope="col">Nhân viên kho</th>
                            <th scope="col">Chi tiết mặt hàng</th>
                            <th scope="col">Tổng giá trị nhập</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty recentReceipts}">
                                <tr><td colspan="7" class="empty-state">Chưa có phiếu nhập kho nào.</td></tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="sr" items="${recentReceipts}">
                                    <tr>
                                        <td class="col-id"><strong>#<c:out value="${sr.receiptId}" /></strong></td>
                                        <td class="col-id"><c:out value="${receiptDates[sr.receiptId]}" /></td>
                                        <td><c:out value="${sr.supplierName}" /></td>
                                        <td><c:out value="${sr.staffName}" /></td>
                                        <td class="product-cell"><c:out value="${sr.productSummary}" /></td>
                                        <td class="price-cell order-money-emerald">
                                            <fmt:formatNumber value="${sr.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${sr.status == 'RECEIVED'}"><span class="status-badge status-available">Đã nhập kho</span></c:when>
                                                <c:when test="${sr.status == 'PENDING'}"><span class="status-badge status-out-of-stock">Chờ nhận</span></c:when>
                                                <c:otherwise><span class="status-badge status-unavailable">Đã hủy</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>

            <div class="wh-tab-panel" data-panel="shipments" hidden>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">Đơn hàng</th>
                            <th scope="col">Thời gian đặt</th>
                            <th scope="col">Khách hàng</th>
                            <th scope="col">Sản phẩm &amp; SL xuất</th>
                            <th scope="col">Tổng SL</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty recentShipments}">
                                <tr><td colspan="6" class="empty-state">Chưa có đơn hàng xuất kho nào.</td></tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="sh" items="${recentShipments}">
                                    <tr>
                                        <td class="col-id"><strong>#<c:out value="${sh.orderId}" /></strong></td>
                                        <td class="col-id"><c:out value="${shipmentDates[sh.orderId]}" /></td>
                                        <td><c:out value="${sh.customerName}" /></td>
                                        <td class="product-cell"><c:out value="${sh.productSummary}" /></td>
                                        <td class="num-cell"><c:out value="${sh.totalQuantity}" /></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${sh.status == 'COMPLETED'}"><span class="status-badge status-available">Hoàn thành</span></c:when>
                                                <c:otherwise><span class="status-badge order-st-shipping">Đang giao hàng</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>

            <div class="wh-tab-panel" data-panel="audits" hidden>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Thời gian</th>
                            <th scope="col">Sản phẩm</th>
                            <th scope="col">Tồn HT</th>
                            <th scope="col">Thực tế</th>
                            <th scope="col">Chênh lệch</th>
                            <th scope="col">Nhân viên</th>
                            <th scope="col">Ghi chú</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty recentAudits}">
                                <tr><td colspan="8" class="empty-state">Chưa có bản ghi kiểm kê kho nào.</td></tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="au" items="${recentAudits}">
                                    <tr>
                                        <td class="col-id"><strong>#<c:out value="${au.auditId}" /></strong></td>
                                        <td class="col-id"><c:out value="${auditDates[au.auditId]}" /></td>
                                        <td class="product-cell"><c:out value="${au.productName}" /></td>
                                        <td class="num-cell"><c:out value="${au.systemQuantity}" /></td>
                                        <td class="num-cell"><strong><c:out value="${au.actualQuantity}" /></strong></td>
                                        <td class="num-cell">
                                            <c:choose>
                                                <c:when test="${au.difference > 0}">
                                                    <span class="audit-diff-pos">+<c:out value="${au.difference}" /></span>
                                                </c:when>
                                                <c:when test="${au.difference < 0}">
                                                    <span class="audit-diff-neg"><c:out value="${au.difference}" /></span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="audit-diff-zero">0</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td><c:out value="${au.staffName}" /></td>
                                        <td class="product-cell"><c:out value="${not empty au.note ? au.note : '—'}" /></td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>
        </section>
    </main>
</div>
<script src="${pageContext.request.contextPath}/assets/js/warehouse.js?v=1" defer></script>
</body>
</html>
