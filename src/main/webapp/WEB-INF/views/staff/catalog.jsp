<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<c:set var="catalogActiveMenu" value="${activeTab == 'suppliers' ? 'catalog_suppliers' : 'catalog_products'}" />
<c:url var="defaultProductImg" value="/assets/images/products/default-product.svg" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Tra cứu nội bộ</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=6">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="${catalogActiveMenu}" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Tra cứu nội bộ</h1>
                <p class="page-subtitle">
                    Tra cứu nhanh thông số sản phẩm, giá bán, tồn kho, mã voucher đang chạy và danh bạ nhà cung cấp theo vai trò.
                </p>
            </div>
            <span class="readonly-pill">Chế độ chỉ đọc (Read-only)</span>
        </header>

        <c:if test="${not empty catalogError}">
            <div class="alert alert-error" role="alert">
                <span><c:out value="${catalogError}" /></span>
            </div>
        </c:if>

        <c:url var="tabProductsUrl" value="/staff/catalog"><c:param name="tab" value="products" /></c:url>
        <c:url var="tabPromosUrl" value="/staff/catalog"><c:param name="tab" value="promotions" /></c:url>
        <c:url var="tabSuppliersUrl" value="/staff/catalog"><c:param name="tab" value="suppliers" /></c:url>

        <nav class="catalog-tabs" aria-label="Danh mục tra cứu nội bộ">
            <a href="<c:out value='${tabProductsUrl}' />"
               class="catalog-tab ${activeTab == 'products' ? 'is-active' : ''}"
               <c:if test="${activeTab == 'products'}">aria-current="page"</c:if>>
                Sản phẩm &amp; Thông số
            </a>
            <c:if test="${canViewPromotions}">
                <a href="<c:out value='${tabPromosUrl}' />"
                   class="catalog-tab ${activeTab == 'promotions' ? 'is-active' : ''}"
                   <c:if test="${activeTab == 'promotions'}">aria-current="page"</c:if>>
                    Voucher đang hiệu lực
                </a>
            </c:if>
            <c:if test="${canViewSuppliers}">
                <a href="<c:out value='${tabSuppliersUrl}' />"
                   class="catalog-tab ${activeTab == 'suppliers' ? 'is-active' : ''}"
                   <c:if test="${activeTab == 'suppliers'}">aria-current="page"</c:if>>
                    Danh bạ nhà cung cấp
                </a>
            </c:if>
        </nav>

        <%-- ==================== TAB: PRODUCTS ==================== --%>
        <c:if test="${activeTab == 'products'}">
            <section class="card filter-card" aria-label="Bộ lọc tra cứu sản phẩm">
                <div class="card-body">
                    <form class="catalog-filter-form" method="get" action="${pageContext.request.contextPath}/staff/catalog">
                        <input type="hidden" name="tab" value="products">
                        <div class="filter-field">
                            <label for="cat_keyword" class="form-label">Tìm theo tên sản phẩm hoặc thông số kỹ thuật</label>
                            <input type="text"
                                   id="cat_keyword"
                                   name="keyword"
                                   class="form-control"
                                   maxlength="100"
                                   placeholder="Ví dụ: ThinkPad, RTX 4060, 16GB RAM, SSD 1TB..."
                                   value="<c:out value='${filterKeyword}' />">
                        </div>
                        <div class="filter-field">
                            <label for="cat_categoryId" class="form-label">Danh mục</label>
                            <select id="cat_categoryId" name="categoryId" class="form-control">
                                <option value="">-- Tất cả danh mục --</option>
                                <c:forEach var="cat" items="${categories}">
                                    <option value="<c:out value='${cat.categoryId}' />"
                                            <c:if test="${filterCategoryId == cat.categoryId}">selected</c:if>>
                                        <c:out value="${cat.categoryName}" />
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="filter-actions">
                            <button type="submit" class="btn btn-primary">Tìm kiếm</button>
                            <a href="<c:out value='${tabProductsUrl}' />" class="btn btn-secondary">Xóa lọc</a>
                        </div>
                    </form>
                </div>
            </section>

            <section class="card" aria-labelledby="catalogProductsTitle">
                <div class="card-header">
                    <h2 id="catalogProductsTitle" class="card-title">Danh mục sản phẩm &amp; Thông số kỹ thuật</h2>
                    <span class="badge-parent">Tìm thấy: <c:out value="${totalItems}" /> sản phẩm</span>
                </div>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Sản phẩm</th>
                            <th scope="col">Thông số kỹ thuật</th>
                            <th scope="col" class="num-cell">Giá bán</th>
                            <th scope="col" class="num-cell">Tồn kho</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty products}">
                                <tr>
                                    <td colspan="6" class="empty-state">
                                        Không tìm thấy sản phẩm nào khớp với từ khóa hoặc danh mục đã chọn.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="p" items="${products}">
                                    <c:set var="imgSrc" value="${defaultProductImg}" />
                                    <c:if test="${not empty p.imageUrl}">
                                        <c:choose>
                                            <c:when test="${fn:startsWith(p.imageUrl, 'http://') or fn:startsWith(p.imageUrl, 'https://')}">
                                                <c:set var="imgSrc" value="${p.imageUrl}" />
                                            </c:when>
                                            <c:when test="${fn:startsWith(p.imageUrl, '/assets/')}">
                                                <c:url var="localImgUrl" value="${p.imageUrl}" />
                                                <c:set var="imgSrc" value="${localImgUrl}" />
                                            </c:when>
                                        </c:choose>
                                    </c:if>
                                    <tr>
                                        <td class="col-id">#<c:out value="${p.productId}" /></td>
                                        <td>
                                            <div class="catalog-product-wrap">
                                                <div class="catalog-thumb">
                                                    <img src="<c:out value='${imgSrc}' />"
                                                         alt="<c:out value='${p.productName}' />"
                                                         loading="lazy"
                                                         referrerpolicy="no-referrer"
                                                         data-fallback-src="<c:out value='${defaultProductImg}' />">
                                                </div>
                                                <div>
                                                    <div class="product-name"><c:out value="${p.productName}" /></div>
                                                    <div class="user-meta-sub"><c:out value="${not empty p.categoryName ? p.categoryName : 'Chưa phân loại'}" /></div>
                                                </div>
                                            </div>
                                        </td>
                                        <td class="catalog-specs-cell">
                                            <c:out value="${not empty p.specs ? p.specs : 'Chưa cập nhật thông số'}" />
                                        </td>
                                        <td class="num-cell">
                                            <strong><fmt:formatNumber value="${p.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫</strong>
                                        </td>
                                        <td class="num-cell">
                                            <strong><c:out value="${p.stockQuantity}" /></strong>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${not p.available}">
                                                    <span class="status-badge wr-st-rejected">Ngừng bán</span>
                                                </c:when>
                                                <c:when test="${p.stockQuantity <= 0}">
                                                    <span class="status-badge wr-st-rejected">Hết hàng</span>
                                                </c:when>
                                                <c:when test="${p.stockQuantity <= 5}">
                                                    <span class="status-badge wr-st-received">Sắp hết</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge status-available">Còn hàng</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>

                <c:if test="${totalPages > 1}">
                    <nav class="pagination-bar" aria-label="Phân trang tra cứu sản phẩm">
                        <div class="pagination-info">
                            Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                            (Tổng <c:out value="${totalItems}" /> sản phẩm)
                        </div>
                        <ul class="pagination-list">
                            <li>
                                <c:choose>
                                    <c:when test="${currentPage > 1}">
                                        <c:url var="prevUrl" value="/staff/catalog">
                                            <c:param name="tab" value="products" />
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                            <c:param name="page" value="${currentPage - 1}" />
                                        </c:url>
                                        <a href="<c:out value='${prevUrl}' />" class="page-link">Trước</a>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="page-link disabled" aria-disabled="true">Trước</span>
                                    </c:otherwise>
                                </c:choose>
                            </li>
                            <c:forEach begin="1" end="${totalPages}" var="pg">
                                <li>
                                    <c:choose>
                                        <c:when test="${pg == currentPage}">
                                            <span class="page-link active" aria-current="page"><c:out value="${pg}" /></span>
                                        </c:when>
                                        <c:otherwise>
                                            <c:url var="pgUrl" value="/staff/catalog">
                                                <c:param name="tab" value="products" />
                                                <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                                <c:param name="page" value="${pg}" />
                                            </c:url>
                                            <a href="<c:out value='${pgUrl}' />" class="page-link"><c:out value="${pg}" /></a>
                                        </c:otherwise>
                                    </c:choose>
                                </li>
                            </c:forEach>
                            <li>
                                <c:choose>
                                    <c:when test="${currentPage < totalPages}">
                                        <c:url var="nextUrl" value="/staff/catalog">
                                            <c:param name="tab" value="products" />
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                            <c:param name="page" value="${currentPage + 1}" />
                                        </c:url>
                                        <a href="<c:out value='${nextUrl}' />" class="page-link">Sau</a>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="page-link disabled" aria-disabled="true">Sau</span>
                                    </c:otherwise>
                                </c:choose>
                            </li>
                        </ul>
                    </nav>
                </c:if>
            </section>
        </c:if>

        <%-- ==================== TAB: PROMOTIONS (SALES / ADMIN) ==================== --%>
        <c:if test="${activeTab == 'promotions'}">
            <section class="card filter-card" aria-label="Bộ lọc voucher đang hiệu lực">
                <div class="card-body">
                    <form class="catalog-filter-form is-single" method="get" action="${pageContext.request.contextPath}/staff/catalog">
                        <input type="hidden" name="tab" value="promotions">
                        <div class="filter-field">
                            <label for="promo_keyword" class="form-label">Tìm theo mã voucher</label>
                            <input type="text"
                                   id="promo_keyword"
                                   name="keyword"
                                   class="form-control"
                                   maxlength="50"
                                   placeholder="Ví dụ: SALE10, TET2026..."
                                   value="<c:out value='${filterKeyword}' />">
                        </div>
                        <div class="filter-actions">
                            <button type="submit" class="btn btn-primary">Tìm kiếm</button>
                            <a href="<c:out value='${tabPromosUrl}' />" class="btn btn-secondary">Xóa lọc</a>
                        </div>
                    </form>
                </div>
            </section>

            <section class="card" aria-labelledby="catalogPromosTitle">
                <div class="card-header">
                    <h2 id="catalogPromosTitle" class="card-title">Mã voucher đang có hiệu lực</h2>
                    <span class="badge-parent">Đang áp dụng: <c:out value="${totalItems}" /> mã</span>
                </div>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">Mã voucher</th>
                            <th scope="col">Loại giảm</th>
                            <th scope="col" class="num-cell">Mức giảm</th>
                            <th scope="col">Hiệu lực từ</th>
                            <th scope="col">Hết hạn</th>
                            <th scope="col" class="num-cell">Đơn đã dùng</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty promotions}">
                                <tr>
                                    <td colspan="6" class="empty-state">
                                        Hiện không có mã voucher nào đang hiệu lực khớp với bộ lọc.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="pr" items="${promotions}">
                                    <tr>
                                        <td><span class="promo-code-chip"><c:out value="${pr.code}" /></span></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${pr.discountType == 'PERCENT'}">Theo phần trăm (%)</c:when>
                                                <c:otherwise>Giảm trực tiếp (VNĐ)</c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="num-cell">
                                            <strong>
                                                <c:choose>
                                                    <c:when test="${pr.discountType == 'PERCENT'}">
                                                        <fmt:formatNumber value="${pr.discountValue}" type="number" maxFractionDigits="2" />%
                                                    </c:when>
                                                    <c:otherwise>
                                                        <fmt:formatNumber value="${pr.discountValue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                    </c:otherwise>
                                                </c:choose>
                                            </strong>
                                        </td>
                                        <td class="col-id"><c:out value="${promoStartDates[pr.promoId]}" /></td>
                                        <td class="col-id"><c:out value="${promoEndDates[pr.promoId]}" /></td>
                                        <td class="num-cell"><c:out value="${pr.orderCount}" /></td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </section>
        </c:if>

        <%-- ==================== TAB: SUPPLIERS (WAREHOUSE / ADMIN) ==================== --%>
        <c:if test="${activeTab == 'suppliers'}">
            <section class="card filter-card" aria-label="Bộ lọc danh bạ nhà cung cấp">
                <div class="card-body">
                    <form class="catalog-filter-form is-single" method="get" action="${pageContext.request.contextPath}/staff/catalog">
                        <input type="hidden" name="tab" value="suppliers">
                        <div class="filter-field">
                            <label for="sup_keyword" class="form-label">Tìm theo tên nhà cung cấp hoặc thông tin liên hệ</label>
                            <input type="text"
                                   id="sup_keyword"
                                   name="keyword"
                                   class="form-control"
                                   maxlength="100"
                                   placeholder="Nhập tên đối tác, SĐT hoặc email liên hệ..."
                                   value="<c:out value='${filterKeyword}' />">
                        </div>
                        <div class="filter-actions">
                            <button type="submit" class="btn btn-primary">Tìm kiếm</button>
                            <a href="<c:out value='${tabSuppliersUrl}' />" class="btn btn-secondary">Xóa lọc</a>
                        </div>
                    </form>
                </div>
            </section>

            <section class="card" aria-labelledby="catalogSuppliersTitle">
                <div class="card-header">
                    <h2 id="catalogSuppliersTitle" class="card-title">Danh bạ nhà cung cấp</h2>
                    <span class="badge-parent">Tổng cộng: <c:out value="${totalItems}" /> đối tác</span>
                </div>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Tên nhà cung cấp</th>
                            <th scope="col">Thông tin liên hệ</th>
                            <th scope="col" class="num-cell">Số phiếu nhập</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty suppliers}">
                                <tr>
                                    <td colspan="4" class="empty-state">
                                        Không tìm thấy nhà cung cấp nào khớp với từ khóa tìm kiếm.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="sup" items="${suppliers}">
                                    <tr>
                                        <td class="col-id">#<c:out value="${sup.supplierId}" /></td>
                                        <td><div class="product-name"><c:out value="${sup.supplierName}" /></div></td>
                                        <td><c:out value="${not empty sup.contactInfo ? sup.contactInfo : 'Chưa cập nhật'}" /></td>
                                        <td class="num-cell"><c:out value="${sup.receiptCount}" /></td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </section>
        </c:if>
    </main>
</div>

<script src="${pageContext.request.contextPath}/assets/js/staff-warranty.js?v=2" defer></script>
</body>
</html>
