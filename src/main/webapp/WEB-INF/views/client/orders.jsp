<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<c:url var="defaultProductImg" value="/assets/images/products/default-product.svg" />
<c:url var="paymentQrUrl" value="/assets/images/payment-qr.png">
    <c:param name="v" value="1" />
</c:url>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đơn hàng của tôi - CoreTech</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css?v=6">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="orders" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container orders-page-container">
        <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
            <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span aria-current="page">Đơn hàng của tôi</span>
        </nav>

        <div class="page-head-row">
            <div>
                <h1 class="catalog-heading">Đơn hàng của tôi</h1>
                <p class="catalog-count">
                    Theo dõi tiến độ, thông tin thanh toán và lịch sử đặt mua của
                    <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${fn:length(orders)}" /> đơn hàng).
                </p>
            </div>
            <div class="page-head-actions">
                <a href="${pageContext.request.contextPath}/warranty-requests" class="btn btn-outline-accent">
                    Bảo hành &amp; Đổi trả
                </a>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">
                    Tiếp tục mua sắm
                </a>
            </div>
        </div>

        <c:choose>
            <c:when test="${param.message == 'placed_bank_transfer'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đặt hàng thành công! Vui lòng hoàn tất chuyển khoản theo mã QR và nội dung bên dưới để nhân viên CoreTech xác nhận thanh toán.</span>
                </div>
            </c:when>
            <c:when test="${param.message == 'cancelled'}">
                <div class="alert alert-success" role="status">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                    </svg>
                    <span>Đã hủy đơn hàng và hoàn lại số lượng tồn kho thành công.</span>
                </div>
            </c:when>
        </c:choose>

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
            <c:when test="${param.error == 'paid_cannot_cancel'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Đơn hàng đã được thanh toán nên không thể tự hủy. Vui lòng liên hệ nhân viên bán hàng để được hỗ trợ hoàn tiền.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'cannot_cancel'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Không thể hủy đơn hàng này (đơn không tồn tại, không thuộc tài khoản của bạn hoặc đã qua trạng thái chờ xử lý).</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'invalid_order'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Mã đơn hàng không hợp lệ.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'invalid_action'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Thao tác yêu cầu không hợp lệ.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'system_error'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Hệ thống đang bận hoặc có lỗi dữ liệu khi xử lý yêu cầu, vui lòng thử lại sau.</span>
                </div>
            </c:when>
        </c:choose>

        <c:if test="${not empty selectedOrder}">
            <c:url var="ordersListUrl" value="/orders" />
            <c:set var="stepLevel" value="1" />
            <c:choose>
                <c:when test="${selectedOrder.status == 'CONFIRMED'}"><c:set var="stepLevel" value="2" /></c:when>
                <c:when test="${selectedOrder.status == 'SHIPPING'}"><c:set var="stepLevel" value="3" /></c:when>
                <c:when test="${selectedOrder.status == 'COMPLETED'}"><c:set var="stepLevel" value="4" /></c:when>
            </c:choose>

            <section class="order-detail-shell" aria-labelledby="selectedOrderTitle">
                <div class="order-topbar-card">
                    <div class="order-topbar-left">
                        <a href="<c:out value='${ordersListUrl}' />" class="btn btn-sm btn-secondary order-back-btn">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <line x1="19" y1="12" x2="5" y2="12"></line>
                                <polyline points="12 19 5 12 12 5"></polyline>
                            </svg>
                            <span>Danh sách</span>
                        </a>
                        <div class="order-topbar-heading">
                            <h2 id="selectedOrderTitle" class="order-detail-title">
                                Đơn hàng #<c:out value="${selectedOrder.orderId}" />
                            </h2>
                            <span class="order-topbar-date">Đặt lúc <c:out value="${not empty selectedOrderDate ? selectedOrderDate : '—'}" /></span>
                        </div>
                    </div>

                    <div class="order-topbar-badges">
                        <c:choose>
                            <c:when test="${selectedOrder.status == 'PENDING'}">
                                <span class="badge badge-with-dot badge-order-pending"><span class="badge-dot" aria-hidden="true"></span>Chờ xác nhận</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'PENDING_APPROVAL'}">
                                <span class="badge badge-with-dot badge-order-approval"><span class="badge-dot" aria-hidden="true"></span>Chờ duyệt đơn lớn</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CONFIRMED'}">
                                <span class="badge badge-with-dot badge-order-confirmed"><span class="badge-dot" aria-hidden="true"></span>Đã xác nhận</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'SHIPPING'}">
                                <span class="badge badge-with-dot badge-order-shipping"><span class="badge-dot" aria-hidden="true"></span>Đang giao hàng</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'COMPLETED'}">
                                <span class="badge badge-with-dot badge-order-completed"><span class="badge-dot" aria-hidden="true"></span>Hoàn tất</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CANCELLED'}">
                                <span class="badge badge-with-dot badge-order-cancelled"><span class="badge-dot" aria-hidden="true"></span>Đã hủy</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge badge-category"><c:out value="${selectedOrder.status}" /></span>
                            </c:otherwise>
                        </c:choose>

                        <c:choose>
                            <c:when test="${selectedOrder.paymentStatus == 'PAID'}">
                                <span class="badge badge-with-dot badge-pay-paid"><span class="badge-dot" aria-hidden="true"></span>Đã thanh toán</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge badge-with-dot badge-pay-unpaid"><span class="badge-dot" aria-hidden="true"></span>Chưa thanh toán</span>
                            </c:otherwise>
                        </c:choose>

                        <c:if test="${not empty selectedOrder.promoId}">
                            <span class="badge badge-promo">
                                Mã KM:
                                <c:choose>
                                    <c:when test="${not empty selectedOrder.promoCode}">
                                        <c:out value="${selectedOrder.promoCode}" />
                                    </c:when>
                                    <c:otherwise>#<c:out value="${selectedOrder.promoId}" /></c:otherwise>
                                </c:choose>
                            </span>
                        </c:if>
                    </div>
                </div>

                <c:choose>
                    <c:when test="${selectedOrder.status == 'CANCELLED'}">
                        <div class="order-cancelled-banner" role="status">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <circle cx="12" cy="12" r="10"></circle>
                                <line x1="15" y1="9" x2="9" y2="15"></line>
                                <line x1="9" y1="9" x2="15" y2="15"></line>
                            </svg>
                            <div>
                                <strong>Đơn hàng này đã bị hủy</strong>
                                <p>Số lượng sản phẩm trong đơn đã được hoàn lại vào kho CoreTech.</p>
                            </div>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <ol class="order-stepper" aria-label="Tiến trình xử lý đơn hàng">
                            <li class="stepper-item ${selectedOrder.status == 'PENDING_APPROVAL' ? 'is-approval' : (stepLevel > 1 ? 'is-done' : 'is-active')}">
                                <span class="stepper-node" aria-hidden="true">
                                    <svg class="ui-icon" viewBox="0 0 24 24">
                                        <circle cx="12" cy="12" r="9"></circle>
                                        <polyline points="12 7 12 12 15 14"></polyline>
                                    </svg>
                                </span>
                                <span class="stepper-label">
                                    <c:choose>
                                        <c:when test="${selectedOrder.status == 'PENDING_APPROVAL'}">Chờ duyệt đơn lớn</c:when>
                                        <c:otherwise>Chờ xác nhận</c:otherwise>
                                    </c:choose>
                                </span>
                            </li>
                            <li class="stepper-item ${stepLevel > 2 ? 'is-done' : (stepLevel == 2 ? 'is-active' : '')}">
                                <span class="stepper-node" aria-hidden="true">
                                    <svg class="ui-icon" viewBox="0 0 24 24">
                                        <polyline points="20 6 9 17 4 12"></polyline>
                                    </svg>
                                </span>
                                <span class="stepper-label">Đã xác nhận</span>
                            </li>
                            <li class="stepper-item ${stepLevel > 3 ? 'is-done' : (stepLevel == 3 ? 'is-active' : '')}">
                                <span class="stepper-node" aria-hidden="true">
                                    <svg class="ui-icon" viewBox="0 0 24 24">
                                        <rect x="1" y="3" width="15" height="13" rx="1"></rect>
                                        <polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon>
                                        <circle cx="5.5" cy="18.5" r="2.5"></circle>
                                        <circle cx="18.5" cy="18.5" r="2.5"></circle>
                                    </svg>
                                </span>
                                <span class="stepper-label">Đang giao</span>
                            </li>
                            <li class="stepper-item ${stepLevel == 4 ? 'is-done is-active' : ''}">
                                <span class="stepper-node" aria-hidden="true">
                                    <svg class="ui-icon" viewBox="0 0 24 24">
                                        <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                        <polyline points="22 4 12 14.01 9 11.01"></polyline>
                                    </svg>
                                </span>
                                <span class="stepper-label">Hoàn tất</span>
                            </li>
                        </ol>
                    </c:otherwise>
                </c:choose>

                <div class="order-surface-card">
                    <div class="order-info-grid">
                        <div class="order-info-item">
                            <span class="order-info-label">Ngày đặt hàng</span>
                            <strong class="order-info-value num-cell"><c:out value="${not empty selectedOrderDate ? selectedOrderDate : '—'}" /></strong>
                        </div>
                        <div class="order-info-item">
                            <span class="order-info-label">Kênh mua hàng</span>
                            <strong class="order-info-value"><c:out value="${not empty selectedOrder.orderChannel ? selectedOrder.orderChannel : 'ONLINE'}" /></strong>
                        </div>
                        <div class="order-info-item">
                            <span class="order-info-label">Phương thức thanh toán</span>
                            <strong class="order-info-value">
                                <c:choose>
                                    <c:when test="${selectedOrder.paymentMethod == 'BANK_TRANSFER'}">Chuyển khoản ngân hàng (QR)</c:when>
                                    <c:otherwise>Thanh toán khi nhận hàng (COD)</c:otherwise>
                                </c:choose>
                            </strong>
                        </div>
                        <div class="order-info-item">
                            <span class="order-info-label">Trạng thái thanh toán</span>
                            <div>
                                <c:choose>
                                    <c:when test="${selectedOrder.paymentStatus == 'PAID'}">
                                        <span class="badge badge-with-dot badge-pay-paid"><span class="badge-dot" aria-hidden="true"></span>Đã thanh toán</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-with-dot badge-pay-unpaid"><span class="badge-dot" aria-hidden="true"></span>Chưa thanh toán</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </div>
                        <div class="order-info-item order-info-address">
                            <span class="order-info-label">Địa chỉ giao hàng</span>
                            <strong class="order-info-value"><c:out value="${not empty selectedOrder.shippingAddress ? selectedOrder.shippingAddress : 'Chưa cập nhật'}" /></strong>
                        </div>
                    </div>
                </div>

                <c:if test="${selectedOrder.paymentMethod == 'BANK_TRANSFER' and selectedOrder.paymentStatus == 'UNPAID' and selectedOrder.status != 'CANCELLED'}">
                    <c:set var="safeTransferAmount" value="${not empty selectedOrder.finalAmount ? selectedOrder.finalAmount : 0}" />
                    <fmt:formatNumber var="rawTransferAmount" value="${safeTransferAmount}" groupingUsed="false" maxFractionDigits="0" />
                    <div class="order-surface-card transfer-card" aria-labelledby="orderTransferHeading">
                        <div class="transfer-grid">
                            <div class="transfer-qr-col">
                                <div class="transfer-qr-frame">
                                    <img src="<c:out value='${paymentQrUrl}' />"
                                         alt="Mã QR MB Bank thanh toán đơn hàng #<c:out value='${selectedOrder.orderId}' />"
                                         class="transfer-qr-img">
                                </div>
                                <p class="transfer-qr-caption">Mở app ngân hàng bất kỳ để quét mã</p>
                            </div>

                            <div class="transfer-detail-col">
                                <span class="transfer-pill">Chuyển khoản nhanh 24/7</span>
                                <h3 id="orderTransferHeading" class="transfer-title">Hướng dẫn chuyển khoản ngân hàng</h3>

                                <div class="transfer-rows">
                                    <div class="transfer-row">
                                        <span class="transfer-row-label">Ngân hàng</span>
                                        <strong class="transfer-row-value">MB Bank (Ngân hàng Quân đội)</strong>
                                    </div>

                                    <div class="transfer-row">
                                        <span class="transfer-row-label">Số tài khoản</span>
                                        <div class="transfer-row-action">
                                            <code class="transfer-mono">0865368918</code>
                                            <button type="button"
                                                    class="btn-copy-inline js-copy-transfer"
                                                    data-copy-text="0865368918"
                                                    data-status-target="orderCopyStatus"
                                                    aria-label="Sao chép số tài khoản 0865368918">
                                                <svg class="copy-icon" viewBox="0 0 24 24" aria-hidden="true">
                                                    <rect x="9" y="9" width="13" height="13" rx="2"></rect>
                                                    <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>
                                                </svg>
                                                <span class="js-copy-label">Sao chép</span>
                                            </button>
                                        </div>
                                    </div>

                                    <div class="transfer-row">
                                        <span class="transfer-row-label">Chủ tài khoản</span>
                                        <strong class="transfer-row-value">HA HUY HOANG</strong>
                                    </div>

                                    <div class="transfer-row">
                                        <span class="transfer-row-label">Số tiền cần chuyển</span>
                                        <div class="transfer-row-action">
                                            <span class="transfer-amount-highlight">
                                                <fmt:formatNumber value="${safeTransferAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </span>
                                            <button type="button"
                                                    class="btn-copy-inline js-copy-transfer"
                                                    data-copy-text="<c:out value='${rawTransferAmount}' />"
                                                    data-status-target="orderCopyStatus"
                                                    aria-label="Sao chép số tiền cần chuyển">
                                                <svg class="copy-icon" viewBox="0 0 24 24" aria-hidden="true">
                                                    <rect x="9" y="9" width="13" height="13" rx="2"></rect>
                                                    <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>
                                                </svg>
                                                <span class="js-copy-label">Sao chép</span>
                                            </button>
                                        </div>
                                    </div>

                                    <div class="transfer-row transfer-row-code">
                                        <span class="transfer-row-label">Nội dung chuyển khoản</span>
                                        <div class="transfer-code-highlight">
                                            <code class="transfer-mono transfer-mono-accent">CORETECH-<c:out value="${selectedOrder.orderId}" /></code>
                                            <button type="button"
                                                    class="btn-copy-inline btn-copy-primary js-copy-transfer"
                                                    data-copy-text="CORETECH-<c:out value='${selectedOrder.orderId}' />"
                                                    data-status-target="orderCopyStatus"
                                                    aria-label="Sao chép nội dung chuyển khoản CORETECH-<c:out value='${selectedOrder.orderId}' />">
                                                <svg class="copy-icon" viewBox="0 0 24 24" aria-hidden="true">
                                                    <rect x="9" y="9" width="13" height="13" rx="2"></rect>
                                                    <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>
                                                </svg>
                                                <span class="js-copy-label">Sao chép</span>
                                            </button>
                                        </div>
                                    </div>
                                </div>

                                <div class="transfer-info-callout">
                                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                        <circle cx="12" cy="12" r="10"></circle>
                                        <line x1="12" y1="16" x2="12" y2="12"></line>
                                        <line x1="12" y1="8" x2="12.01" y2="8"></line>
                                    </svg>
                                    <span>Sau khi chuyển khoản thành công, nhân viên CoreTech sẽ đối chiếu giao dịch và cập nhật trạng thái đơn sang <strong>Đã thanh toán</strong>.</span>
                                </div>
                                <p id="orderCopyStatus" class="sr-only" role="status" aria-live="polite"></p>
                            </div>
                        </div>
                    </div>
                </c:if>

                <div class="order-surface-card order-items-card">
                    <h3 class="order-section-heading">Sản phẩm trong đơn (<c:out value="${selectedOrder.totalQuantity}" />)</h3>
                    <div class="table-responsive">
                        <table class="confirm-table order-items-table">
                            <thead>
                                <tr>
                                    <th scope="col">Sản phẩm</th>
                                    <th scope="col" class="text-center">SL</th>
                                    <th scope="col" class="text-right">Đơn giá</th>
                                    <th scope="col" class="text-right">Thành tiền</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty selectedOrder.items}">
                                        <tr>
                                            <td colspan="4" class="text-center order-items-empty">
                                                Chưa có dữ liệu sản phẩm cho đơn hàng này.
                                            </td>
                                        </tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="item" items="${selectedOrder.items}">
                                            <c:url var="itemProductUrl" value="/product-detail">
                                                <c:param name="id" value="${item.productId}" />
                                            </c:url>
                                            <c:set var="itemImgSrc" value="${defaultProductImg}" />
                                            <c:if test="${not empty item.productImageUrl}">
                                                <c:set var="itemImgLower" value="${fn:toLowerCase(item.productImageUrl)}" />
                                                <c:choose>
                                                    <c:when test="${fn:startsWith(itemImgLower, 'https://') or fn:startsWith(itemImgLower, 'http://')}">
                                                        <c:set var="itemImgSrc" value="${item.productImageUrl}" />
                                                    </c:when>
                                                    <c:when test="${fn:startsWith(item.productImageUrl, '/assets/')}">
                                                        <c:url var="itemImgSrc" value="${item.productImageUrl}" />
                                                    </c:when>
                                                </c:choose>
                                            </c:if>
                                            <c:set var="safeProductName" value="${not empty item.productName ? item.productName : 'Sản phẩm'}" />
                                            <tr>
                                                <td>
                                                    <div class="order-item-product">
                                                        <a href="<c:out value='${itemProductUrl}' />" class="order-item-thumb-wrap" aria-label="Xem sản phẩm <c:out value='${safeProductName}' />">
                                                            <img src="<c:out value='${itemImgSrc}' />"
                                                                 alt="<c:out value='${safeProductName}' />"
                                                                 class="order-item-thumb-img"
                                                                 referrerpolicy="no-referrer"
                                                                 loading="lazy"
                                                                 data-fallback-src="<c:out value='${defaultProductImg}' />">
                                                        </a>
                                                        <div class="order-item-info">
                                                            <div class="confirm-prod-name">
                                                                <a href="<c:out value='${itemProductUrl}' />" class="order-product-link">
                                                                    <c:out value="${safeProductName}" />
                                                                </a>
                                                            </div>
                                                            <c:if test="${not empty item.categoryName}">
                                                                <div class="confirm-prod-cat"><c:out value="${item.categoryName}" /></div>
                                                            </c:if>
                                                            <c:if test="${selectedOrder.status == 'COMPLETED'}">
                                                                <c:url var="itemWarrantyUrl" value="/warranty-requests">
                                                                    <c:param name="orderId" value="${selectedOrder.orderId}" />
                                                                    <c:param name="productId" value="${item.productId}" />
                                                                </c:url>
                                                                <div class="order-item-warranty-action">
                                                                    <a href="<c:out value='${itemWarrantyUrl}' />" class="btn-link-warranty">
                                                                        Bảo hành / Đổi trả
                                                                    </a>
                                                                </div>
                                                            </c:if>
                                                        </div>
                                                    </div>
                                                </td>
                                                <td class="text-center num-cell">
                                                    <c:out value="${item.quantity}" />
                                                </td>
                                                <td class="text-right num-cell">
                                                    <fmt:formatNumber value="${not empty item.unitPrice ? item.unitPrice : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                </td>
                                                <td class="text-right num-cell confirm-line-total">
                                                    <fmt:formatNumber value="${not empty item.lineTotal ? item.lineTotal : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>

                    <div class="order-totals-wrap">
                        <div class="order-totals-box">
                            <div class="order-totals-row">
                                <span>Tạm tính</span>
                                <span class="num-cell">
                                    <fmt:formatNumber value="${not empty selectedOrder.totalAmount ? selectedOrder.totalAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                </span>
                            </div>
                            <c:if test="${selectedOrder.hasDiscount}">
                                <div class="order-totals-row order-totals-discount">
                                    <span>
                                        Giảm giá
                                        <c:if test="${not empty selectedOrder.promoCode}">
                                            (<c:out value="${selectedOrder.promoCode}" />)
                                        </c:if>
                                    </span>
                                    <span class="num-cell discount-amount-cell">
                                        -<fmt:formatNumber value="${not empty selectedOrder.discountAmount ? selectedOrder.discountAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </span>
                                </div>
                            </c:if>
                            <div class="order-totals-row order-totals-grand">
                                <span>Tổng thanh toán</span>
                                <span class="confirm-grand-total">
                                    <fmt:formatNumber value="${not empty selectedOrder.finalAmount ? selectedOrder.finalAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                </span>
                            </div>
                        </div>
                    </div>

                    <c:choose>
                        <c:when test="${selectedOrder.cancellableByCustomer}">
                            <div class="order-detail-footer">
                                <p class="order-cancel-hint">
                                    Đơn hàng đang ở trạng thái chờ xử lý — bạn có thể tự hủy và hệ thống sẽ hoàn lại tồn kho ngay lập tức.
                                </p>
                                <form method="post"
                                      action="${pageContext.request.contextPath}/orders"
                                      class="inline-form js-cancel-order-form"
                                      data-order-id="<c:out value='${selectedOrder.orderId}' />">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                    <input type="hidden" name="action" value="cancel">
                                    <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                    <button type="submit" class="btn btn-danger-outline">
                                        Hủy đơn hàng
                                    </button>
                                </form>
                            </div>
                        </c:when>
                        <c:when test="${selectedOrder.paid and (selectedOrder.status == 'PENDING' or selectedOrder.status == 'PENDING_APPROVAL')}">
                            <div class="order-detail-footer">
                                <p class="order-cancel-hint">
                                    Đơn hàng đã được thanh toán. Nếu cần hủy đơn và hỗ trợ hoàn tiền, vui lòng liên hệ nhân viên bán hàng CoreTech.
                                </p>
                            </div>
                        </c:when>
                    </c:choose>
                </div>
            </section>
        </c:if>

        <c:choose>
            <c:when test="${empty orders}">
                <section class="empty-card" aria-labelledby="emptyOrdersTitle">
                    <span class="empty-icon-wrap" aria-hidden="true">
                        <svg class="ui-icon" viewBox="0 0 24 24">
                            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                            <polyline points="14 2 14 8 20 8"></polyline>
                            <line x1="16" y1="13" x2="8" y2="13"></line>
                            <line x1="16" y1="17" x2="8" y2="17"></line>
                        </svg>
                    </span>
                    <h2 id="emptyOrdersTitle">Bạn chưa có đơn hàng nào</h2>
                    <p>Hãy chọn những thiết bị công nghệ ưng ý và đặt đơn đầu tiên tại CoreTech.</p>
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
                <section class="order-surface-card orders-list-surface" aria-labelledby="orderListHeading">
                    <h2 id="orderListHeading" class="order-section-heading">Lịch sử đơn hàng</h2>
                    <div class="table-responsive">
                        <table class="orders-table">
                            <thead>
                                <tr>
                                    <th scope="col">Mã đơn</th>
                                    <th scope="col">Ngày đặt</th>
                                    <th scope="col" class="text-center">SL</th>
                                    <th scope="col" class="text-right">Tổng tiền</th>
                                    <th scope="col">Thanh toán</th>
                                    <th scope="col">Trạng thái</th>
                                    <th scope="col" class="text-right">Thao tác</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="ord" items="${orders}">
                                    <c:url var="detailUrl" value="/orders">
                                        <c:param name="id" value="${ord.orderId}" />
                                    </c:url>
                                    <tr class="${not empty selectedOrder and selectedOrder.orderId == ord.orderId ? 'is-selected' : ''}">
                                        <td>
                                            <div class="order-id-cell">
                                                <strong class="order-id-text">#<c:out value="${ord.orderId}" /></strong>
                                                <c:if test="${not empty ord.promoId}">
                                                    <span class="badge badge-promo">
                                                        <c:choose>
                                                            <c:when test="${not empty ord.promoCode}">
                                                                <c:out value="${ord.promoCode}" />
                                                            </c:when>
                                                            <c:otherwise>KM #<c:out value="${ord.promoId}" /></c:otherwise>
                                                        </c:choose>
                                                    </span>
                                                </c:if>
                                            </div>
                                        </td>
                                        <td class="num-cell">
                                            <c:out value="${not empty orderDates[ord.orderId] ? orderDates[ord.orderId] : '—'}" />
                                        </td>
                                        <td class="text-center num-cell">
                                            <c:out value="${ord.totalQuantity}" />
                                        </td>
                                        <td class="text-right num-cell order-total-cell">
                                            <div>
                                                <fmt:formatNumber value="${not empty ord.finalAmount ? ord.finalAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </div>
                                            <c:if test="${ord.hasDiscount}">
                                                <div class="order-subtotal-strike">
                                                    <fmt:formatNumber value="${not empty ord.totalAmount ? ord.totalAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                </div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <div class="payment-badge-stack">
                                                <c:choose>
                                                    <c:when test="${ord.paymentMethod == 'BANK_TRANSFER'}">
                                                        <span class="badge badge-pay-method-bank">Chuyển khoản</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="badge badge-pay-method-cod">COD</span>
                                                    </c:otherwise>
                                                </c:choose>
                                                <c:choose>
                                                    <c:when test="${ord.paymentStatus == 'PAID'}">
                                                        <span class="badge badge-with-dot badge-pay-paid"><span class="badge-dot" aria-hidden="true"></span>Đã thanh toán</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="badge badge-with-dot badge-pay-unpaid"><span class="badge-dot" aria-hidden="true"></span>Chưa thanh toán</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${ord.status == 'PENDING'}">
                                                    <span class="badge badge-with-dot badge-order-pending"><span class="badge-dot" aria-hidden="true"></span>Chờ xác nhận</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'PENDING_APPROVAL'}">
                                                    <span class="badge badge-with-dot badge-order-approval"><span class="badge-dot" aria-hidden="true"></span>Chờ duyệt đơn lớn</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CONFIRMED'}">
                                                    <span class="badge badge-with-dot badge-order-confirmed"><span class="badge-dot" aria-hidden="true"></span>Đã xác nhận</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'SHIPPING'}">
                                                    <span class="badge badge-with-dot badge-order-shipping"><span class="badge-dot" aria-hidden="true"></span>Đang giao</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'COMPLETED'}">
                                                    <span class="badge badge-with-dot badge-order-completed"><span class="badge-dot" aria-hidden="true"></span>Hoàn tất</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CANCELLED'}">
                                                    <span class="badge badge-with-dot badge-order-cancelled"><span class="badge-dot" aria-hidden="true"></span>Đã hủy</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge badge-category"><c:out value="${ord.status}" /></span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-right">
                                            <div class="order-row-actions">
                                                <a href="<c:out value='${detailUrl}' />" class="btn btn-sm btn-secondary">
                                                    Chi tiết
                                                </a>
                                                <c:if test="${ord.cancellableByCustomer}">
                                                    <form method="post"
                                                          action="${pageContext.request.contextPath}/orders"
                                                          class="inline-form js-cancel-order-form"
                                                          data-order-id="<c:out value='${ord.orderId}' />">
                                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                        <input type="hidden" name="action" value="cancel">
                                                        <input type="hidden" name="orderId" value="<c:out value='${ord.orderId}' />">
                                                        <button type="submit" class="btn btn-sm btn-danger-outline">
                                                            Hủy đơn
                                                        </button>
                                                    </form>
                                                </c:if>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </section>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<script src="${pageContext.request.contextPath}/assets/js/payment.js?v=2" defer></script>
<jsp:include page="_footer.jsp" />
</body>
</html>
