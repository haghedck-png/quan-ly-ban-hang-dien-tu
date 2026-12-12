<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Quản lý &amp; Xử lý đơn hàng</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=4">
</head>
<body>
<div class="admin-layout">
    <c:choose>
        <c:when test="${isAdmin}">
            <jsp:include page="../admin/_sidebar.jsp">
                <jsp:param name="activeMenu" value="sales_orders" />
            </jsp:include>
        </c:when>
        <c:otherwise>
            <a href="#main-content" class="skip-link">Chuyển đến nội dung chính</a>
            <aside class="admin-sidebar" aria-label="Điều hướng nhân viên bán hàng CoreTech">
                <div class="sidebar-top">
                    <a href="${pageContext.request.contextPath}/staff/dashboard" class="sidebar-brand">
                        <span class="brand-mark" aria-hidden="true">CT</span>
                        <span class="brand-text">
                            <span class="brand-name">CORETECH</span>
                            <span class="brand-sub">Khu vực bán hàng</span>
                        </span>
                    </a>
                    <button type="button"
                            id="staffSidebarToggle"
                            class="sidebar-toggle"
                            aria-expanded="false"
                            aria-controls="staffSidebarContent"
                            aria-label="Mở hoặc đóng menu điều hướng">
                        <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                            <line x1="4" y1="6" x2="20" y2="6"></line>
                            <line x1="4" y1="12" x2="20" y2="12"></line>
                            <line x1="4" y1="18" x2="20" y2="18"></line>
                        </svg>
                    </button>
                </div>

                <div id="staffSidebarContent" class="sidebar-collapsible">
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

                    <nav class="sidebar-nav" aria-label="Menu nhân viên bán hàng">
                        <div class="nav-section-label">Nghiệp vụ bán hàng</div>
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
                        <a href="${pageContext.request.contextPath}/staff/sales/orders"
                           class="nav-item active"
                           aria-current="page">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                    <line x1="16" y1="13" x2="8" y2="13"></line>
                                    <line x1="16" y1="17" x2="8" y2="17"></line>
                                </svg>
                                <span>Quản lý đơn hàng</span>
                            </span>
                        </a>
                        <a href="${pageContext.request.contextPath}/staff/returns" class="nav-item">
                            <span class="nav-item-label">
                                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <polyline points="1 4 1 10 7 10"></polyline>
                                    <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                                </svg>
                                <span>Đổi trả &amp; Khiếu nại</span>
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
                <h1 class="page-title">Quản lý &amp; Xử lý đơn hàng</h1>
                <p class="page-subtitle">
                    Theo dõi, lọc và cập nhật tiến độ đơn hàng theo quy trình chuẩn.
                    Đơn hàng lớn (&ge; 50.000.000 ₫) yêu cầu <strong>Quản trị viên (ADMIN)</strong> phê duyệt.
                </p>
            </div>
        </header>

        <!-- Thanh tóm tắt nhanh (bấm để lọc trực tiếp) -->
        <c:url var="urlAllOrders" value="/staff/sales/orders" />
        <c:url var="urlPendingApproval" value="/staff/sales/orders">
            <c:param name="status" value="PENDING_APPROVAL" />
        </c:url>
        <c:url var="urlPending" value="/staff/sales/orders">
            <c:param name="status" value="PENDING" />
        </c:url>
        <c:url var="urlShipping" value="/staff/sales/orders">
            <c:param name="status" value="SHIPPING" />
        </c:url>

        <section class="stats-strip stats-strip-4" aria-label="Thống kê nhanh đơn hàng">
            <a href="<c:out value='${urlAllOrders}' />"
               class="stat-card stat-card-link ${empty filterStatus ? 'is-active' : ''}">
                <span class="stat-label">Tổng số đơn hàng</span>
                <span class="stat-value"><c:out value="${not empty statusCounts['ALL'] ? statusCounts['ALL'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlPendingApproval}' />"
               class="stat-card stat-card-link stat-card-approval ${filterStatus == 'PENDING_APPROVAL' ? 'is-active' : ''}">
                <span class="stat-label">Chờ duyệt đơn lớn (&ge; 50tr)</span>
                <span class="stat-value stat-value-approval">
                    <c:out value="${not empty statusCounts['PENDING_APPROVAL'] ? statusCounts['PENDING_APPROVAL'] : 0}" />
                </span>
            </a>
            <a href="<c:out value='${urlPending}' />"
               class="stat-card stat-card-link ${filterStatus == 'PENDING' ? 'is-active' : ''}">
                <span class="stat-label">Chờ xử lý (PENDING)</span>
                <span class="stat-value stat-value-warning">
                    <c:out value="${not empty statusCounts['PENDING'] ? statusCounts['PENDING'] : 0}" />
                </span>
            </a>
            <a href="<c:out value='${urlShipping}' />"
               class="stat-card stat-card-link ${filterStatus == 'SHIPPING' ? 'is-active' : ''}">
                <span class="stat-label">Đang giao hàng</span>
                <span class="stat-value accent">
                    <c:out value="${not empty statusCounts['SHIPPING'] ? statusCounts['SHIPPING'] : 0}" />
                </span>
            </a>
        </section>

        <!-- Thông báo thành công (PRG) -->
        <c:if test="${param.message == 'approved' or param.message == 'updated' or param.message == 'cancelled' or param.message == 'payment_confirmed'}">
            <div class="alert alert-success" role="status" aria-live="polite">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span>
                    <c:choose>
                        <c:when test="${param.message == 'approved'}">Đã phê duyệt đơn hàng lớn và chuyển sang trạng thái Đã xác nhận (CONFIRMED).</c:when>
                        <c:when test="${param.message == 'updated'}">Đã cập nhật trạng thái đơn hàng thành công.</c:when>
                        <c:when test="${param.message == 'payment_confirmed'}">Đã xác nhận thanh toán thành công (PAID) cho đơn hàng.</c:when>
                        <c:when test="${param.message == 'cancelled'}">Đã hủy đơn hàng và hoàn lại tồn kho sản phẩm thành công.</c:when>
                    </c:choose>
                </span>
            </div>
        </c:if>

        <!-- Thông báo lỗi -->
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
            <c:when test="${param.error == 'forbidden_approval'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Chỉ Quản trị viên (ADMIN) mới có quyền phê duyệt hoặc hủy đơn hàng lớn đang chờ duyệt.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'invalid_order' or param.error == 'invalid_status' or param.error == 'invalid_action'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Yêu cầu xử lý đơn hàng không hợp lệ, vui lòng kiểm tra lại.</span>
                </div>
            </c:when>
            <c:when test="${param.error == 'system_error'}">
                <div class="alert alert-error" role="alert">
                    <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="10"></circle>
                        <line x1="12" y1="8" x2="12" y2="12"></line>
                        <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                    <span>Hệ thống đang bận hoặc có lỗi dữ liệu khi cập nhật đơn hàng, vui lòng thử lại sau.</span>
                </div>
            </c:when>
        </c:choose>

        <!-- Khối Chi tiết đơn hàng đang chọn -->
        <c:if test="${not empty selectedOrder}">
            <section class="card order-detail-panel" aria-labelledby="staffOrderDetailTitle">
                <div class="card-header">
                    <div class="order-detail-head-left">
                        <h2 id="staffOrderDetailTitle" class="card-title">
                            Chi tiết đơn hàng #<c:out value="${selectedOrder.orderId}" />
                        </h2>
                        <c:choose>
                            <c:when test="${selectedOrder.status == 'PENDING_APPROVAL'}">
                                <span class="status-badge order-st-approval">Chờ duyệt đơn lớn</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'PENDING'}">
                                <span class="status-badge order-st-pending">Chờ xử lý</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CONFIRMED'}">
                                <span class="status-badge order-st-confirmed">Đã xác nhận</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'SHIPPING'}">
                                <span class="status-badge order-st-shipping">Đang giao hàng</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'COMPLETED'}">
                                <span class="status-badge order-st-completed">Hoàn thành</span>
                            </c:when>
                            <c:when test="${selectedOrder.status == 'CANCELLED'}">
                                <span class="status-badge order-st-cancelled">Đã hủy</span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge-parent"><c:out value="${selectedOrder.status}" /></span>
                            </c:otherwise>
                        </c:choose>
                        <c:choose>
                            <c:when test="${selectedOrder.paymentStatus == 'PAID'}">
                                <span class="status-badge pay-st-paid">Đã thanh toán</span>
                            </c:when>
                            <c:otherwise>
                                <span class="status-badge pay-st-unpaid">Chưa thanh toán</span>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${not empty selectedOrder.promoId}">
                            <span class="badge-root">
                                KM:
                                <c:choose>
                                    <c:when test="${not empty selectedOrder.promoCode}">
                                        <c:out value="${selectedOrder.promoCode}" />
                                    </c:when>
                                    <c:otherwise>#<c:out value="${selectedOrder.promoId}" /></c:otherwise>
                                </c:choose>
                            </span>
                        </c:if>
                    </div>
                    <c:url var="closeDetailUrl" value="/staff/sales/orders">
                        <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                        <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                        <c:if test="${not empty filterPaymentMethod}"><c:param name="paymentMethod" value="${filterPaymentMethod}" /></c:if>
                        <c:if test="${not empty filterPaymentStatus}"><c:param name="paymentStatus" value="${filterPaymentStatus}" /></c:if>
                        <c:if test="${currentPage > 1}"><c:param name="page" value="${currentPage}" /></c:if>
                    </c:url>
                    <a href="<c:out value='${closeDetailUrl}' />" class="btn btn-sm btn-secondary">
                        Đóng chi tiết
                    </a>
                </div>

                <div class="card-body">
                    <div class="order-meta-grid">
                        <div class="order-meta-box">
                            <span class="order-meta-label">Khách hàng</span>
                            <strong class="order-meta-val">
                                <c:out value="${selectedOrder.customerName}" />
                                (@<c:out value="${selectedOrder.customerUsername}" />)
                            </strong>
                            <c:if test="${not empty selectedOrder.customerPhone}">
                                <span class="user-meta-sub">SĐT: <c:out value="${selectedOrder.customerPhone}" /></span>
                            </c:if>
                        </div>
                        <div class="order-meta-box">
                            <span class="order-meta-label">Ngày đặt &amp; Kênh</span>
                            <strong class="order-meta-val">
                                <c:out value="${selectedOrderDate}" /> &middot; <c:out value="${selectedOrder.orderChannel}" />
                            </strong>
                            <span class="user-meta-sub">
                                Nhân viên xử lý:
                                <c:choose>
                                    <c:when test="${not empty selectedOrder.staffName}">
                                        <c:out value="${selectedOrder.staffName}" />
                                    </c:when>
                                    <c:otherwise>Chưa phân công</c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <div class="order-meta-box">
                            <span class="order-meta-label">Phương thức &amp; Trạng thái thanh toán</span>
                            <div class="pay-meta-row">
                                <c:choose>
                                    <c:when test="${selectedOrder.paymentMethod == 'BANK_TRANSFER'}">
                                        <span class="status-badge pay-method-bank">Chuyển khoản (QR)</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="status-badge pay-method-cod">COD</span>
                                    </c:otherwise>
                                </c:choose>
                                <c:choose>
                                    <c:when test="${selectedOrder.paymentStatus == 'PAID'}">
                                        <span class="status-badge pay-st-paid">Đã thanh toán (PAID)</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="status-badge pay-st-unpaid">Chưa thanh toán (UNPAID)</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <c:if test="${selectedOrder.paymentMethod == 'BANK_TRANSFER'}">
                                <span class="user-meta-sub">Nội dung đối chiếu: <strong>CORETECH-<c:out value="${selectedOrder.orderId}" /></strong></span>
                            </c:if>
                        </div>
                        <div class="order-meta-box">
                            <span class="order-meta-label">Địa chỉ giao hàng</span>
                            <strong class="order-meta-val"><c:out value="${selectedOrder.shippingAddress}" /></strong>
                        </div>
                    </div>

                    <div class="table-wrap order-items-wrap">
                        <table class="admin-table">
                            <thead>
                            <tr>
                                <th scope="col">Sản phẩm</th>
                                <th scope="col">Danh mục</th>
                                <th scope="col" class="col-num">SL</th>
                                <th scope="col">Đơn giá</th>
                                <th scope="col" class="col-actions">Thành tiền</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="item" items="${selectedOrder.items}">
                                <tr>
                                    <td class="product-name"><c:out value="${item.productName}" /></td>
                                    <td>
                                        <span class="badge-parent"><c:out value="${item.categoryName}" /></span>
                                    </td>
                                    <td class="col-num"><c:out value="${item.quantity}" /></td>
                                    <td class="price-cell">
                                        <fmt:formatNumber value="${item.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                    <td class="col-actions price-cell">
                                        <fmt:formatNumber value="${item.lineTotal}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                            <tfoot>
                            <c:if test="${selectedOrder.hasDiscount}">
                                <tr>
                                    <th scope="row" colspan="4" class="col-actions">Tạm tính</th>
                                    <td class="col-actions price-cell">
                                        <fmt:formatNumber value="${selectedOrder.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                                <tr>
                                    <th scope="row" colspan="4" class="col-actions">
                                        Giảm giá (<c:out value="${selectedOrder.promoCode}" />)
                                    </th>
                                    <td class="col-actions price-cell order-discount-text">
                                        -<fmt:formatNumber value="${selectedOrder.discountAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </td>
                                </tr>
                            </c:if>
                            <tr>
                                <th scope="row" colspan="4" class="col-actions">Tổng thanh toán</th>
                                <td class="col-actions order-grand-total">
                                    <fmt:formatNumber value="${selectedOrder.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                </td>
                            </tr>
                            </tfoot>
                        </table>
                    </div>

                    <!-- Khối Xác nhận thanh toán (hiển thị khi đơn UNPAID và chưa bị hủy) -->
                    <c:if test="${selectedOrder.paymentConfirmable}">
                        <fmt:formatNumber var="formattedConfirmAmount" value="${selectedOrder.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" />
                        <div class="payment-confirm-bar">
                            <div class="payment-confirm-info">
                                <strong class="payment-confirm-title">Xác nhận thanh toán cho đơn #<c:out value="${selectedOrder.orderId}" /></strong>
                                <span class="user-meta-sub">
                                    <c:choose>
                                        <c:when test="${selectedOrder.bankTransfer}">
                                            Đơn chuyển khoản (nội dung <strong>CORETECH-<c:out value="${selectedOrder.orderId}" /></strong>) cần xác nhận đã nhận tiền trước khi hoàn thành đơn.
                                        </c:when>
                                        <c:otherwise>
                                            Bạn có thể xác nhận đã thu tiền COD ngay hoặc hệ thống sẽ tự đánh dấu PAID khi hoàn thành đơn.
                                        </c:otherwise>
                                    </c:choose>
                                </span>
                            </div>
                            <form class="inline-form js-confirm-payment-form"
                                  method="post"
                                  action="${pageContext.request.contextPath}/staff/sales/orders"
                                  data-order-id="<c:out value='${selectedOrder.orderId}' />"
                                  data-order-amount="<c:out value='${formattedConfirmAmount}' /> ₫">
                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                <input type="hidden" name="action" value="confirm_payment">
                                <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                <button type="submit" class="btn btn-confirm-pay">
                                    Xác nhận đã thanh toán
                                </button>
                            </form>
                        </div>
                    </c:if>

                    <!-- Thanh thao tác theo đúng Vai trò + Trạng thái hiện tại -->
                    <div class="order-action-bar">
                        <c:choose>
                            <c:when test="${selectedOrder.status == 'PENDING_APPROVAL'}">
                                <c:choose>
                                    <c:when test="${isAdmin}">
                                        <div class="approval-notice-box">
                                            Đơn hàng lớn (&ge; 50.000.000 ₫). Bạn đang đăng nhập với quyền <strong>ADMIN</strong> — hãy phê duyệt hoặc từ chối đơn này.
                                        </div>
                                        <div class="action-group">
                                            <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/sales/orders">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                <input type="hidden" name="action" value="approve">
                                                <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                                <button type="submit" class="btn btn-primary">
                                                    Phê duyệt đơn lớn (Xác nhận)
                                                </button>
                                            </form>
                                            <form class="inline-form js-cancel-order-form"
                                                  method="post"
                                                  action="${pageContext.request.contextPath}/staff/sales/orders"
                                                  data-order-id="<c:out value='${selectedOrder.orderId}' />">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                <input type="hidden" name="action" value="cancel">
                                                <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                                <button type="submit" class="btn btn-danger">
                                                    Từ chối &amp; Hủy đơn
                                                </button>
                                            </form>
                                        </div>
                                    </c:when>
                                    <c:otherwise>
                                        <div class="approval-notice-box">
                                            <strong>Chờ Quản trị viên duyệt:</strong> Đơn hàng lớn (&ge; 50.000.000 ₫) chỉ có tài khoản <strong>ADMIN</strong> mới được phê duyệt hoặc hủy.
                                        </div>
                                    </c:otherwise>
                                </c:choose>
                            </c:when>

                            <c:when test="${selectedOrder.status == 'PENDING'}">
                                <span class="user-meta-sub">Chuyển đơn hàng sang bước tiếp theo hoặc hủy đơn (tự hoàn tồn kho):</span>
                                <div class="action-group">
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/sales/orders">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="advance">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="nextStatus" value="CONFIRMED">
                                        <button type="submit" class="btn btn-primary">Xác nhận đơn (CONFIRMED)</button>
                                    </form>
                                    <form class="inline-form js-cancel-order-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/sales/orders"
                                          data-order-id="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="cancel">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <button type="submit" class="btn btn-danger">Hủy đơn</button>
                                    </form>
                                </div>
                            </c:when>

                            <c:when test="${selectedOrder.status == 'CONFIRMED'}">
                                <span class="user-meta-sub">Đơn hàng đã xác nhận — sẵn sàng bàn giao vận chuyển:</span>
                                <div class="action-group">
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/sales/orders">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="advance">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="nextStatus" value="SHIPPING">
                                        <button type="submit" class="btn btn-primary">Bắt đầu giao hàng (SHIPPING)</button>
                                    </form>
                                    <form class="inline-form js-cancel-order-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/sales/orders"
                                          data-order-id="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="cancel">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <button type="submit" class="btn btn-danger">Hủy đơn</button>
                                    </form>
                                </div>
                            </c:when>

                            <c:when test="${selectedOrder.status == 'SHIPPING'}">
                                <span class="user-meta-sub">Đơn hàng đang được giao tới khách hàng:</span>
                                <div class="action-group">
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/sales/orders">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="advance">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="nextStatus" value="COMPLETED">
                                        <button type="submit" class="btn btn-primary">Xác nhận hoàn thành (COMPLETED)</button>
                                    </form>
                                    <form class="inline-form js-cancel-order-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/sales/orders"
                                          data-order-id="<c:out value='${selectedOrder.orderId}' />">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="cancel">
                                        <input type="hidden" name="orderId" value="<c:out value='${selectedOrder.orderId}' />">
                                        <button type="submit" class="btn btn-danger">Hủy đơn (Giao thất bại)</button>
                                    </form>
                                </div>
                            </c:when>

                            <c:otherwise>
                                <span class="user-meta-sub">
                                    Đơn hàng đã ở trạng thái kết thúc — không thể thay đổi trạng thái.
                                </span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </section>
        </c:if>

        <!-- Thanh lọc & tìm kiếm (GET) -->
        <section class="card filter-card" aria-label="Bộ lọc đơn hàng">
            <div class="card-body">
                <form class="sales-filter-form sales-filter-form-payment" method="get" action="${pageContext.request.contextPath}/staff/sales/orders">
                    <div class="filter-field">
                        <label for="filter_keyword" class="form-label">Tìm theo mã đơn, khách hàng hoặc địa chỉ</label>
                        <input type="text"
                               id="filter_keyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Ví dụ: #6, khach01, Nguyễn Văn An, Quận 1..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-field">
                        <label for="filter_status" class="form-label">Trạng thái đơn</label>
                        <select id="filter_status" name="status" class="form-control">
                            <option value="">-- Tất cả --</option>
                            <option value="PENDING_APPROVAL" <c:if test="${filterStatus == 'PENDING_APPROVAL'}">selected</c:if>>Chờ duyệt đơn lớn</option>
                            <option value="PENDING" <c:if test="${filterStatus == 'PENDING'}">selected</c:if>>Chờ xử lý</option>
                            <option value="CONFIRMED" <c:if test="${filterStatus == 'CONFIRMED'}">selected</c:if>>Đã xác nhận</option>
                            <option value="SHIPPING" <c:if test="${filterStatus == 'SHIPPING'}">selected</c:if>>Đang giao hàng</option>
                            <option value="COMPLETED" <c:if test="${filterStatus == 'COMPLETED'}">selected</c:if>>Hoàn thành</option>
                            <option value="CANCELLED" <c:if test="${filterStatus == 'CANCELLED'}">selected</c:if>>Đã hủy</option>
                        </select>
                    </div>

                    <div class="filter-field">
                        <label for="filter_payment_method" class="form-label">Phương thức TT</label>
                        <select id="filter_payment_method" name="paymentMethod" class="form-control">
                            <option value="">-- Tất cả --</option>
                            <option value="COD" <c:if test="${filterPaymentMethod == 'COD'}">selected</c:if>>COD</option>
                            <option value="BANK_TRANSFER" <c:if test="${filterPaymentMethod == 'BANK_TRANSFER'}">selected</c:if>>Chuyển khoản</option>
                        </select>
                    </div>

                    <div class="filter-field">
                        <label for="filter_payment_status" class="form-label">Thanh toán</label>
                        <select id="filter_payment_status" name="paymentStatus" class="form-control">
                            <option value="">-- Tất cả --</option>
                            <option value="UNPAID" <c:if test="${filterPaymentStatus == 'UNPAID'}">selected</c:if>>Chưa thanh toán</option>
                            <option value="PAID" <c:if test="${filterPaymentStatus == 'PAID'}">selected</c:if>>Đã thanh toán</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/staff/sales/orders" class="btn btn-secondary">Xóa lọc</a>
                    </div>
                </form>
            </div>
        </section>

        <!-- Bảng danh sách đơn hàng + phân trang -->
        <section class="card" aria-labelledby="salesOrderListTitle">
            <div class="card-header">
                <h2 id="salesOrderListTitle" class="card-title">Danh sách đơn hàng</h2>
                <span class="badge-parent">
                    Tìm thấy: <c:out value="${totalItems}" /> đơn hàng
                </span>
            </div>

            <div class="table-wrap">
                <table class="admin-table">
                    <caption class="sr-only">Danh sách đơn hàng hệ thống CoreTech kèm khách hàng, ngày đặt, tổng tiền và trạng thái</caption>
                    <thead>
                    <tr>
                        <th scope="col">Mã đơn</th>
                        <th scope="col">Khách hàng</th>
                        <th scope="col">Ngày đặt</th>
                        <th scope="col" class="col-num">SL</th>
                        <th scope="col">Tổng tiền</th>
                        <th scope="col">Thanh toán</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col" class="col-actions">Thao tác</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty orders}">
                            <tr>
                                <td colspan="8" class="empty-state">
                                    Không tìm thấy đơn hàng nào khớp với bộ lọc hiện tại.
                                </td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="ord" items="${orders}">
                                <c:url var="detailUrl" value="/staff/sales/orders">
                                    <c:param name="id" value="${ord.orderId}" />
                                    <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                    <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                    <c:if test="${not empty filterPaymentMethod}"><c:param name="paymentMethod" value="${filterPaymentMethod}" /></c:if>
                                    <c:if test="${not empty filterPaymentStatus}"><c:param name="paymentStatus" value="${filterPaymentStatus}" /></c:if>
                                    <c:if test="${currentPage > 1}"><c:param name="page" value="${currentPage}" /></c:if>
                                </c:url>
                                <tr class="${ord.status == 'PENDING_APPROVAL' ? 'approval-highlight-row' : ''} ${not empty selectedOrder and selectedOrder.orderId == ord.orderId ? 'is-editing' : ''}">
                                    <td class="col-id">
                                        <strong>#<c:out value="${ord.orderId}" /></strong>
                                        <div class="user-meta-sub"><c:out value="${ord.orderChannel}" /></div>
                                    </td>
                                    <td class="product-cell">
                                        <div class="product-name"><c:out value="${ord.customerName}" /></div>
                                        <div class="user-meta-sub">@<c:out value="${ord.customerUsername}" /></div>
                                    </td>
                                    <td class="col-id"><c:out value="${orderDates[ord.orderId]}" /></td>
                                    <td class="col-num">
                                        <span class="count-pill has-items"><c:out value="${ord.totalQuantity}" /></span>
                                    </td>
                                    <td class="price-cell order-money-emerald">
                                        <div>
                                            <fmt:formatNumber value="${ord.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </div>
                                        <c:if test="${ord.hasDiscount}">
                                            <div class="order-subtotal-strike-dark">
                                                <fmt:formatNumber value="${ord.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                &middot; <c:out value="${ord.promoCode}" />
                                            </div>
                                        </c:if>
                                    </td>
                                    <td>
                                        <div class="status-stack">
                                            <c:choose>
                                                <c:when test="${ord.paymentMethod == 'BANK_TRANSFER'}">
                                                    <span class="status-badge pay-method-bank">Chuyển khoản</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge pay-method-cod">COD</span>
                                                </c:otherwise>
                                            </c:choose>
                                            <c:choose>
                                                <c:when test="${ord.paymentStatus == 'PAID'}">
                                                    <span class="status-badge pay-st-paid">Đã thanh toán</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge pay-st-unpaid">Chưa thanh toán</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </td>
                                    <td>
                                        <div class="status-stack">
                                            <c:choose>
                                                <c:when test="${ord.status == 'PENDING_APPROVAL'}">
                                                    <span class="status-badge order-st-approval">Chờ duyệt đơn lớn</span>
                                                    <c:if test="${not isAdmin}">
                                                        <span class="user-meta-sub">Chờ Quản trị viên duyệt</span>
                                                    </c:if>
                                                </c:when>
                                                <c:when test="${ord.status == 'PENDING'}">
                                                    <span class="status-badge order-st-pending">Chờ xử lý</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CONFIRMED'}">
                                                    <span class="status-badge order-st-confirmed">Đã xác nhận</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'SHIPPING'}">
                                                    <span class="status-badge order-st-shipping">Đang giao hàng</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'COMPLETED'}">
                                                    <span class="status-badge order-st-completed">Hoàn thành</span>
                                                </c:when>
                                                <c:when test="${ord.status == 'CANCELLED'}">
                                                    <span class="status-badge order-st-cancelled">Đã hủy</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge-parent"><c:out value="${ord.status}" /></span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </td>
                                    <td class="col-actions">
                                        <div class="action-group">
                                            <a href="<c:out value='${detailUrl}' />"
                                               class="btn btn-sm btn-edit"
                                               aria-label="Xem và xử lý đơn hàng #<c:out value='${ord.orderId}' />">
                                                Chi tiết
                                            </a>
                                            <c:if test="${ord.status == 'PENDING_APPROVAL' and isAdmin}">
                                                <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/sales/orders">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="approve">
                                                    <input type="hidden" name="orderId" value="<c:out value='${ord.orderId}' />">
                                                    <button type="submit" class="btn btn-sm btn-toggle-on">
                                                        Duyệt đơn
                                                    </button>
                                                </form>
                                            </c:if>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>

            <!-- Phân trang giữ nguyên bộ lọc -->
            <c:if test="${totalPages > 1}">
                <nav class="pagination-bar" aria-label="Phân trang danh sách đơn hàng">
                    <div class="pagination-info">
                        Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                        (Tổng <c:out value="${totalItems}" /> đơn hàng)
                    </div>
                    <ul class="pagination-list">
                        <li>
                            <c:choose>
                                <c:when test="${currentPage > 1}">
                                    <c:url var="prevUrl" value="/staff/sales/orders">
                                        <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                        <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                        <c:if test="${not empty filterPaymentMethod}"><c:param name="paymentMethod" value="${filterPaymentMethod}" /></c:if>
                                        <c:if test="${not empty filterPaymentStatus}"><c:param name="paymentStatus" value="${filterPaymentStatus}" /></c:if>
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
                                        <c:url var="pageUrl" value="/staff/sales/orders">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                            <c:if test="${not empty filterPaymentMethod}"><c:param name="paymentMethod" value="${filterPaymentMethod}" /></c:if>
                                            <c:if test="${not empty filterPaymentStatus}"><c:param name="paymentStatus" value="${filterPaymentStatus}" /></c:if>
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
                                    <c:url var="nextUrl" value="/staff/sales/orders">
                                        <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                        <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                        <c:if test="${not empty filterPaymentMethod}"><c:param name="paymentMethod" value="${filterPaymentMethod}" /></c:if>
                                        <c:if test="${not empty filterPaymentStatus}"><c:param name="paymentStatus" value="${filterPaymentStatus}" /></c:if>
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
        </section>
    </main>
</div>

<script>
    (function () {
        var toggleBtn = document.getElementById('staffSidebarToggle');
        var sidebarContent = document.getElementById('staffSidebarContent');
        if (toggleBtn && sidebarContent) {
            toggleBtn.addEventListener('click', function () {
                var isOpen = sidebarContent.classList.toggle('is-open');
                toggleBtn.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
            });
        }

        var serverErrorAlert = document.getElementById('serverErrorAlert');
        if (serverErrorAlert) {
            serverErrorAlert.focus();
        }

        var cancelForms = document.querySelectorAll('.js-cancel-order-form');
        for (var i = 0; i < cancelForms.length; i++) {
            cancelForms[i].addEventListener('submit', function (event) {
                var ordId = this.getAttribute('data-order-id') || '';
                if (!window.confirm('Bạn có chắc chắn muốn hủy đơn hàng #' + ordId + '? Tồn kho sản phẩm sẽ được hoàn lại tự động.')) {
                    event.preventDefault();
                }
            });
        }
    })();
</script>
<script src="${pageContext.request.contextPath}/assets/js/payment.js?v=2" defer></script>
</body>
</html>
