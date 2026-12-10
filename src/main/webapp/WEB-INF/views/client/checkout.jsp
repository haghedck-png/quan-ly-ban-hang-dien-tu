<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>
        <c:choose>
            <c:when test="${not empty orderConfirmed}">Đặt hàng thành công - CoreTech</c:when>
            <c:otherwise>Đặt hàng &amp; Thanh toán - CoreTech</c:otherwise>
        </c:choose>
    </title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="cart" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container">
        <c:choose>
            <c:when test="${not empty orderConfirmed}">
                <!-- Màn hình Xác nhận đặt hàng thành công -->
                <section class="confirm-card" aria-labelledby="confirmOrderTitle">
                    <div class="confirm-header">
                        <span class="confirm-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                        </span>
                        <h1 id="confirmOrderTitle" class="confirm-title">Đặt hàng thành công!</h1>
                        <p class="confirm-subtitle">
                            Cảm ơn <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>.
                            Đơn hàng của bạn đã được ghi nhận trên hệ thống CoreTech.
                        </p>
                    </div>

                    <div class="confirm-meta-grid">
                        <div class="confirm-meta-item">
                            <span class="confirm-meta-label">Mã đơn hàng</span>
                            <strong class="confirm-meta-value">#<c:out value="${orderConfirmed.orderId}" /></strong>
                        </div>
                        <div class="confirm-meta-item">
                            <span class="confirm-meta-label">Trạng thái</span>
                            <div>
                                <c:choose>
                                    <c:when test="${orderConfirmed.status == 'PENDING_APPROVAL'}">
                                        <span class="badge badge-status-approval">Chờ duyệt đơn lớn</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-status-pending">Chờ xử lý</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </div>
                        <div class="confirm-meta-item">
                            <span class="confirm-meta-label">Kênh đặt hàng</span>
                            <strong class="confirm-meta-value"><c:out value="${orderConfirmed.orderChannel}" /></strong>
                        </div>
                        <div class="confirm-meta-item">
                            <span class="confirm-meta-label">Thời gian tạo</span>
                            <strong class="confirm-meta-value"><c:out value="${orderCreatedDateFormatted}" /></strong>
                        </div>
                        <div class="confirm-meta-item confirm-meta-full">
                            <span class="confirm-meta-label">Địa chỉ giao hàng</span>
                            <strong class="confirm-meta-value"><c:out value="${orderConfirmed.shippingAddress}" /></strong>
                        </div>
                    </div>

                    <div class="confirm-items-section">
                        <h2 class="summary-title">Chi tiết sản phẩm đã đặt</h2>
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
                                    <c:forEach var="od" items="${orderConfirmed.items}">
                                        <tr>
                                            <td>
                                                <div class="confirm-prod-name"><c:out value="${od.productName}" /></div>
                                                <c:if test="${not empty od.categoryName}">
                                                    <div class="confirm-prod-cat"><c:out value="${od.categoryName}" /></div>
                                                </c:if>
                                            </td>
                                            <td class="text-right num-cell">
                                                <fmt:formatNumber value="${od.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </td>
                                            <td class="text-center num-cell">
                                                <c:out value="${od.quantity}" />
                                            </td>
                                            <td class="text-right num-cell confirm-line-total">
                                                <fmt:formatNumber value="${od.lineTotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </tbody>
                                <tfoot>
                                    <c:if test="${orderConfirmed.hasDiscount}">
                                        <tr>
                                            <th scope="row" colspan="3" class="text-right">Tạm tính</th>
                                            <td class="text-right num-cell">
                                                <fmt:formatNumber value="${orderConfirmed.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </td>
                                        </tr>
                                        <tr class="discount-summary-row">
                                            <th scope="row" colspan="3" class="text-right">
                                                Giảm giá (<c:out value="${orderConfirmed.promoCode}" />)
                                            </th>
                                            <td class="text-right num-cell discount-amount-cell">
                                                -<fmt:formatNumber value="${orderConfirmed.discountAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </td>
                                        </tr>
                                    </c:if>
                                    <tr>
                                        <th scope="row" colspan="3" class="text-right">Tổng thanh toán</th>
                                        <td class="text-right confirm-grand-total">
                                            <fmt:formatNumber value="${orderConfirmed.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                    </tr>
                                </tfoot>
                            </table>
                        </div>
                    </div>

                    <c:url var="orderDetailUrl" value="/orders">
                        <c:param name="id" value="${orderConfirmed.orderId}" />
                    </c:url>
                    <div class="confirm-actions">
                        <a href="<c:out value='${orderDetailUrl}' />" class="btn btn-lg btn-primary">
                            Xem chi tiết đơn hàng
                        </a>
                        <a href="${pageContext.request.contextPath}/orders" class="btn btn-lg btn-outline-accent">
                            Đơn hàng của tôi
                        </a>
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-lg btn-secondary">
                            Tiếp tục mua sắm
                        </a>
                    </div>
                </section>
            </c:when>
            <c:otherwise>
                <!-- Màn hình Đặt hàng -->
                <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
                    <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
                    <span class="breadcrumb-sep" aria-hidden="true">/</span>
                    <a href="${pageContext.request.contextPath}/cart">Giỏ hàng</a>
                    <span class="breadcrumb-sep" aria-hidden="true">/</span>
                    <span aria-current="page">Đặt hàng</span>
                </nav>

                <div class="page-head-row">
                    <div>
                        <h1 class="catalog-heading">Xác nhận đặt hàng</h1>
                        <p class="catalog-count">Kiểm tra thông tin giao hàng và đơn giá thực tế trước khi chốt đơn.</p>
                    </div>
                </div>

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

                <div class="checkout-layout">
                    <!-- Cột trái: Thông tin người đặt & Địa chỉ giao hàng -->
                    <section class="checkout-form-card" aria-labelledby="shippingSectionTitle">
                        <h2 id="shippingSectionTitle" class="summary-title">Thông tin người nhận &amp; Giao hàng</h2>

                        <div class="customer-info-grid">
                            <div class="customer-info-item">
                                <span class="confirm-meta-label">Họ và tên</span>
                                <strong class="confirm-meta-value">
                                    <c:out value="${sessionScope.currentUser.fullname}" />
                                </strong>
                            </div>
                            <div class="customer-info-item">
                                <span class="confirm-meta-label">Số điện thoại</span>
                                <strong class="confirm-meta-value">
                                    <c:choose>
                                        <c:when test="${not empty sessionScope.currentUser.phone}">
                                            <c:out value="${sessionScope.currentUser.phone}" />
                                        </c:when>
                                        <c:otherwise>Chưa cập nhật</c:otherwise>
                                    </c:choose>
                                </strong>
                            </div>
                            <div class="customer-info-item customer-info-full">
                                <span class="confirm-meta-label">Email tài khoản</span>
                                <strong class="confirm-meta-value">
                                    <c:choose>
                                        <c:when test="${not empty sessionScope.currentUser.email}">
                                            <c:out value="${sessionScope.currentUser.email}" />
                                        </c:when>
                                        <c:otherwise>Chưa cập nhật</c:otherwise>
                                    </c:choose>
                                </strong>
                            </div>
                        </div>

                        <form id="checkoutForm" method="post" action="${pageContext.request.contextPath}/checkout" novalidate>
                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                            <div class="filter-group">
                                <label for="shippingAddress" class="filter-label">
                                    Địa chỉ giao hàng <span class="required-mark" aria-hidden="true">*</span>
                                </label>
                                <textarea id="shippingAddress"
                                          name="shippingAddress"
                                          class="form-control checkout-textarea"
                                          rows="3"
                                          minlength="5"
                                          maxlength="255"
                                          required
                                          aria-describedby="shippingAddressHint shippingAddressError"
                                          placeholder="Ví dụ: 12 Nguyễn Huệ, Phường Bến Nghé, Quận 1, TP.HCM"><c:out value="${shippingAddress}" /></textarea>
                                <p id="shippingAddressHint" class="field-hint">
                                    Nhập địa chỉ chi tiết từ 5 đến 255 ký tự (số nhà, đường, quận/huyện, tỉnh/thành phố).
                                </p>
                                <p id="shippingAddressError" class="field-error" role="alert" aria-live="polite"></p>
                            </div>

                            <!-- Khung nhập & áp dụng mã giảm giá / voucher -->
                            <div class="promo-checkout-box">
                                <label for="promoCode" class="filter-label">
                                    Mã giảm giá / Voucher <span class="field-optional">(không bắt buộc)</span>
                                </label>
                                <div class="promo-input-row">
                                    <input id="promoCode"
                                           type="text"
                                           name="promoCode"
                                           class="form-control promo-code-input"
                                           maxlength="30"
                                           placeholder="Nhập mã ưu đãi (VD: WELCOME10, GIAM500K)"
                                           value="<c:out value='${promoCode}' />">
                                    <button type="submit"
                                            id="btnApplyPromo"
                                            name="action"
                                            value="apply_promo"
                                            formnovalidate
                                            class="btn btn-outline-accent promo-action-btn">
                                        Áp dụng
                                    </button>
                                    <c:if test="${not empty appliedPromo or not empty promoCode}">
                                        <button type="submit"
                                                name="action"
                                                value="remove_promo"
                                                formnovalidate
                                                class="btn btn-secondary promo-action-btn">
                                            Bỏ mã
                                        </button>
                                    </c:if>
                                </div>

                                <c:if test="${not empty promoSuccess}">
                                    <p class="promo-feedback promo-feedback-success" role="status">
                                        <c:out value="${promoSuccess}" />
                                    </p>
                                </c:if>
                                <c:if test="${not empty promoError}">
                                    <p class="promo-feedback promo-feedback-error" role="alert">
                                        <c:out value="${promoError}" />
                                    </p>
                                </c:if>

                                <c:if test="${not empty activePromotions}">
                                    <div class="promo-chips-wrap">
                                        <span class="promo-chips-label">Mã đang hoạt động:</span>
                                        <div class="promo-chips-list">
                                            <c:forEach var="ap" items="${activePromotions}">
                                                <button type="button"
                                                        class="promo-chip js-promo-chip ${not empty appliedPromo and appliedPromo.code == ap.code ? 'is-selected' : ''}"
                                                        data-code="<c:out value='${ap.code}' />">
                                                    <strong><c:out value="${ap.code}" /></strong>
                                                    <span>
                                                        <c:choose>
                                                            <c:when test="${ap.discountType == 'PERCENT'}">
                                                                -<fmt:formatNumber value="${ap.discountValue}" type="number" maxFractionDigits="0" />%
                                                            </c:when>
                                                            <c:otherwise>
                                                                -<fmt:formatNumber value="${ap.discountValue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </span>
                                                </button>
                                            </c:forEach>
                                        </div>
                                    </div>
                                </c:if>
                            </div>

                            <div class="checkout-method-box">
                                <strong>Hình thức đặt hàng:</strong> Đặt hàng trực tuyến (ONLINE) &middot; Thanh toán khi nhận hàng (COD).
                            </div>

                            <div class="checkout-submit-row">
                                <button type="submit"
                                        name="action"
                                        value="place_order"
                                        class="btn btn-lg btn-primary"
                                        <c:if test="${empty cartItems}">disabled</c:if>>
                                    Xác nhận đặt hàng
                                </button>
                                <a href="${pageContext.request.contextPath}/cart" class="btn btn-lg btn-secondary">
                                    Quay lại giỏ hàng
                                </a>
                            </div>
                        </form>
                    </section>

                    <!-- Cột phải: Tóm tắt đơn hàng không cho sửa giá -->
                    <aside class="order-summary-card" aria-labelledby="checkoutSummaryTitle">
                        <h2 id="checkoutSummaryTitle" class="summary-title">Đơn hàng của bạn (<c:out value="${cartTotalItems}" />)</h2>

                        <ul class="summary-items-list">
                            <c:forEach var="item" items="${cartItems}">
                                <li class="summary-item">
                                    <div class="summary-item-left">
                                        <span class="summary-item-name"><c:out value="${item.product.productName}" /></span>
                                        <span class="summary-item-qty">
                                            SL: <c:out value="${item.quantity}" /> &times;
                                            <fmt:formatNumber value="${item.product.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </span>
                                    </div>
                                    <strong class="summary-item-total">
                                        <fmt:formatNumber value="${item.lineTotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </strong>
                                </li>
                            </c:forEach>
                        </ul>

                        <div class="summary-divider"></div>

                        <div class="summary-row">
                            <span>Tạm tính</span>
                            <span class="num-cell">
                                <fmt:formatNumber value="${cartSubtotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </span>
                        </div>
                        <c:if test="${not empty appliedPromo and discountAmount > 0}">
                            <div class="summary-row summary-discount-row">
                                <span>Giảm giá (<strong><c:out value="${appliedPromo.code}" /></strong>)</span>
                                <span class="summary-discount-val">
                                    -<fmt:formatNumber value="${discountAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                </span>
                            </div>
                        </c:if>
                        <div class="summary-row">
                            <span>Phí vận chuyển</span>
                            <span class="summary-free">Miễn phí</span>
                        </div>
                        <div class="summary-total">
                            <span>Tổng thanh toán</span>
                            <span class="summary-total-price">
                                <fmt:formatNumber value="${not empty cartFinalTotal ? cartFinalTotal : cartSubtotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </span>
                        </div>

                        <c:if test="${requiresApproval}">
                            <div class="summary-approval-note" role="status">
                                Đơn hàng từ <strong>50.000.000 ₫</strong> trở lên sẽ ở trạng thái
                                <strong>Chờ duyệt đơn lớn (PENDING_APPROVAL)</strong>.
                            </div>
                        </c:if>

                        <p class="summary-footnote">
                            Đơn giá và tồn kho được kiểm tra nguyên tử trực tiếp từ CSDL tại thời điểm bấm xác nhận.
                        </p>
                    </aside>
                </div>

                <script>
                    (function () {
                        var form = document.getElementById('checkoutForm');
                        var addressInput = document.getElementById('shippingAddress');
                        var errorBox = document.getElementById('shippingAddressError');
                        if (!form || !addressInput || !errorBox) {
                            return;
                        }

                        function validateAddress() {
                            var val = addressInput.value.trim();
                            var msg = '';
                            if (val.length === 0) {
                                msg = 'Vui lòng nhập địa chỉ giao hàng.';
                            } else if (val.length < 5) {
                                msg = 'Địa chỉ giao hàng phải có ít nhất 5 ký tự.';
                            } else if (val.length > 255) {
                                msg = 'Địa chỉ giao hàng không được vượt quá 255 ký tự.';
                            }
                            errorBox.textContent = msg;
                            if (msg) {
                                addressInput.setAttribute('aria-invalid', 'true');
                                addressInput.classList.add('is-invalid');
                                return false;
                            }
                            addressInput.removeAttribute('aria-invalid');
                            addressInput.classList.remove('is-invalid');
                            return true;
                        }

                        addressInput.addEventListener('input', function () {
                            if (errorBox.textContent) {
                                validateAddress();
                            }
                        });

                        form.addEventListener('submit', function (event) {
                            var submitter = event.submitter;
                            if (submitter && (submitter.value === 'apply_promo' || submitter.value === 'remove_promo')) {
                                return;
                            }
                            if (!validateAddress()) {
                                event.preventDefault();
                                addressInput.focus();
                            }
                        });

                        var promoInput = document.getElementById('promoCode');
                        var applyBtn = document.getElementById('btnApplyPromo');
                        if (promoInput) {
                            promoInput.addEventListener('input', function () {
                                promoInput.value = promoInput.value.toUpperCase();
                            });
                        }
                        var chips = document.querySelectorAll('.js-promo-chip');
                        chips.forEach(function (chip) {
                            chip.addEventListener('click', function () {
                                if (!promoInput || !applyBtn) {
                                    return;
                                }
                                promoInput.value = chip.getAttribute('data-code') || '';
                                applyBtn.click();
                            });
                        });
                    })();
                </script>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
