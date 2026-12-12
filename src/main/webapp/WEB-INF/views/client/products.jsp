<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<c:url var="defaultProductImg" value="/assets/images/products/default-product.svg" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Danh mục sản phẩm</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css?v=2">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="products" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container">
        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <circle cx="12" cy="12" r="10"></circle>
                    <line x1="12" y1="8" x2="12" y2="12"></line>
                    <line x1="12" y1="16" x2="12.01" y2="16"></line>
                </svg>
                <span><c:out value="${error}" /></span>
            </div>
        </c:if>

        <div class="catalog-layout">
            <!-- Cột bộ lọc nền trắng sáng thoáng -->
            <aside class="filter-panel" aria-label="Bộ lọc sản phẩm">
                <h2 class="filter-panel-title">Tìm kiếm &amp; Bộ lọc</h2>

                <form method="get" action="${pageContext.request.contextPath}/products">
                    <c:if test="${not empty filterCategoryId}">
                        <input type="hidden" name="categoryId" value="<c:out value='${filterCategoryId}' />">
                    </c:if>

                    <div class="filter-group">
                        <label for="catalogKeyword" class="filter-label">Từ khóa (tên hoặc thông số)</label>
                        <input type="search"
                               id="catalogKeyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="VD: iPhone, RTX, SSD, RAM..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-group">
                        <label for="catalogSort" class="filter-label">Sắp xếp theo</label>
                        <select id="catalogSort" name="sort" class="form-control">
                            <option value="newest" <c:if test="${filterSort == 'newest'}">selected</c:if>>Mới nhất</option>
                            <option value="price_asc" <c:if test="${filterSort == 'price_asc'}">selected</c:if>>Giá tăng dần</option>
                            <option value="price_desc" <c:if test="${filterSort == 'price_desc'}">selected</c:if>>Giá giảm dần</option>
                        </select>
                    </div>

                    <div class="filter-actions-stack">
                        <button type="submit" class="btn btn-primary btn-full">Áp dụng</button>
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary btn-full">
                            Xóa bộ lọc
                        </a>
                    </div>
                </form>

                <div class="filter-divider" role="separator"></div>

                <h3 class="filter-label">Danh mục sản phẩm</h3>
                <ul class="category-tree">
                    <li>
                        <c:url var="allCatUrl" value="/products">
                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                            <c:if test="${filterSort != 'newest'}"><c:param name="sort" value="${filterSort}" /></c:if>
                        </c:url>
                        <a href="<c:out value='${allCatUrl}' />"
                           class="cat-tree-link ${empty filterCategoryId ? 'active' : ''}"
                           <c:if test="${empty filterCategoryId}">aria-current="true"</c:if>>
                            <span>Tất cả danh mục</span>
                        </a>
                    </li>
                    <c:forEach var="cat" items="${categories}">
                        <c:set var="catIdStr">${cat.categoryId}</c:set>
                        <c:set var="isCatActive" value="${filterCategoryId eq catIdStr}" />
                        <c:url var="catFilterUrl" value="/products">
                            <c:param name="categoryId" value="${cat.categoryId}" />
                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                            <c:if test="${filterSort != 'newest'}"><c:param name="sort" value="${filterSort}" /></c:if>
                        </c:url>
                        <li>
                            <a href="<c:out value='${catFilterUrl}' />"
                               class="cat-tree-link ${not empty cat.parentId ? 'is-child' : ''} ${isCatActive ? 'active' : ''}"
                               <c:if test="${isCatActive}">aria-current="true"</c:if>>
                                <span>
                                    <c:if test="${not empty cat.parentId}">↳ </c:if><c:out value="${cat.categoryName}" />
                                </span>
                            </a>
                        </li>
                    </c:forEach>
                </ul>
            </aside>

            <!-- Vùng kết quả sản phẩm -->
            <section aria-labelledby="catalogHeading">
                <div class="catalog-toolbar">
                    <div>
                        <h1 id="catalogHeading" class="catalog-heading">
                            <c:choose>
                                <c:when test="${not empty selectedCategory}">
                                    <c:out value="${selectedCategory.categoryName}" />
                                </c:when>
                                <c:otherwise>
                                    Tất cả sản phẩm
                                </c:otherwise>
                            </c:choose>
                        </h1>
                        <p class="catalog-count">
                            Tìm thấy <strong><c:out value="${totalItems}" /></strong> sản phẩm đang mở bán
                            <c:if test="${not empty filterKeyword}">
                                cho từ khóa &ldquo;<c:out value="${filterKeyword}" />&rdquo;
                            </c:if>
                        </p>
                    </div>
                    <c:if test="${not empty filterKeyword or not empty filterCategoryId or filterSort != 'newest'}">
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-sm btn-secondary">
                            Xóa bộ lọc
                        </a>
                    </c:if>
                </div>

                <c:choose>
                    <c:when test="${empty products}">
                        <div class="empty-card">
                            <span class="empty-icon-wrap" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                            </span>
                            <h2>Không tìm thấy sản phẩm phù hợp</h2>
                            <p>Thử đổi từ khóa tìm kiếm hoặc chọn danh mục khác để xem toàn bộ thiết bị hiện có tại CoreTech.</p>
                            <div class="empty-actions">
                                <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">
                                    Xem toàn bộ sản phẩm
                                </a>
                            </div>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="product-grid product-grid-catalog">
                            <c:forEach var="p" items="${products}">
                                <c:url var="detailUrl" value="/product-detail">
                                    <c:param name="id" value="${p.productId}" />
                                </c:url>
                                <c:set var="pImgLower" value="${fn:toLowerCase(p.imageUrl)}" />
                                <c:choose>
                                    <c:when test="${not empty p.imageUrl and (fn:startsWith(pImgLower, 'https://') or fn:startsWith(pImgLower, 'http://'))}">
                                        <c:set var="prodImgSrc" value="${p.imageUrl}" />
                                    </c:when>
                                    <c:when test="${not empty p.imageUrl and fn:startsWith(p.imageUrl, '/assets/')}">
                                        <c:url var="prodImgSrc" value="${p.imageUrl}" />
                                    </c:when>
                                    <c:otherwise>
                                        <c:set var="prodImgSrc" value="${defaultProductImg}" />
                                    </c:otherwise>
                                </c:choose>
                                <article class="product-card">
                                    <div class="product-card-visual">
                                        <div class="product-card-badges">
                                            <span class="badge badge-category">
                                                <c:out value="${p.categoryName}" />
                                            </span>
                                            <c:choose>
                                                <c:when test="${p.stockQuantity > 0}">
                                                    <span class="badge badge-in-stock">Còn hàng</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge badge-out-of-stock">Hết hàng</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                        <a href="<c:out value='${detailUrl}' />" class="product-thumb-frame" aria-label="Xem chi tiết <c:out value='${p.productName}' />">
                                            <img src="<c:out value='${prodImgSrc}' />"
                                                 alt="<c:out value='${p.productName}' />"
                                                 class="product-thumb-img"
                                                 referrerpolicy="no-referrer"
                                                 loading="lazy"
                                                 onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                                        </a>
                                    </div>
                                    <div class="product-card-body">
                                        <h2 class="product-card-title">
                                            <a href="<c:out value='${detailUrl}' />">
                                                <c:out value="${p.productName}" />
                                            </a>
                                        </h2>
                                        <div class="product-specs-box">
                                            <p class="product-card-specs">
                                                <c:choose>
                                                    <c:when test="${not empty p.specs}">
                                                        <c:out value="${p.specs}" />
                                                    </c:when>
                                                    <c:otherwise>Thiết bị công nghệ chính hãng CoreTech.</c:otherwise>
                                                </c:choose>
                                            </p>
                                        </div>
                                        <div class="product-card-footer">
                                            <div class="product-price">
                                                <fmt:formatNumber value="${p.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </div>
                                            <a href="<c:out value='${detailUrl}' />"
                                               class="btn btn-sm btn-outline-accent btn-full"
                                               aria-label="Xem chi tiết <c:out value='${p.productName}' />">
                                                Xem chi tiết
                                            </a>
                                        </div>
                                    </div>
                                </article>
                            </c:forEach>
                        </div>

                        <!-- Thanh phân trang sáng gọn giữ nguyên keyword, categoryId, sort -->
                        <c:if test="${totalPages > 1}">
                            <nav class="pagination-bar" aria-label="Phân trang danh mục sản phẩm">
                                <div class="pagination-info">
                                    Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                                    (Tổng <c:out value="${totalItems}" /> sản phẩm)
                                </div>
                                <ul class="pagination-list">
                                    <li>
                                        <c:choose>
                                            <c:when test="${currentPage > 1}">
                                                <c:url var="prevUrl" value="/products">
                                                    <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                    <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                                    <c:if test="${filterSort != 'newest'}"><c:param name="sort" value="${filterSort}" /></c:if>
                                                    <c:param name="page" value="${currentPage - 1}" />
                                                </c:url>
                                                <a href="<c:out value='${prevUrl}' />" class="page-link" aria-label="Trang trước">Trước</a>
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
                                                    <c:url var="pageUrl" value="/products">
                                                        <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                        <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                                        <c:if test="${filterSort != 'newest'}"><c:param name="sort" value="${filterSort}" /></c:if>
                                                        <c:param name="page" value="${pg}" />
                                                    </c:url>
                                                    <a href="<c:out value='${pageUrl}' />" class="page-link" aria-label="Trang <c:out value='${pg}' />">
                                                        <c:out value="${pg}" />
                                                    </a>
                                                </c:otherwise>
                                            </c:choose>
                                        </li>
                                    </c:forEach>

                                    <li>
                                        <c:choose>
                                            <c:when test="${currentPage < totalPages}">
                                                <c:url var="nextUrl" value="/products">
                                                    <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                    <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                                    <c:if test="${filterSort != 'newest'}"><c:param name="sort" value="${filterSort}" /></c:if>
                                                    <c:param name="page" value="${currentPage + 1}" />
                                                </c:url>
                                                <a href="<c:out value='${nextUrl}' />" class="page-link" aria-label="Trang sau">Sau</a>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="page-link disabled" aria-disabled="true">Sau</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </li>
                                </ul>
                            </nav>
                        </c:if>
                    </c:otherwise>
                </c:choose>
            </section>
        </div>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
