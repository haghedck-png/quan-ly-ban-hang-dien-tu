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
    <title>Đơn hàng của tôi - CoreTech</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="orders" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container">
        <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
            <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span aria-current="page">Đơn hàng của tôi</span>
        </nav>

        <div class="page-head-row">
            <div>
                <h1 class="catalog-heading">Đơn hàng của tôi</h1>
                <p class="catalog-count">
                    Theo dõi trạng thái, xem chi tiết và quản lý đơn hàng của tài khoản
                    <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${fn:length(orders)}" /> đơn hàng).
                </p>
            </div>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">
                Tiếp tục mua sắm
            </a>
        </div>

        <!-- Thông báo thành công sau khi hủy đơn -->
        <c:if test="${param.message == 'cancelled'}">
            <div class="alert alert-success" role="status">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span>Đã hủy đơn hàng và hoàn lại số lượng tồn kho thành công.</span>
            </div>
        </c:if>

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

        <!-- Khối Chi tiết đơn hàng đang chọn -->
        <c:if test="${not empty selectedOrder}">
            <section class="order-detail-card" aria-labelledby="selectedOrderTitle">
                <div class="order-detail-head">
                    <div class="order-detail-title-group">
                        <h2 id="selectedOrderTitle" class="order-detail-title">
                            Chi tiết đơn hàng #<c:out value="${selectedOrder.orderId}" />
                        </h2>
                        <c:choose>
                            <c:when test="${selectedOrder.status == 'PENDING'}">
                                <span class="badge badge-order-pending">Chờ xử lý</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'PENDING_APPROVAL'}">
                                <span class="badge badge-order-approval">Chờ duyệt đơn lớn</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CONFIRMED'}">
                                <span class="badge badge-order-confirmed">Đã xác nhận</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'SHIPPING'}">
                                <span class="badge badge-order-shipping">Đang giao hàng</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'COMPLETED'}">
                                <span class="badge badge-order-completed">Hoàn thành</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CANCELLED'}">
                                <span class="badge badge-order-cancelled">Đã hủy</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge badge-category"><c:out value="${selectedOrder.status}" /></span>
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
                    <a href="${pageContext.request.contextPath}/orders" class="btn btn-sm btn-secondary">
                        Đóng chi tiết
                    </a>
                </div>

                <div class="confirm-meta-grid">
                    <div class="confirm-meta-item">
                        <span class="confirm-meta-label">Ngày đặt hàng</span>
                        <strong class="confirm-meta-value"><c:out value="${selectedOrderDate}" /></strong>
                    </div>
                    <div class="confirm-meta-item">
                        <span class="confirm-meta-label">Kênh mua hàng</span>
                        <strong class="confirm-meta-value"><c:out value="${selectedOrder.orderChannel}" /></strong>
                    </div>
                    <div class="confirm-meta-item confirm-meta-full">
                        <span class="confirm-meta-label">Địa chỉ giao hàng</span>
                        <strong class="confirm-meta-value"><c:out value="${selectedOrder.shippingAddress}" /></strong>
                    </div>
                </div>

                <div class="table-responsive">
                    <table class="confirm-table">
                        <thead>
                            <tr>
                                <th scope="col">Sản phẩm</th>
                                <th scope="col" class="text-right">Đơn giá</th>
                                <th scope="col" class="text-center">SL</th>
                                <th scope="col" class="text-right">Thành tiền</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="item" items="${selectedOrder.items}">
                                <tr>
                                    <td>
                                        <c:url var="itemProductUrl" value="/product-detail">
                                            <c:param name="id" value="${item.productId}" />
                                        </c:url>
                                        <div class="confirm-prod-name">
                                            <a href="<c:out value='${itemProductUrl}' />" class="order-product-link">
                                                <c:out value="${item.productName}" />
                                            </a>
                                        </div>
                                        <c:if test="${not empty item.categoryName}">
                                            <div class="confirm-prod-cat"><c:out value="${item.categoryName}" /></div>
                                        </c:if>
                                    </td>
                                    <td class="text-right num-cell">
                                        <fmt:formatNumber value="${item.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                    <td class="text-center num-cell">
                                        <c:out value="${item.quantity}" />
                                    </td>
                                    <td class="text-right num-cell confirm-line-total">
                                        <fmt:formatNumber value="${item.lineTotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                        <tfoot>
                            <c:if test="${selectedOrder.hasDiscount}">
                                <tr>
                                    <th scope="row" colspan="3" class="text-right">Tạm tính</th>
                                    <td class="text-right num-cell">
                                        <fmt:formatNumber value="${selectedOrder.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                                <tr class="discount-summary-row">
                                    <th scope="row" colspan="3" class="text-right">
                                        Giảm giá (<c:out value="${selectedOrder.promoCode}" />)
                                    </th>
                                    <td class="text-right num-cell discount-amount-cell">
                                        -<fmt:formatNumber value="${selectedOrder.discountAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                            </c:if>
                            <tr>
                                <th scope="row" colspan="3" class="text-right">Tổng thanh toán</th>
                                <td class="text-right confirm-grand-total">
                                    <fmt:formatNumber value="${selectedOrder.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                </td>
                            </tr>
                        </tfoot>
                    </table>
                </div>

                <c:if test="${selectedOrder.cancellableByCustomer}">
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
                </c:if>
            </section>
        </c:if>

        <!-- Danh sách lịch sử đơn hàng -->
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
                <section class="orders-list-card" aria-labelledby="orderListHeading">
                    <h2 id="orderListHeading" class="summary-title">Lịch sử đơn hàng</h2>
                    <div class="table-responsive">
                        <table class="orders-table">
                            <thead>
                                <tr>
                                    <th scope="col">Mã đơn</th>
                                    <th scope="col">Ngày đặt</th>
                                    <th scope="col" class="text-center">Số SP</th>
                                    <th scope="col" class="text-right">Tổng tiền</th>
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
                                            <c:out value="${orderDates[ord.orderId]}" />
                                        </td>
                                        <td class="text-center num-cell">
                                            <c:out value="${ord.totalQuantity}" />
                                        </td>
                                        <td class="text-right num-cell order-total-cell">
                                            <div>
                                                <fmt:formatNumber value="${ord.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </div>
                                            <c:if test="${ord.hasDiscount}">
                                                <div class="order-subtotal-strike">
                                                    <fmt:formatNumber value="${ord.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                </div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${ord.status == 'PENDING'}">
                                                    <span class="badge badge-order-pending">Chờ xử lý</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'PENDING_APPROVAL'}">
                                                    <span class="badge badge-order-approval">Chờ duyệt đơn lớn</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CONFIRMED'}">
                                                    <span class="badge badge-order-confirmed">Đã xác nhận</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'SHIPPING'}">
                                                    <span class="badge badge-order-shipping">Đang giao hàng</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'COMPLETED'}">
                                                    <span class="badge badge-order-completed">Hoàn thành</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CANCELLED'}">
                                                    <span class="badge badge-order-cancelled">Đã hủy</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge badge-category"><c:out value="${ord.status}" /></span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-right">
                                            <div class="order-row-actions">
                                                <a href="<c:out value='${detailUrl}' />" class="btn btn-sm btn-secondary">
                                                    Xem chi tiết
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

<script>
    (function () {
        var forms = document.querySelectorAll('.js-cancel-order-form');
        for (var i = 0; i < forms.length; i++) {
            forms[i].addEventListener('submit', function (event) {
                var orderId = this.getAttribute('data-order-id') || '';
                var ok = window.confirm('Bạn có chắc chắn muốn hủy đơn hàng #' + orderId + '? Tồn kho sản phẩm sẽ được hoàn lại.');
                if (!ok) {
                    event.preventDefault();
                }
            });
        }
    })();
</script>

<jsp:include page="_footer.jsp" />
</body>
</html>
