<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<c:set var="userRole" value="${sessionScope.currentUser.roleName}" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Bảng điều khiển Nhân viên</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=7">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="staff_dashboard" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Tổng quan công việc Nhân viên</h1>
                <p class="page-subtitle">
                    Xin chào <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${userRole}" />). Theo dõi nhanh các đầu việc cần xử lý trong ca làm việc.
                </p>
            </div>
        </header>

        <c:if test="${not empty dashboardError}">
            <div class="alert alert-error" role="alert">
                <span><c:out value="${dashboardError}" /></span>
            </div>
        </c:if>

        <%-- ==================== ROLE: SALES ==================== --%>
        <c:if test="${userRole == 'SALES'}">
            <c:url var="urlSalesPending" value="/staff/sales/orders"><c:param name="status" value="PENDING" /></c:url>
            <c:url var="urlSalesReconcile" value="/staff/sales/orders">
                <c:param name="paymentMethod" value="BANK_TRANSFER" />
                <c:param name="paymentStatus" value="UNPAID" />
            </c:url>
            <c:url var="urlSalesCompleted" value="/staff/sales/orders"><c:param name="status" value="COMPLETED" /></c:url>
            <c:url var="urlSalesConsultPending" value="/staff/consultations"><c:param name="status" value="PENDING" /></c:url>
            <c:url var="urlSalesConsultAll" value="/staff/consultations" />
            <c:url var="urlSalesReturns" value="/staff/returns" />
            <c:url var="urlSalesOrders" value="/staff/sales/orders" />
            <c:url var="urlSalesCatalog" value="/staff/catalog"><c:param name="tab" value="products" /></c:url>
            <c:url var="urlSalesPromos" value="/staff/catalog"><c:param name="tab" value="promotions" /></c:url>

            <section class="staff-kpi-grid" aria-label="Chỉ số công việc nhân viên bán hàng">
                <a href="<c:out value='${urlSalesPending}' />" class="staff-kpi-card kpi-amber">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đơn chờ xác nhận</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <circle cx="12" cy="12" r="10"></circle>
                                <polyline points="12 6 12 12 16 14"></polyline>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty salesPendingCount ? salesPendingCount : 0}" /></div>
                    <div class="staff-kpi-sub">Trạng thái PENDING &rarr; mở lọc ngay</div>
                </a>

                <a href="<c:out value='${urlSalesReconcile}' />" class="staff-kpi-card kpi-info">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Chờ đối soát thanh toán</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <rect x="2" y="5" width="20" height="14" rx="2"></rect>
                                <line x1="2" y1="10" x2="22" y2="10"></line>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty salesBankUnpaidCount ? salesBankUnpaidCount : 0}" /></div>
                    <div class="staff-kpi-sub">Chuyển khoản chưa xác nhận (chưa hủy)</div>
                </a>

                <a href="<c:out value='${urlSalesReturns}' />" class="staff-kpi-card kpi-danger">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đổi trả cơ bản đang mở</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <polyline points="1 4 1 10 7 10"></polyline>
                                <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty salesOpenReturnBasicCount ? salesOpenReturnBasicCount : 0}" /></div>
                    <div class="staff-kpi-sub">Phiếu RETURN_BASIC chưa đóng</div>
                </a>

                <a href="<c:out value='${urlSalesConsultPending}' />" class="staff-kpi-card kpi-emerald">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Phiếu tư vấn PC chờ</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty salesPendingConsultationsCount ? salesPendingConsultationsCount : 0}" /></div>
                    <div class="staff-kpi-sub">Trạng thái PENDING &middot; Hoàn tất tháng: <c:out value="${not empty salesCompletedMonthCount ? salesCompletedMonthCount : 0}" /> đơn</div>
                </a>
            </section>

            <div class="staff-section-head">
                <h2 class="staff-section-title">Lối tắt nghiệp vụ</h2>
            </div>
            <section class="staff-actions-grid" aria-label="Lối tắt nghiệp vụ bán hàng">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                    <line x1="16" y1="13" x2="8" y2="13"></line>
                                    <line x1="16" y1="17" x2="8" y2="17"></line>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${salesPendingCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${salesPendingCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Quản lý đơn hàng</h2>
                        <p>Xác nhận đơn thường, chuyển giao hàng, hoàn tất hoặc hủy đơn kèm hoàn kho (đơn từ 50 triệu chờ Admin duyệt).</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlSalesOrders}' />" class="btn btn-primary">Mở đơn hàng</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <rect x="2" y="5" width="20" height="14" rx="2"></rect>
                                    <line x1="2" y1="10" x2="22" y2="10"></line>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${salesBankUnpaidCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${salesBankUnpaidCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Chờ đối soát thanh toán</h2>
                        <p>Đối chiếu giao dịch chuyển khoản ngân hàng chưa thanh toán và xác nhận đã nhận tiền để hoàn tất đơn.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlSalesReconcile}' />" class="btn btn-primary">Đối soát ngay</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <polyline points="1 4 1 10 7 10"></polyline>
                                    <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${salesOpenReturnBasicCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${salesOpenReturnBasicCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Đổi trả &amp; Khiếu nại</h2>
                        <p>Tiếp nhận phiếu đổi trả cơ bản (RETURN_BASIC) từ đơn đã hoàn tất và chuyển cấp Admin nếu phát sinh phức tạp.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlSalesReturns}' />" class="btn btn-primary">Mở đổi trả</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${salesPendingConsultationsCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${salesPendingConsultationsCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Tư vấn cấu hình PC</h2>
                        <p>Tiếp nhận yêu cầu nhu cầu và ngân sách của khách hàng, chọn nhanh linh kiện kho để gửi cấu hình đề xuất.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlSalesConsultAll}' />" class="btn btn-primary">Mở tư vấn PC</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                            </span>
                            <span class="badge-work badge-work-lookup">Tra cứu nội bộ</span>
                        </div>
                        <h2>Tra cứu SP &amp; Voucher</h2>
                        <p>Xem nhanh thông số kỹ thuật, giá bán, số lượng tồn kho và các mã voucher đang có hiệu lực để tư vấn khách.</p>
                    </div>
                    <div class="action-group">
                        <a href="<c:out value='${urlSalesCatalog}' />" class="btn btn-secondary">Sản phẩm</a>
                        <a href="<c:out value='${urlSalesPromos}' />" class="btn btn-secondary">Voucher</a>
                    </div>
                </article>
            </section>

            <section class="card" aria-labelledby="salesUrgentTitle">
                <div class="card-header">
                    <h2 id="salesUrgentTitle" class="card-title">Việc cần xử lý ngay</h2>
                    <a href="<c:out value='${urlSalesOrders}' />" class="btn btn-sm btn-secondary">Xem tất cả đơn</a>
                </div>
                <c:choose>
                    <c:when test="${empty urgentSalesOrders}">
                        <div class="staff-empty-done">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                            <span>Tuyệt vời! Hiện không có đơn hàng chờ xác nhận hoặc chờ đối soát thanh toán.</span>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="table-wrap">
                            <table class="admin-table">
                                <thead>
                                <tr>
                                    <th scope="col">Mã đơn</th>
                                    <th scope="col">Khách hàng</th>
                                    <th scope="col" class="num-cell">Tổng thanh toán</th>
                                    <th scope="col">Thanh toán</th>
                                    <th scope="col">Trạng thái đơn</th>
                                    <th scope="col" class="col-actions">Thao tác</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="ord" items="${urgentSalesOrders}">
                                    <c:url var="orderDetailUrl" value="/staff/sales/orders">
                                        <c:param name="id" value="${ord.orderId}" />
                                    </c:url>
                                    <tr>
                                        <td class="col-id">
                                            <strong>#<c:out value="${ord.orderId}" /></strong>
                                            <div class="user-meta-sub"><c:out value="${urgentOrderDates[ord.orderId]}" /></div>
                                        </td>
                                        <td>
                                            <div class="product-name"><c:out value="${ord.customerName}" /></div>
                                            <c:if test="${not empty ord.customerPhone}">
                                                <div class="user-meta-sub"><c:out value="${ord.customerPhone}" /></div>
                                            </c:if>
                                        </td>
                                        <td class="num-cell">
                                            <fmt:formatNumber value="${ord.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${ord.paymentMethod == 'BANK_TRANSFER'}">
                                                    <span class="type-badge type-warranty">Chuyển khoản</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge-parent">COD</span>
                                                </c:otherwise>
                                            </c:choose>
                                            <c:choose>
                                                <c:when test="${ord.paymentStatus == 'PAID'}">
                                                    <span class="status-badge status-available">Đã thanh toán</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge wr-st-received">Chưa thanh toán</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <span class="badge-parent"><c:out value="${ord.status}" /></span>
                                        </td>
                                        <td class="col-actions">
                                            <a href="<c:out value='${orderDetailUrl}' />" class="btn btn-sm btn-primary">Xử lý</a>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <%-- ==================== ROLE: WAREHOUSE ==================== --%>
        <c:if test="${userRole == 'WAREHOUSE'}">
            <c:url var="urlWhAll" value="/staff/warehouse" />
            <c:url var="urlWhOut" value="/staff/warehouse"><c:param name="stockFilter" value="out" /></c:url>
            <c:url var="urlWhLow" value="/staff/warehouse"><c:param name="stockFilter" value="low" /></c:url>
            <c:url var="urlWhSuppliers" value="/staff/catalog"><c:param name="tab" value="suppliers" /></c:url>

            <section class="staff-kpi-grid" aria-label="Chỉ số công việc nhân viên kho">
                <a href="<c:out value='${urlWhOut}' />" class="staff-kpi-card kpi-danger">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Sản phẩm hết hàng</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <circle cx="12" cy="12" r="10"></circle>
                                <line x1="12" y1="8" x2="12" y2="12"></line>
                                <line x1="12" y1="16" x2="12.01" y2="16"></line>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty whOutOfStockCount ? whOutOfStockCount : 0}" /></div>
                    <div class="staff-kpi-sub">Tồn kho = 0 &rarr; cần nhập ngay</div>
                </a>

                <a href="<c:out value='${urlWhLow}' />" class="staff-kpi-card kpi-amber">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Sắp hết hàng (1–5)</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                                <line x1="12" y1="9" x2="12" y2="13"></line>
                                <line x1="12" y1="17" x2="12.01" y2="17"></line>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty whLowStockCount ? whLowStockCount : 0}" /></div>
                    <div class="staff-kpi-sub">Tồn từ 1 đến 5 sản phẩm</div>
                </a>

                <a href="<c:out value='${urlWhAll}' />#warehouseHistoryTitle" class="staff-kpi-card kpi-info">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đơn chờ xuất kho</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <rect x="1" y="3" width="15" height="13"></rect>
                                <polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon>
                                <circle cx="5.5" cy="18.5" r="2.5"></circle>
                                <circle cx="18.5" cy="18.5" r="2.5"></circle>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty whConfirmedOrdersCount ? whConfirmedOrdersCount : 0}" /></div>
                    <div class="staff-kpi-sub">Đơn ở trạng thái CONFIRMED</div>
                </a>

                <a href="<c:out value='${urlWhAll}' />" class="staff-kpi-card kpi-emerald">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Tổng SP đang quản lý</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                <polyline points="12 12 20 7.5"></polyline>
                                <polyline points="12 12 12 21"></polyline>
                                <polyline points="12 12 4 7.5"></polyline>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty whTotalProductsCount ? whTotalProductsCount : 0}" /></div>
                    <div class="staff-kpi-sub">Mặt hàng trong danh mục kho</div>
                </a>
            </section>

            <div class="staff-section-head">
                <h2 class="staff-section-title">Lối tắt nghiệp vụ</h2>
            </div>
            <section class="staff-actions-grid" aria-label="Lối tắt nghiệp vụ kho">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                                    <line x1="12" y1="9" x2="12" y2="13"></line>
                                    <line x1="12" y1="17" x2="12.01" y2="17"></line>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${whAlertTotalCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${whAlertTotalCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Hết / Sắp hết hàng</h2>
                        <p>Kiểm tra nhanh danh sách sản phẩm đã hết hàng hoặc chạm ngưỡng cảnh báo để lập phiếu nhập bổ sung.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlWhLow}' />" class="btn btn-primary">Mở cảnh báo kho</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                    <polyline points="12 12 20 7.5"></polyline>
                                    <polyline points="12 12 12 21"></polyline>
                                    <polyline points="12 12 4 7.5"></polyline>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${whOutOfStockCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${whOutOfStockCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Nhập kho &amp; Kiểm kê</h2>
                        <p>Tạo phiếu nhập kho atomic theo nhà cung cấp, điều chỉnh tồn kho thực tế và ghi nhận biên bản kiểm kê.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlWhAll}' />#inventoryTableTitle" class="btn btn-primary">Nhập &amp; Kiểm kê</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <polyline points="12 8 12 12 14 14"></polyline>
                                    <path d="M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5"></path>
                                </svg>
                            </span>
                            <span class="badge-work badge-work-lookup">Nhật ký kho</span>
                        </div>
                        <h2>Lịch sử kho</h2>
                        <p>Tra cứu lịch sử phiếu nhập hàng, các đơn đã xuất giao và danh sách điều chỉnh kiểm kê tồn kho gần đây.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlWhAll}' />#warehouseHistoryTitle" class="btn btn-secondary">Xem lịch sử kho</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M3 21h18"></path>
                                    <path d="M5 21V7l8-4v18"></path>
                                    <path d="M19 21V11l-6-4"></path>
                                </svg>
                            </span>
                            <span class="badge-work badge-work-lookup">Tra cứu nội bộ</span>
                        </div>
                        <h2>Danh bạ nhà cung cấp</h2>
                        <p>Tra cứu nhanh danh sách nhà cung cấp và thông tin liên hệ đối tác phục vụ đặt hàng nhập kho.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlWhSuppliers}' />" class="btn btn-secondary">Xem nhà cung cấp</a>
                    </div>
                </article>
            </section>

            <section class="card" aria-labelledby="whUrgentTitle">
                <div class="card-header">
                    <h2 id="whUrgentTitle" class="card-title">Việc cần xử lý ngay — Cảnh báo tồn kho</h2>
                    <a href="<c:out value='${urlWhAll}' />" class="btn btn-sm btn-secondary">Xem toàn bộ kho</a>
                </div>
                <c:choose>
                    <c:when test="${empty urgentWarehouseProducts}">
                        <div class="staff-empty-done">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                            <span>Tồn kho ổn định! Hiện không có sản phẩm nào hết hàng hoặc sắp hết hàng.</span>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="table-wrap">
                            <table class="admin-table">
                                <thead>
                                <tr>
                                    <th scope="col">ID</th>
                                    <th scope="col">Sản phẩm</th>
                                    <th scope="col">Danh mục</th>
                                    <th scope="col" class="num-cell">Tồn kho</th>
                                    <th scope="col">Cảnh báo</th>
                                    <th scope="col" class="col-actions">Thao tác</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="prod" items="${urgentWarehouseProducts}">
                                    <c:url var="whProdUrl" value="/staff/warehouse">
                                        <c:param name="keyword" value="${prod.productName}" />
                                    </c:url>
                                    <tr>
                                        <td class="col-id">#<c:out value="${prod.productId}" /></td>
                                        <td class="product-cell">
                                            <div class="product-name"><c:out value="${prod.productName}" /></div>
                                        </td>
                                        <td><span class="badge-parent"><c:out value="${not empty prod.categoryName ? prod.categoryName : '—'}" /></span></td>
                                        <td class="num-cell">
                                            <strong><c:out value="${prod.stockQuantity}" /></strong>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${prod.stockQuantity <= 0}">
                                                    <span class="status-badge wr-st-rejected">Hết hàng</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge wr-st-received">Sắp hết</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-actions">
                                            <a href="<c:out value='${whProdUrl}' />#inventoryTableTitle" class="btn btn-sm btn-primary">
                                                Nhập / Kiểm kê
                                            </a>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <%-- ==================== ROLE: TECHNICAL ==================== --%>
        <c:if test="${userRole == 'TECHNICAL'}">
            <c:url var="urlTechAll" value="/staff/technical" />
            <c:url var="urlTechReceived" value="/staff/technical"><c:param name="status" value="RECEIVED" /></c:url>
            <c:url var="urlTechProcessing" value="/staff/technical"><c:param name="status" value="PROCESSING" /></c:url>
            <c:url var="urlTechClosed" value="/staff/technical"><c:param name="status" value="CLOSED" /></c:url>
            <c:url var="urlTechCatalog" value="/staff/catalog"><c:param name="tab" value="products" /></c:url>

            <section class="staff-kpi-grid" aria-label="Chỉ số công việc nhân viên kỹ thuật">
                <a href="<c:out value='${urlTechReceived}' />" class="staff-kpi-card kpi-amber">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Phiếu chờ tiếp nhận</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <circle cx="12" cy="12" r="10"></circle>
                                <polyline points="12 6 12 12 16 14"></polyline>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty techReceivedCount ? techReceivedCount : 0}" /></div>
                    <div class="staff-kpi-sub">Phiếu WARRANTY trạng thái RECEIVED</div>
                </a>

                <a href="<c:out value='${urlTechProcessing}' />" class="staff-kpi-card kpi-info">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đang kiểm tra / Sửa</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty techProcessingCount ? techProcessingCount : 0}" /></div>
                    <div class="staff-kpi-sub">Đang xử lý kỹ thuật (PROCESSING)</div>
                </a>

                <a href="<c:out value='${urlTechClosed}' />" class="staff-kpi-card kpi-emerald">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Hoàn tất trong tháng</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty techCompletedMonthCount ? techCompletedMonthCount : 0}" /></div>
                    <div class="staff-kpi-sub">Phiếu DONE / RETURNED trong tháng</div>
                </a>

                <a href="<c:out value='${urlTechAll}' />" class="staff-kpi-card kpi-emerald">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Tổng phiếu bảo hành</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty techTotalWarrantyCount ? techTotalWarrantyCount : 0}" /></div>
                    <div class="staff-kpi-sub">Tất cả phiếu bảo hành (WARRANTY)</div>
                </a>
            </section>

            <div class="staff-section-head">
                <h2 class="staff-section-title">Lối tắt nghiệp vụ</h2>
            </div>
            <section class="staff-actions-grid" aria-label="Lối tắt nghiệp vụ kỹ thuật">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${techOpenTotalCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${techOpenTotalCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Bảo hành &amp; Sửa chữa</h2>
                        <p>Tiếp nhận, kiểm tra kỹ thuật, sửa chữa và cập nhật tiến độ xử lý các phiếu bảo hành thiết bị (WARRANTY).</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlTechAll}' />" class="btn btn-primary">Mở phiếu bảo hành</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <circle cx="12" cy="12" r="10"></circle>
                                    <polyline points="12 6 12 12 16 14"></polyline>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${techReceivedCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${techReceivedCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Chờ tiếp nhận</h2>
                        <p>Kiểm tra nhanh các yêu cầu bảo hành mới gửi từ khách hàng để tiếp nhận xử lý kịp thời.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlTechReceived}' />" class="btn btn-primary">Xem phiếu mới</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <polyline points="12 8 12 12 14 14"></polyline>
                                    <path d="M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5"></path>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${techProcessingCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${techProcessingCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Đang kiểm tra / Sửa</h2>
                        <p>Cập nhật kết quả kiểm tra kỹ thuật, ghi chú sửa chữa và chuyển sang hoàn tất / bàn giao cho khách.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlTechProcessing}' />" class="btn btn-secondary">Mở danh sách đang sửa</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                            </span>
                            <span class="badge-work badge-work-lookup">Tra cứu nội bộ</span>
                        </div>
                        <h2>Tra cứu SP &amp; Thông số</h2>
                        <p>Tra nhanh cấu hình kỹ thuật chi tiết của từng mẫu laptop/linh kiện để đối chiếu khi tiếp nhận bảo hành.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlTechCatalog}' />" class="btn btn-secondary">Mở tra cứu SP</a>
                    </div>
                </article>
            </section>

            <section class="card" aria-labelledby="techUrgentTitle">
                <div class="card-header">
                    <h2 id="techUrgentTitle" class="card-title">Việc cần xử lý ngay — Phiếu bảo hành đang mở</h2>
                    <a href="<c:out value='${urlTechAll}' />" class="btn btn-sm btn-secondary">Xem tất cả phiếu</a>
                </div>
                <c:choose>
                    <c:when test="${empty urgentTechnicalTickets}">
                        <div class="staff-empty-done">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                            <span>Tuyệt vời! Hiện không còn phiếu bảo hành kỹ thuật nào đang tồn đọng.</span>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="table-wrap">
                            <table class="admin-table">
                                <thead>
                                <tr>
                                    <th scope="col">Mã phiếu</th>
                                    <th scope="col">Mã đơn</th>
                                    <th scope="col">Sản phẩm</th>
                                    <th scope="col">Khách hàng</th>
                                    <th scope="col">Ngày tạo</th>
                                    <th scope="col">Trạng thái</th>
                                    <th scope="col" class="col-actions">Thao tác</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="tk" items="${urgentTechnicalTickets}">
                                    <c:url var="tkUrl" value="/staff/technical">
                                        <c:param name="id" value="${tk.requestId}" />
                                    </c:url>
                                    <tr>
                                        <td class="col-id"><strong>#<c:out value="${tk.requestId}" /></strong></td>
                                        <td class="col-id">#<c:out value="${tk.orderId}" /></td>
                                        <td class="product-cell">
                                            <div class="product-name"><c:out value="${tk.productName}" /></div>
                                        </td>
                                        <td><c:out value="${tk.customerName}" /></td>
                                        <td class="col-id"><c:out value="${urgentTicketDates[tk.requestId]}" /></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${tk.status == 'RECEIVED'}">
                                                    <span class="status-badge wr-st-received"><span class="status-dot" aria-hidden="true"></span>Chờ tiếp nhận</span>
                                                </c:when>
                                                <c:when test="${tk.status == 'PROCESSING'}">
                                                    <span class="status-badge wr-st-processing"><span class="status-dot" aria-hidden="true"></span>Đang xử lý</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge wr-st-done"><span class="status-dot" aria-hidden="true"></span>Hoàn tất KT</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-actions">
                                            <a href="<c:out value='${tkUrl}' />" class="btn btn-sm btn-primary">Kiểm tra</a>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <%-- ==================== ROLE: ADMIN (chế độ tổng hợp khu vực nhân viên) ==================== --%>
        <c:if test="${userRole == 'ADMIN'}">
            <c:url var="urlAdmOrders" value="/staff/sales/orders" />
            <c:url var="urlAdmReconcile" value="/staff/sales/orders">
                <c:param name="paymentMethod" value="BANK_TRANSFER" />
                <c:param name="paymentStatus" value="UNPAID" />
            </c:url>
            <c:url var="urlAdmWhLow" value="/staff/warehouse"><c:param name="stockFilter" value="low" /></c:url>
            <c:url var="urlAdmReturns" value="/staff/returns" />
            <c:url var="urlAdmTech" value="/staff/technical" />
            <c:url var="urlAdmCatalog" value="/staff/catalog"><c:param name="tab" value="products" /></c:url>

            <section class="staff-kpi-grid" aria-label="Tổng hợp chỉ số vận hành nhân viên">
                <a href="<c:out value='${urlAdmOrders}' />" class="staff-kpi-card kpi-amber">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đơn chờ xác nhận / duyệt</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <circle cx="12" cy="12" r="10"></circle>
                                <polyline points="12 6 12 12 16 14"></polyline>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty adminPendingOrdersCount ? adminPendingOrdersCount : 0}" /></div>
                    <div class="staff-kpi-sub">Bao gồm đơn thường &amp; đơn &ge; 50 triệu</div>
                </a>

                <a href="<c:out value='${urlAdmReconcile}' />" class="staff-kpi-card kpi-info">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Chờ đối soát chuyển khoản</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <rect x="2" y="5" width="20" height="14" rx="2"></rect>
                                <line x1="2" y1="10" x2="22" y2="10"></line>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty salesBankUnpaidCount ? salesBankUnpaidCount : 0}" /></div>
                    <div class="staff-kpi-sub">Đơn chuyển khoản chưa xác nhận</div>
                </a>

                <a href="<c:out value='${urlAdmWhLow}' />" class="staff-kpi-card kpi-danger">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Cảnh báo tồn kho</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                                <line x1="12" y1="9" x2="12" y2="13"></line>
                                <line x1="12" y1="17" x2="12.01" y2="17"></line>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty whAlertTotalCount ? whAlertTotalCount : 0}" /></div>
                    <div class="staff-kpi-sub">Sản phẩm hết hoặc sắp hết hàng</div>
                </a>

                <a href="<c:out value='${urlAdmReturns}' />" class="staff-kpi-card kpi-emerald">
                    <div class="staff-kpi-top">
                        <span class="staff-kpi-label">Đổi trả &amp; Khiếu nại mở</span>
                        <span class="staff-kpi-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <polyline points="1 4 1 10 7 10"></polyline>
                                <path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"></path>
                            </svg>
                        </span>
                    </div>
                    <div class="staff-kpi-value"><c:out value="${not empty adminOpenReturnsCount ? adminOpenReturnsCount : 0}" /></div>
                    <div class="staff-kpi-sub">Phiếu đổi trả cơ bản &amp; phức tạp đang mở</div>
                </a>
            </section>

            <div class="staff-section-head">
                <h2 class="staff-section-title">Các phân hệ vận hành nội bộ</h2>
            </div>
            <section class="staff-actions-grid" aria-label="Phân hệ vận hành nội bộ">
                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${adminPendingOrdersCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${adminPendingOrdersCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Quản lý đơn hàng</h2>
                        <p>Duyệt đơn hàng lớn (&ge; 50 triệu), xác nhận đơn thường, đối soát thanh toán và cập nhật giao hàng.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlAdmOrders}' />" class="btn btn-primary">Mở đơn hàng</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                    <polyline points="12 12 20 7.5"></polyline>
                                    <polyline points="12 12 12 21"></polyline>
                                    <polyline points="12 12 4 7.5"></polyline>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${whAlertTotalCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${whAlertTotalCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Quản lý kho</h2>
                        <p>Theo dõi tồn kho, nhập hàng theo nhà cung cấp, kiểm kê điều chỉnh thực tế và lịch sử nhập/xuất.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/warehouse" class="btn btn-primary">Mở quản lý kho</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                </svg>
                            </span>
                            <c:choose>
                                <c:when test="${techOpenTotalCount > 0}">
                                    <span class="badge-work badge-work-pending"><c:out value="${techOpenTotalCount}" /> cần xử lý</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge-work badge-work-clear">Đã xử lý hết</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h2>Bảo hành &amp; Đổi trả</h2>
                        <p>Theo dõi tiến độ bảo hành kỹ thuật và trực tiếp xử lý các phiếu đổi trả / khiếu nại phức tạp.</p>
                    </div>
                    <div class="action-group">
                        <a href="<c:out value='${urlAdmTech}' />" class="btn btn-primary">Bảo hành</a>
                        <a href="<c:out value='${urlAdmReturns}' />" class="btn btn-secondary">Đổi trả</a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <circle cx="11" cy="11" r="8"></circle>
                                    <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                                </svg>
                            </span>
                            <span class="badge-work badge-work-lookup">Tra cứu nội bộ</span>
                        </div>
                        <h2>Tra cứu SP, Voucher &amp; NCC</h2>
                        <p>Mở nhanh bảng tra cứu chỉ-đọc cho sản phẩm, voucher đang chạy và danh bạ nhà cung cấp.</p>
                    </div>
                    <div>
                        <a href="<c:out value='${urlAdmCatalog}' />" class="btn btn-secondary">Mở tra cứu</a>
                    </div>
                </article>
            </section>
        </c:if>
    </main>
</div>

<script src="${pageContext.request.contextPath}/assets/js/staff-warranty.js?v=2" defer></script>
</body>
</html>
