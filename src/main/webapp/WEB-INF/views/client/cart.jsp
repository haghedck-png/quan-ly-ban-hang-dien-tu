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
    <title>Giỏ hàng - CoreTech</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css?v=2">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="cart" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container">
        <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
            <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span aria-current="page">Giỏ hàng</span>
        </nav>

        <div class="page-head-row">
            <div>
                <h1 class="catalog-heading">Giỏ hàng của bạn</h1>
                <p class="catalog-count">
                    <c:choose>
                        <c:when test="${cartTotalItems > 0}">
                            Đang có <c:out value="${cartTotalItems}" /> sản phẩm trong giỏ (đơn giá cập nhật trực tiếp từ hệ thống).
                        </c:when>
                        <c:otherwise>
                            Giỏ hàng của bạn hiện đang trống.
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
            <c:if test="${not empty cartItems}">
                <form method="post" action="${pageContext.request.contextPath}/cart" class="inline-form">
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                    <input type="hidden" name="action" value="clear">
                    <button type="submit" class="btn btn-sm btn-danger-outline">
                        Xóa toàn bộ giỏ
                    </button>
                </form>
            </c:if>
        </div>

        <!-- Thông báo thành công -->
        <c:choose>
            <c:when test="${not empty successNotice}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span><c:out value="${successNotice}" /></span>
                </div>
            </c:when>
            <c:when test="${param.message == 'added'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đã thêm sản phẩm vào giỏ hàng.</span>
                </div>
            </c:when>
            <c:when test="${param.message == 'updated'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đã cập nhật số lượng sản phẩm trong giỏ hàng.</span>
                </div>
            </c:when>
            <c:when test="${param.message == 'removed'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đã xóa sản phẩm khỏi giỏ hàng.</span>
                </div>
            </c:when>
            <c:when test="${param.message == 'cleared'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đã làm trống toàn bộ giỏ hàng.</span>
                </div>
            </c:when>
        </c:choose>

        <!-- Thông báo lỗi -->
        <c:choose>
            <c:when test="${not empty error}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span><c:out value="${error}" /></span>
                </div>
            </c:when>
            <c:when test="${param.error == 'empty'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Giỏ hàng đang trống. Vui lòng thêm sản phẩm trước khi tiến hành đặt hàng.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'order_not_found'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Không tìm thấy đơn hàng yêu cầu hoặc bạn không có quyền xem đơn hàng này.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'invalid'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Thao tác giỏ hàng không hợp lệ, vui lòng thử lại.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'stock'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Số lượng yêu cầu vượt quá tồn kho hiện có hoặc sản phẩm đã hết hàng.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'unavailable'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'system'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.</span>
                </div>
            </c:when>
        </c:choose>

        <!-- Cảnh báo điều chỉnh tồn kho tự động -->
        <c:if test="${not empty cartWarnings}">
            <div class="alert alert-warning" role="status">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                    <line x1="12" y1="9" x2="12" y2="13"></line>
                    <line x1="12" y1="17" x2="12.01" y2="17"></line>
                </svg>
                <ul class="alert-list">
                    <c:forEach var="warn" items="${cartWarnings}">
                        <li><c:out value="${warn}" /></li>
                    </c:forEach>
                </ul>
            </div>
        </c:if>

        <c:choose>
            <c:when test="${empty cartItems}">
                <section class="empty-card" aria-labelledby="emptyCartTitle">
                    <span class="empty-icon-wrap" aria-hidden="true">
                        <svg class="ui-icon" viewBox="0 0 24 24">
                            <circle cx="9" cy="21" r="1"></circle>
                            <circle cx="20" cy="21" r="1"></circle>
                            <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"></path>
                        </svg>
                    </span>
                    <h2 id="emptyCartTitle">Giỏ hàng của bạn chưa có sản phẩm nào</h2>
                    <p>Hãy khám phá các sản phẩm điện thoại, laptop và linh kiện công nghệ chính hãng đang mở bán tại CoreTech.</p>
                    <div class="empty-actions">
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">
                            Khám phá sản phẩm
                        </a>
                        <a href="${pageContext.request.contextPath}/home" class="btn btn-secondary">
                            Về trang chủ
                        </a>
                    </div>
                </section>
            </c:when>
            <c:otherwise>
                <div class="cart-layout">
                    <!-- Cột trái: Danh sách sản phẩm trong giỏ -->
                    <section class="cart-list-card" aria-label="Danh sách sản phẩm trong giỏ">
                        <c:forEach var="item" items="${cartItems}">
                            <c:url var="detailUrl" value="/product-detail">
                                <c:param name="id" value="${item.product.productId}" />
                            </c:url>
                            <c:set var="cartImgLower" value="${fn:toLowerCase(item.product.imageUrl)}" />
                            <c:choose>
                                <c:when test="${not empty item.product.imageUrl and (fn:startsWith(cartImgLower, 'https://') or fn:startsWith(cartImgLower, 'http://'))}">
                                    <c:set var="cartImgSrc" value="${item.product.imageUrl}" />
                                </c:when>
                                <c:when test="${not empty item.product.imageUrl and fn:startsWith(item.product.imageUrl, '/assets/')}">
                                    <c:url var="cartImgSrc" value="${item.product.imageUrl}" />
                                </c:when>
                                <c:otherwise>
                                    <c:set var="cartImgSrc" value="${defaultProductImg}" />
                                </c:otherwise>
                            </c:choose>
                            <article class="cart-item-row">
                                <div class="cart-item-product">
                                    <a href="<c:out value='${detailUrl}' />" class="cart-item-thumb-frame" aria-label="Xem chi tiết <c:out value='${item.product.productName}' />">
                                        <img src="<c:out value='${cartImgSrc}' />"
                                             alt="<c:out value='${item.product.productName}' />"
                                             class="cart-item-thumb-img"
                                             referrerpolicy="no-referrer"
                                             loading="lazy"
                                             onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                                    </a>
                                    <div class="cart-item-main">
                                        <div class="cart-item-head">
                                            <span class="badge badge-category">
                                                <c:out value="${item.product.categoryName}" />
                                            </span>
                                            <span class="badge badge-in-stock">
                                                Còn <c:out value="${item.product.stockQuantity}" /> trong kho
                                            </span>
                                        </div>
                                        <h2 class="cart-item-title">
                                            <a href="<c:out value='${detailUrl}' />">
                                                <c:out value="${item.product.productName}" />
                                            </a>
                                        </h2>
                                        <p class="cart-item-unit-price">
                                            Đơn giá:
                                            <strong>
                                                <fmt:formatNumber value="${item.product.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </strong>
                                        </p>
                                    </div>
                                </div>

                                <div class="cart-item-actions">
                                    <form method="post" action="${pageContext.request.contextPath}/cart" class="cart-qty-form">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update">
                                        <input type="hidden" name="productId" value="<c:out value='${item.product.productId}' />">
                                        <label for="qty-<c:out value='${item.product.productId}' />" class="sr-only">
                                            Số lượng cho <c:out value="${item.product.productName}" />
                                        </label>
                                        <input type="number"
                                               id="qty-<c:out value='${item.product.productId}' />"
                                               name="quantity"
                                               class="form-control cart-qty-input"
                                               value="<c:out value='${item.quantity}' />"
                                               min="0"
                                               max="<c:out value='${item.product.stockQuantity}' />"
                                               required>
                                        <button type="submit" class="btn btn-sm btn-secondary">Cập nhật</button>
                                    </form>

                                    <div class="cart-item-subtotal">
                                        <span class="cart-subtotal-label">Thành tiền</span>
                                        <span class="cart-subtotal-value">
                                            <fmt:formatNumber value="${item.lineTotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </span>
                                    </div>

                                    <form method="post" action="${pageContext.request.contextPath}/cart" class="inline-form">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="remove">
                                        <input type="hidden" name="productId" value="<c:out value='${item.product.productId}' />">
                                        <button type="submit"
                                                class="btn btn-sm btn-danger-outline"
                                                aria-label="Xóa <c:out value='${item.product.productName}' /> khỏi giỏ">
                                            Xóa
                                        </button>
                                    </form>
                                </div>
                            </article>
                        </c:forEach>
                    </section>

                    <!-- Cột phải: Tóm tắt đơn hàng -->
                    <aside class="order-summary-card" aria-labelledby="cartSummaryTitle">
                        <h2 id="cartSummaryTitle" class="summary-title">Tóm tắt đơn hàng</h2>

                        <div class="summary-row">
                            <span>Tổng số lượng</span>
                            <strong><c:out value="${cartTotalItems}" /> sản phẩm</strong>
                        </div>
                        <div class="summary-row">
                            <span>Tạm tính</span>
                            <strong>
                                <fmt:formatNumber value="${cartSubtotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </strong>
                        </div>
                        <div class="summary-row">
                            <span>Phí vận chuyển</span>
                            <span class="summary-free">Miễn phí</span>
                        </div>

                        <div class="summary-divider"></div>

                        <div class="summary-total">
                            <span>Tổng thanh toán</span>
                            <span class="summary-total-price">
                                <fmt:formatNumber value="${cartSubtotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </span>
                        </div>

                        <c:if test="${requiresApproval}">
                            <div class="summary-approval-note" role="status">
                                Đơn hàng từ <strong>50.000.000 ₫</strong> trở lên sẽ tự động chuyển trạng thái
                                <strong>Chờ Admin phê duyệt</strong> sau khi xác nhận.
                            </div>
                        </c:if>

                        <div class="summary-actions">
                            <a href="${pageContext.request.contextPath}/checkout" class="btn btn-lg btn-primary btn-full">
                                Tiến hành đặt hàng
                            </a>
                            <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary btn-full">
                                Tiếp tục mua sắm
                            </a>
                        </div>

                        <c:if test="${empty sessionScope.currentUser}">
                            <p class="summary-footnote">
                                Bạn chưa đăng nhập — khi bấm <strong>Tiến hành đặt hàng</strong>, hệ thống sẽ chuyển sang trang đăng nhập và vẫn giữ nguyên giỏ hàng này.
                            </p>
                        </c:if>
                    </aside>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
