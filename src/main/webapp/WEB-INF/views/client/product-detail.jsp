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
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css?v=6">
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
                <c:set var="prodImgLower" value="${fn:toLowerCase(product.imageUrl)}" />
                <c:choose>
                    <c:when test="${not empty product.imageUrl and (fn:startsWith(prodImgLower, 'https://') or fn:startsWith(prodImgLower, 'http://'))}">
                        <c:set var="detailImgSrc" value="${product.imageUrl}" />
                    </c:when>
                    <c:when test="${not empty product.imageUrl and fn:startsWith(product.imageUrl, '/assets/')}">
                        <c:url var="detailImgSrc" value="${product.imageUrl}" />
                    </c:when>
                    <c:otherwise>
                        <c:set var="detailImgSrc" value="${defaultProductImg}" />
                    </c:otherwise>
                </c:choose>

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

                <!-- Thông báo sau khi thao tác thêm giỏ hàng -->
                <c:if test="${param.cart == 'added'}">
                    <div class="alert alert-success" role="status">
                        <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                            <polyline points="22 4 12 14.01 9 11.01"></polyline>
                        </svg>
                        <span>
                            <c:choose>
                                <c:when test="${not empty sessionScope.cartFlashNotice}">
                                    <c:out value="${sessionScope.cartFlashNotice}" />
                                </c:when>
                                <c:otherwise>Đã thêm sản phẩm vào giỏ hàng thành công.</c:otherwise>
                            </c:choose>
                            <a href="${pageContext.request.contextPath}/cart" class="alert-inline-link">Xem giỏ hàng</a>
                        </span>
                    </div>
                    <c:remove var="cartFlashNotice" scope="session" />
                </c:if>
                <c:if test="${param.cart == 'error' and not empty sessionScope.cartFlashError}">
                    <div class="alert alert-error" role="alert">
                        <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                            <circle cx="12" cy="12" r="10"></circle>
                            <line x1="12" y1="8" x2="12" y2="12"></line>
                            <line x1="12" y1="16" x2="12.01" y2="16"></line>
                        </svg>
                        <span><c:out value="${sessionScope.cartFlashError}" /></span>
                    </div>
                    <c:remove var="cartFlashError" scope="session" />
                </c:if>

                <!-- Khối chi tiết sản phẩm -->
                <section class="detail-card" aria-labelledby="productDetailTitle">
                    <div class="detail-visual">
                        <div class="detail-image-frame">
                            <img src="<c:out value='${detailImgSrc}' />"
                                 alt="<c:out value='${product.productName}' />"
                                 class="detail-product-img"
                                 referrerpolicy="no-referrer"
                                 loading="lazy"
                                 onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                        </div>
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
                            <a href="#reviews" class="rating-pill rating-pill-link">
                                <span class="star-svg-row" aria-hidden="true">
                                    <c:forEach begin="1" end="5" var="st">
                                        <svg class="star-svg ${averageRating >= st - 0.25 ? 'is-filled' : ''}" viewBox="0 0 24 24">
                                            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                        </svg>
                                    </c:forEach>
                                </span>
                                <c:choose>
                                    <c:when test="${reviewCount > 0}">
                                        <strong><fmt:formatNumber value="${averageRating}" minFractionDigits="1" maxFractionDigits="1" /></strong> / 5
                                        (<c:out value="${reviewCount}" /> đánh giá)
                                    </c:when>
                                    <c:otherwise>Chưa có đánh giá</c:otherwise>
                                </c:choose>
                            </a>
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
                            <c:choose>
                                <c:when test="${product.stockQuantity > 0}">
                                    <c:set var="maxBuyQty" value="${product.stockQuantity > 99 ? 99 : product.stockQuantity}" />
                                    <form method="post" action="${pageContext.request.contextPath}/cart" class="add-to-cart-form">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="add">
                                        <input type="hidden" name="productId" value="<c:out value='${product.productId}' />">
                                        <input type="hidden" name="redirect" value="detail">
                                        <div class="detail-action-row">
                                            <div class="qty-control">
                                                <label for="detailQuantity" class="qty-label">Số lượng</label>
                                                <input type="number"
                                                       id="detailQuantity"
                                                       name="quantity"
                                                       class="form-control qty-input"
                                                       value="1"
                                                       min="1"
                                                       max="<c:out value='${maxBuyQty}' />"
                                                       required>
                                            </div>
                                            <button type="submit" class="btn btn-lg btn-primary">
                                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                                    <circle cx="9" cy="21" r="1"></circle>
                                                    <circle cx="20" cy="21" r="1"></circle>
                                                    <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"></path>
                                                </svg>
                                                <span>Thêm vào giỏ hàng</span>
                                            </button>
                                            <a href="${pageContext.request.contextPath}/cart" class="btn btn-lg btn-secondary">
                                                Xem giỏ hàng
                                            </a>
                                        </div>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <div class="detail-action-row">
                                        <button type="button" class="btn btn-lg btn-out-disabled" disabled aria-disabled="true">
                                            Hết hàng
                                        </button>
                                        <a href="${pageContext.request.contextPath}/products" class="btn btn-lg btn-secondary">
                                            Tiếp tục xem sản phẩm
                                        </a>
                                    </div>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </section>

                <section id="reviews" class="reviews-card" aria-labelledby="reviewsTitle">
                    <div class="reviews-summary">
                        <div>
                            <h2 id="reviewsTitle" class="section-title">Đánh giá từ khách hàng</h2>
                            <p class="section-subtitle">
                                Tổng cộng <c:out value="${reviewCount}" /> lượt đánh giá cho sản phẩm này.
                            </p>
                        </div>
                        <div class="reviews-score-block">
                            <div class="reviews-score">
                                <span class="reviews-score-value">
                                    <c:choose>
                                        <c:when test="${reviewCount > 0}">
                                            <fmt:formatNumber value="${averageRating}" minFractionDigits="1" maxFractionDigits="1" />
                                        </c:when>
                                        <c:otherwise>0.0</c:otherwise>
                                    </c:choose>
                                </span>
                                <span class="section-subtitle">/ 5</span>
                            </div>
                            <div class="star-svg-row" aria-hidden="true">
                                <c:forEach begin="1" end="5" var="st">
                                    <svg class="star-svg star-svg-md ${reviewCount > 0 and averageRating >= st - 0.25 ? 'is-filled' : ''}" viewBox="0 0 24 24">
                                        <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                    </svg>
                                </c:forEach>
                            </div>
                        </div>
                    </div>

                    <c:if test="${not empty reviewSuccess}">
                        <div class="alert alert-success" role="status">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                            <span><c:out value="${reviewSuccess}" /></span>
                        </div>
                    </c:if>

                    <c:if test="${not empty reviewError}">
                        <div class="alert alert-error" role="alert">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <circle cx="12" cy="12" r="10"></circle>
                                <line x1="12" y1="8" x2="12" y2="12"></line>
                                <line x1="12" y1="16" x2="12.01" y2="16"></line>
                            </svg>
                            <span><c:out value="${reviewError}" /></span>
                        </div>
                    </c:if>

                    <c:choose>
                        <c:when test="${canReview}">
                            <form method="post" action="${pageContext.request.contextPath}/reviews" class="review-form-box">
                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                <input type="hidden" name="productId" value="<c:out value='${product.productId}' />">

                                <div class="review-form-head">
                                    <h3 class="review-form-title">Viết đánh giá của bạn</h3>
                                    <span class="review-form-sub">Chỉ dành cho khách hàng đã mua sản phẩm này</span>
                                </div>

                                <div class="review-rating-field">
                                    <span class="form-label">Đánh giá của bạn</span>
                                    <div id="starRatingPicker" class="star-picker" role="radiogroup" aria-label="Chọn số sao từ 1 đến 5">
                                        <c:forEach begin="1" end="5" var="st">
                                            <label class="star-picker-btn ${st <= 5 ? 'is-filled' : ''}" data-value="<c:out value='${st}' />">
                                                <input type="radio"
                                                       name="rating"
                                                       value="<c:out value='${st}' />"
                                                       class="sr-only"
                                                       <c:if test="${st == 5}">checked</c:if>>
                                                <svg class="star-svg star-svg-lg" viewBox="0 0 24 24" aria-hidden="true">
                                                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                                </svg>
                                                <span class="sr-only"><c:out value="${st}" /> sao</span>
                                            </label>
                                        </c:forEach>
                                        <span id="starRatingText" class="star-picker-label">5/5 - Rất hài lòng</span>
                                    </div>
                                </div>

                                <div class="review-comment-field">
                                    <div class="review-label-row">
                                        <label for="reviewCommentInput" class="form-label">Nhận xét chi tiết</label>
                                        <span id="reviewCharCount" class="review-char-count">0 / 500</span>
                                    </div>
                                    <textarea id="reviewCommentInput"
                                              name="comment"
                                              class="form-control review-textarea"
                                              rows="3"
                                              maxlength="500"
                                              required
                                              placeholder="Chia sẻ cảm nhận thực tế về chất lượng, hiệu năng và đóng gói sản phẩm..."></textarea>
                                </div>

                                <div class="review-form-actions">
                                    <button type="submit" class="btn btn-primary">Gửi đánh giá</button>
                                </div>
                            </form>
                        </c:when>
                        <c:when test="${not empty sessionScope.currentUser and hasReviewed}">
                            <p class="review-eligibility-note">Bạn đã đánh giá sản phẩm này. Cảm ơn bạn đã đóng góp nhận xét!</p>
                        </c:when>
                        <c:otherwise>
                            <p class="review-eligibility-note">Đăng nhập và hoàn tất mua sản phẩm này để gửi đánh giá.</p>
                        </c:otherwise>
                    </c:choose>

                    <c:choose>
                        <c:when test="${empty reviews}">
                            <div class="review-empty-box">
                                <p>Chưa có đánh giá nào cho sản phẩm này. Hãy là người đầu tiên chia sẻ trải nghiệm sau khi mua hàng.</p>
                            </div>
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
                                            <span class="star-svg-row" aria-hidden="true">
                                                <c:forEach begin="1" end="5" var="st">
                                                    <svg class="star-svg ${rv.rating >= st ? 'is-filled' : ''}" viewBox="0 0 24 24">
                                                        <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"></polygon>
                                                    </svg>
                                                </c:forEach>
                                            </span>
                                            <span class="review-rating-num"><c:out value="${rv.rating}" /> / 5</span>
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
                                <c:url var="relatedUrl" value="/product-detail">
                                    <c:param name="id" value="${rp.productId}" />
                                </c:url>
                                <c:set var="rpImgLower" value="${fn:toLowerCase(rp.imageUrl)}" />
                                <c:choose>
                                    <c:when test="${not empty rp.imageUrl and (fn:startsWith(rpImgLower, 'https://') or fn:startsWith(rpImgLower, 'http://'))}">
                                        <c:set var="rpImgSrc" value="${rp.imageUrl}" />
                                    </c:when>
                                    <c:when test="${not empty rp.imageUrl and fn:startsWith(rp.imageUrl, '/assets/')}">
                                        <c:url var="rpImgSrc" value="${rp.imageUrl}" />
                                    </c:when>
                                    <c:otherwise>
                                        <c:set var="rpImgSrc" value="${defaultProductImg}" />
                                    </c:otherwise>
                                </c:choose>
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
                                        <a href="<c:out value='${relatedUrl}' />" class="product-thumb-frame" aria-label="Xem chi tiết <c:out value='${rp.productName}' />">
                                            <img src="<c:out value='${rpImgSrc}' />"
                                                 alt="<c:out value='${rp.productName}' />"
                                                 class="product-thumb-img"
                                                 referrerpolicy="no-referrer"
                                                 loading="lazy"
                                                 onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                                        </a>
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

<script src="${pageContext.request.contextPath}/assets/js/reviews.js?v=1" defer></script>
<jsp:include page="_footer.jsp" />
</body>
</html>
