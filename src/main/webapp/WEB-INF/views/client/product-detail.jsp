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
    <title>
        <c:choose>
            <c:when test="${not empty product}">
                <c:out value="${product.productName}" /> - CoreTech
            </c:when>
            <c:otherwise>
                Chi tiết sản phẩm - CoreTech
            </c:otherwise>
        </c:choose>
    </title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="products" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container">
        <c:choose>
            <c:when test="${notFound or empty product}">
                <section class="empty-card" aria-labelledby="notFoundTitle">
                    <span class="empty-icon-wrap" aria-hidden="true">
                        <svg class="ui-icon" viewBox="0 0 24 24">
                            <circle cx="12" cy="12" r="10"></circle>
                            <line x1="12" y1="8" x2="12" y2="12"></line>
                            <line x1="12" y1="16" x2="12.01" y2="16"></line>
                        </svg>
                    </span>
                    <h1 id="notFoundTitle" class="detail-title">
                        <c:choose>
                            <c:when test="${notFound}">Không tìm thấy sản phẩm (404)</c:when>
                            <c:otherwise>Không thể tải thông tin sản phẩm</c:otherwise>
                        </c:choose>
                    </h1>
                    <p>
                        <c:out value="${not empty error ? error : 'Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.'}" />
                    </p>
                    <div class="empty-actions">
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">
                            Quay lại danh sách sản phẩm
                        </a>
                        <a href="${pageContext.request.contextPath}/home" class="btn btn-secondary">
                            Về trang chủ
                        </a>
                    </div>
                </section>
            </c:when>
            <c:otherwise>
                <c:set var="prodCatLower" value="${fn:toLowerCase(product.categoryName)}" />

                <!-- Breadcrumb rõ nét trên nền sáng -->
                <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
                    <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
                    <span class="breadcrumb-sep" aria-hidden="true">/</span>
                    <a href="${pageContext.request.contextPath}/products">Sản phẩm</a>
                    <span class="breadcrumb-sep" aria-hidden="true">/</span>
                    <c:url var="catBreadcrumbUrl" value="/products">
                        <c:param name="categoryId" value="${product.categoryId}" />
                    </c:url>
                    <a href="<c:out value='${catBreadcrumbUrl}' />">
                        <c:out value="${product.categoryName}" />
                    </a>
                    <span class="breadcrumb-sep" aria-hidden="true">/</span>
                    <span aria-current="page"><c:out value="${product.productName}" /></span>
                </nav>

                <!-- Khối chi tiết sản phẩm -->
                <section class="detail-card" aria-labelledby="productDetailTitle">
                    <div class="detail-visual">
                        <span class="detail-visual-circle" aria-hidden="true">
                            <c:choose>
                                <c:when test="${fn:contains(prodCatLower, 'điện thoại') or fn:contains(prodCatLower, 'phone')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="2" width="12" height="20" rx="2"></rect><line x1="12" y1="18" x2="12.01" y2="18"></line></svg>
                                </c:when>
                                <c:when test="${fn:contains(prodCatLower, 'laptop')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="12" rx="2"></rect><line x1="2" y1="20" x2="22" y2="20"></line></svg>
                                </c:when>
                                <c:when test="${fn:contains(prodCatLower, 'chuột') or fn:contains(prodCatLower, 'mouse')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="3" width="12" height="18" rx="6"></rect><line x1="12" y1="7" x2="12" y2="11"></line></svg>
                                </c:when>
                                <c:when test="${fn:contains(prodCatLower, 'bàn phím') or fn:contains(prodCatLower, 'keyboard')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="2" y="6" width="20" height="12" rx="2"></rect><line x1="6" y1="10" x2="6.01" y2="10"></line><line x1="10" y1="10" x2="10.01" y2="10"></line><line x1="14" y1="10" x2="14.01" y2="10"></line><line x1="18" y1="10" x2="18.01" y2="10"></line><line x1="7" y1="14" x2="17" y2="14"></line></svg>
                                </c:when>
                                <c:when test="${fn:contains(prodCatLower, 'camera')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"></path><circle cx="12" cy="13" r="4"></circle></svg>
                                </c:when>
                                <c:when test="${fn:contains(prodCatLower, 'đồng hồ') or fn:contains(prodCatLower, 'watch')}">
                                    <svg class="ui-icon" viewBox="0 0 24 24"><circle cx="12" cy="12" r="6"></circle><polyline points="12 9 12 12 14 13"></polyline></svg>
                                </c:when>
                                <c:otherwise>
                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="5" y="5" width="14" height="14" rx="2"></rect><rect x="9" y="9" width="6" height="6"></rect><line x1="9" y1="1" x2="9" y2="5"></line><line x1="15" y1="1" x2="15" y2="5"></line><line x1="9" y1="19" x2="9" y2="23"></line><line x1="15" y1="19" x2="15" y2="23"></line></svg>
                                </c:otherwise>
                            </c:choose>
                        </span>
                        <div class="detail-visual-caption">
                            Mã sản phẩm #<c:out value="${product.productId}" /> &middot;
                            <c:out value="${product.categoryName}" />
                        </div>
                    </div>

                    <div>
                        <div class="detail-meta-row">
                            <span class="badge badge-category">
                                <c:out value="${product.categoryName}" />
                            </span>
                            <c:choose>
                                <c:when test="${product.stockQuantity > 0}">
                                    <span class="badge badge-in-stock">
                                        Còn <c:out value="${product.stockQuantity}" /> sản phẩm
                                    </span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-out-of-stock">Hết hàng</span>
                                </c:otherwise>
                            </c:choose>
                            <c:if test="${reviewCount > 0}">
                                <span class="rating-pill">
                                    <span class="star-glyph" aria-hidden="true">★</span>
                                    <fmt:formatNumber value="${averageRating}" minFractionDigits="1" maxFractionDigits="1" /> / 5
                                    (<c:out value="${reviewCount}" /> đánh giá)
                                </span>
                            </c:if>
                        </div>

                        <h1 id="productDetailTitle" class="detail-title">
                            <c:out value="${product.productName}" />
                        </h1>

                        <div class="detail-price-box">
                            <span class="detail-price-label">Giá bán niêm yết</span>
                            <span class="detail-price">
                                <fmt:formatNumber value="${product.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </span>
                        </div>

                        <div class="detail-specs-box">
                            <h2>Thông số kỹ thuật</h2>
                            <p class="detail-specs-text">
                                <c:choose>
                                    <c:when test="${not empty product.specs}">
                                        <c:out value="${product.specs}" />
                                    </c:when>
                                    <c:otherwise>Đang cập nhật thông số kỹ thuật chi tiết.</c:otherwise>
                                </c:choose>
                            </p>
                        </div>

                        <div class="detail-actions">
                            <div class="detail-action-row">
                                <c:choose>
                                    <c:when test="${product.stockQuantity > 0}">
                                        <button type="button" class="btn btn-lg btn-disabled" disabled aria-disabled="true">
                                            Thêm vào giỏ hàng (Sắp ra mắt)
                                        </button>
                                    </c:when>
                                    <c:otherwise>
                                        <button type="button" class="btn btn-lg btn-out-disabled" disabled aria-disabled="true">
                                            Hết hàng
                                        </button>
                                    </c:otherwise>
                                </c:choose>
                                <a href="${pageContext.request.contextPath}/products" class="btn btn-lg btn-secondary">
                                    Tiếp tục xem sản phẩm
                                </a>
                            </div>
                            <c:if test="${product.stockQuantity > 0}">
                                <p class="detail-action-note">
                                    Chức năng giỏ hàng và đặt hàng trực tuyến đang được hoàn thiện ở bước tiếp theo.
                                </p>
                            </c:if>
                        </div>
                    </div>
                </section>

                <!-- Khối Đánh giá từ khách hàng (chỉ đọc ở V1) -->
                <section class="reviews-card" aria-labelledby="reviewsTitle">
                    <div class="reviews-summary">
                        <div>
                            <h2 id="reviewsTitle" class="section-title">Đánh giá từ khách hàng</h2>
                            <p class="section-subtitle">
                                Tổng cộng <c:out value="${reviewCount}" /> lượt đánh giá cho sản phẩm này.
                            </p>
                        </div>
                        <c:if test="${reviewCount > 0}">
                            <div class="reviews-score">
                                <span class="star-glyph" aria-hidden="true">★</span>
                                <span class="reviews-score-value">
                                    <fmt:formatNumber value="${averageRating}" minFractionDigits="1" maxFractionDigits="1" />
                                </span>
                                <span class="section-subtitle">/ 5 sao</span>
                            </div>
                        </c:if>
                    </div>

                    <c:choose>
                        <c:when test="${empty reviews}">
                            <p class="section-subtitle">Chưa có đánh giá nào cho sản phẩm này.</p>
                        </c:when>
                        <c:otherwise>
                            <div class="reviews-list">
                                <c:forEach var="rv" items="${reviews}">
                                    <article class="review-item">
                                        <div class="review-item-head">
                                            <span class="review-author">
                                                <c:out value="${rv.reviewerName}" />
                                            </span>
                                            <c:if test="${not empty reviewDates[rv.reviewId]}">
                                                <span class="review-date">
                                                    <c:out value="${reviewDates[rv.reviewId]}" />
                                                </span>
                                            </c:if>
                                        </div>
                                        <div class="review-stars" aria-label="Đánh giá <c:out value='${rv.rating}' /> trên 5 sao">
                                            <span class="star-glyph" aria-hidden="true">★</span>
                                            <span><c:out value="${rv.rating}" /> / 5</span>
                                        </div>
                                        <c:if test="${not empty rv.comment}">
                                            <p class="review-comment">
                                                <c:out value="${rv.comment}" />
                                            </p>
                                        </c:if>
                                    </article>
                                </c:forEach>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </section>

                <!-- Khối Sản phẩm liên quan -->
                <c:if test="${not empty relatedProducts}">
                    <section class="section-block" aria-labelledby="relatedProductsTitle">
                        <div class="section-header">
                            <div>
                                <h2 id="relatedProductsTitle" class="section-title">Sản phẩm liên quan</h2>
                                <p class="section-subtitle">Các thiết bị cùng danh mục đang mở bán tại CoreTech.</p>
                            </div>
                        </div>

                        <div class="product-grid">
                            <c:forEach var="rp" items="${relatedProducts}">
                                <c:set var="rpCatLower" value="${fn:toLowerCase(rp.categoryName)}" />
                                <c:url var="relatedUrl" value="/product-detail">
                                    <c:param name="id" value="${rp.productId}" />
                                </c:url>
                                <article class="product-card">
                                    <div class="product-card-visual">
                                        <div class="product-card-badges">
                                            <span class="badge badge-category">
                                                <c:out value="${rp.categoryName}" />
                                            </span>
                                            <c:choose>
                                                <c:when test="${rp.stockQuantity > 0}">
                                                    <span class="badge badge-in-stock">Còn hàng</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge badge-out-of-stock">Hết hàng</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                        <span class="product-visual-badge" aria-hidden="true">
                                            <c:choose>
                                                <c:when test="${fn:contains(rpCatLower, 'điện thoại') or fn:contains(rpCatLower, 'phone')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="2" width="12" height="20" rx="2"></rect><line x1="12" y1="18" x2="12.01" y2="18"></line></svg>
                                                </c:when>
                                                <c:when test="${fn:contains(rpCatLower, 'laptop')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="12" rx="2"></rect><line x1="2" y1="20" x2="22" y2="20"></line></svg>
                                                </c:when>
                                                <c:when test="${fn:contains(rpCatLower, 'chuột') or fn:contains(rpCatLower, 'mouse')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="6" y="3" width="12" height="18" rx="6"></rect><line x1="12" y1="7" x2="12" y2="11"></line></svg>
                                                </c:when>
                                                <c:when test="${fn:contains(rpCatLower, 'bàn phím') or fn:contains(rpCatLower, 'keyboard')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="2" y="6" width="20" height="12" rx="2"></rect><line x1="6" y1="10" x2="6.01" y2="10"></line><line x1="10" y1="10" x2="10.01" y2="10"></line><line x1="14" y1="10" x2="14.01" y2="10"></line><line x1="18" y1="10" x2="18.01" y2="10"></line><line x1="7" y1="14" x2="17" y2="14"></line></svg>
                                                </c:when>
                                                <c:when test="${fn:contains(rpCatLower, 'camera')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"></path><circle cx="12" cy="13" r="4"></circle></svg>
                                                </c:when>
                                                <c:when test="${fn:contains(rpCatLower, 'đồng hồ') or fn:contains(rpCatLower, 'watch')}">
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><circle cx="12" cy="12" r="6"></circle><polyline points="12 9 12 12 14 13"></polyline></svg>
                                                </c:when>
                                                <c:otherwise>
                                                    <svg class="ui-icon" viewBox="0 0 24 24"><rect x="5" y="5" width="14" height="14" rx="2"></rect><rect x="9" y="9" width="6" height="6"></rect><line x1="9" y1="1" x2="9" y2="5"></line><line x1="15" y1="1" x2="15" y2="5"></line><line x1="9" y1="19" x2="9" y2="23"></line><line x1="15" y1="19" x2="15" y2="23"></line></svg>
                                                </c:otherwise>
                                            </c:choose>
                                        </span>
                                    </div>
                                    <div class="product-card-body">
                                        <h3 class="product-card-title">
                                            <a href="<c:out value='${relatedUrl}' />">
                                                <c:out value="${rp.productName}" />
                                            </a>
                                        </h3>
                                        <div class="product-specs-box">
                                            <p class="product-card-specs">
                                                <c:choose>
                                                    <c:when test="${not empty rp.specs}">
                                                        <c:out value="${rp.specs}" />
                                                    </c:when>
                                                    <c:otherwise>Thiết bị công nghệ chính hãng CoreTech.</c:otherwise>
                                                </c:choose>
                                            </p>
                                        </div>
                                        <div class="product-card-footer">
                                            <div class="product-price">
                                                <fmt:formatNumber value="${rp.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </div>
                                            <a href="<c:out value='${relatedUrl}' />"
                                               class="btn btn-sm btn-outline-accent btn-full"
                                               aria-label="Xem chi tiết <c:out value='${rp.productName}' />">
                                                Xem chi tiết
                                            </a>
                                        </div>
                                    </div>
                                </article>
                            </c:forEach>
                        </div>
                    </section>
                </c:if>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
