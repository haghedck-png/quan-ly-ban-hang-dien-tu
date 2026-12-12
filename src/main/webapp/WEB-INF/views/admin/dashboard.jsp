<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Báo cáo Doanh thu &amp; Tổng quan Quản trị</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=5">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="dashboard" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header dashboard-page-header">
            <div>
                <h1 class="page-title">Báo cáo Doanh thu &amp; Tổng quan</h1>
                <p class="page-subtitle">
                    Kỳ thống kê: <strong><c:out value="${periodLabel}" /></strong> &middot;
                    Số liệu đã trừ giảm giá voucher và loại trừ đơn đã hủy khỏi doanh thu.
                </p>
            </div>
            <c:url var="exportCsvUrl" value="/admin/dashboard">
                <c:param name="export" value="csv" />
                <c:choose>
                    <c:when test="${activeRange == 'custom'}">
                        <c:if test="${not empty fromDateValue}"><c:param name="fromDate" value="${fromDateValue}" /></c:if>
                        <c:if test="${not empty toDateValue}"><c:param name="toDate" value="${toDateValue}" /></c:if>
                    </c:when>
                    <c:otherwise>
                        <c:param name="range" value="${activeRange}" />
                    </c:otherwise>
                </c:choose>
            </c:url>
            <a href="<c:out value='${exportCsvUrl}' />" class="btn btn-primary">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path>
                    <polyline points="7 10 12 15 17 10"></polyline>
                    <line x1="12" y1="15" x2="12" y2="3"></line>
                </svg>
                <span>Xuất báo cáo CSV</span>
            </a>
        </header>

        <section class="card filter-card" aria-label="Bộ lọc thời gian báo cáo">
            <div class="card-body dashboard-filter-bar">
                <div class="range-pills">
                    <c:url var="url7d" value="/admin/dashboard"><c:param name="range" value="7d" /></c:url>
                    <c:url var="url30d" value="/admin/dashboard"><c:param name="range" value="30d" /></c:url>
                    <c:url var="urlAll" value="/admin/dashboard"><c:param name="range" value="all" /></c:url>
                    <a href="<c:out value='${url7d}' />" class="range-pill ${activeRange == '7d' ? 'is-active' : ''}">7 ngày</a>
                    <a href="<c:out value='${url30d}' />" class="range-pill ${activeRange == '30d' ? 'is-active' : ''}">30 ngày</a>
                    <a href="<c:out value='${urlAll}' />" class="range-pill ${activeRange == 'all' ? 'is-active' : ''}">Toàn bộ</a>
                </div>

                <form method="get" action="${pageContext.request.contextPath}/admin/dashboard" class="dashboard-date-form">
                    <div class="date-input-pair">
                        <label for="fromDate" class="form-label">Từ ngày</label>
                        <input type="date" id="fromDate" name="fromDate" class="form-control" value="<c:out value='${fromDateValue}' />">
                    </div>
                    <div class="date-input-pair">
                        <label for="toDate" class="form-label">Đến ngày</label>
                        <input type="date" id="toDate" name="toDate" class="form-control" value="<c:out value='${toDateValue}' />">
                    </div>
                    <button type="submit" class="btn btn-secondary">Áp dụng</button>
                </form>
            </div>
        </section>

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

        <c:if test="${not empty dateNotice}">
            <div class="alert alert-warning" role="status">
                <span><c:out value="${dateNotice}" /></span>
            </div>
        </c:if>

        <section class="stats-strip stats-strip-4" aria-label="Chỉ số KPI doanh thu và vận hành">
            <div class="stat-card kpi-card">
                <span class="stat-label">Doanh thu thực thu (PAID)</span>
                <span class="stat-value accent num-cell">
                    <fmt:formatNumber value="${report.paidRevenue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                </span>
                <span class="kpi-sub">Từ <c:out value="${report.paidOrderCount}" /> đơn đã thanh toán</span>
            </div>

            <div class="stat-card kpi-card">
                <span class="stat-label">Giá trị chờ thu / đối soát (UNPAID)</span>
                <span class="stat-value stat-value-warning num-cell">
                    <fmt:formatNumber value="${report.unpaidValue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                </span>
                <span class="kpi-sub"><c:out value="${report.unpaidOrderCount}" /> đơn chưa thu tiền</span>
            </div>

            <c:url var="pendingOrdersUrl" value="/staff/sales/orders">
                <c:param name="status" value="PENDING_APPROVAL" />
            </c:url>
            <a href="<c:out value='${pendingOrdersUrl}' />" class="stat-card stat-card-link kpi-card">
                <span class="stat-label">Tổng đơn hàng trong kỳ</span>
                <span class="stat-value num-cell"><c:out value="${report.totalOrders}" /></span>
                <span class="kpi-sub">
                    Chờ xử lý: <strong><c:out value="${report.pendingCount}" /></strong> &middot;
                    Chờ duyệt lớn: <strong><c:out value="${report.pendingApprovalCount}" /></strong>
                </span>
            </a>

            <c:url var="lowStockUrl" value="/staff/warehouse">
                <c:param name="stockFilter" value="low" />
            </c:url>
            <a href="<c:out value='${lowStockUrl}' />" class="stat-card stat-card-link kpi-card">
                <span class="stat-label">Cảnh báo tồn kho</span>
                <span class="stat-value stat-value-danger num-cell">
                    <c:out value="${report.outOfStockCount + report.lowStockCount}" />
                </span>
                <span class="kpi-sub">
                    Hết hàng: <strong><c:out value="${report.outOfStockCount}" /></strong> &middot;
                    Sắp hết (1–5): <strong><c:out value="${report.lowStockCount}" /></strong>
                </span>
            </a>
        </section>

        <section class="charts-grid" aria-label="Biểu đồ doanh thu và đơn hàng">
            <article class="card">
                <div class="card-header">
                    <h2 class="card-title">
                        Doanh thu thực thu theo <c:out value="${report.monthlyGrouping ? 'tháng' : 'ngày'}" />
                    </h2>
                    <span class="badge-parent">SVG cục bộ</span>
                </div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${empty report.revenueSeries}">
                            <div class="chart-empty-state">
                                Chưa có đơn hàng đã thanh toán (PAID) trong khoảng thời gian đã chọn.
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="svg-chart-scroll">
                                <svg class="revenue-svg-chart"
                                     viewBox="0 0 <c:out value='${report.revenueChartWidth}' /> 226"
                                     role="img"
                                     aria-label="Biểu đồ cột doanh thu thực thu theo thời gian">
                                    <line x1="16" y1="196" x2="<c:out value='${report.revenueChartWidth - 16}' />" y2="196" class="svg-axis-line" />
                                    <c:forEach var="pt" items="${report.revenueSeries}">
                                        <rect x="<c:out value='${pt.barX}' />"
                                              y="<c:out value='${pt.barY}' />"
                                              width="<c:out value='${pt.barWidth}' />"
                                              height="<c:out value='${pt.barHeight}' />"
                                              rx="5"
                                              class="svg-rev-bar">
                                            <title><c:out value="${pt.label}" />: <fmt:formatNumber value="${pt.amount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫</title>
                                        </rect>
                                        <text x="<c:out value='${pt.labelX}' />"
                                              y="<c:out value='${pt.barY - 6}' />"
                                              text-anchor="middle"
                                              class="svg-val-label"><c:out value="${pt.shortAmount}" /></text>
                                        <text x="<c:out value='${pt.labelX}' />"
                                              y="214"
                                              text-anchor="middle"
                                              class="svg-axis-label"><c:out value="${pt.label}" /></text>
                                    </c:forEach>
                                </svg>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </article>

            <article class="card">
                <div class="card-header">
                    <h2 class="card-title">Phân bổ đơn hàng &amp; Thanh toán</h2>
                    <span class="badge-parent">6 trạng thái</span>
                </div>
                <div class="card-body">
                    <svg class="status-svg-chart" viewBox="0 0 420 198" role="img" aria-label="Biểu đồ thanh ngang phân bổ đơn hàng theo trạng thái">
                        <c:forEach var="sb" items="${report.statusBars}" varStatus="st">
                            <c:set var="rowY" value="${12 + st.index * 31}" />
                            <text x="4" y="<c:out value='${rowY + 14}' />" class="svg-status-label"><c:out value="${sb.label}" /></text>
                            <rect x="122" y="<c:out value='${rowY + 2}' />" width="220" height="16" rx="4" class="svg-bar-track" />
                            <c:if test="${sb.barWidth > 0}">
                                <rect x="122" y="<c:out value='${rowY + 2}' />"
                                      width="<c:out value='${sb.barWidth}' />"
                                      height="16"
                                      rx="4"
                                      class="<c:out value='${sb.cssClass}' />" />
                            </c:if>
                            <text x="352" y="<c:out value='${rowY + 14}' />" class="svg-count-label"><c:out value="${sb.count}" /> đơn</text>
                        </c:forEach>
                    </svg>

                    <div class="pay-ratio-box">
                        <div class="pay-ratio-head">
                            <span>Tỷ lệ phương thức thanh toán (đơn hiệu lực)</span>
                        </div>
                        <div class="pay-ratio-pills">
                            <span class="status-badge pay-method-cod">
                                COD: <c:out value="${report.codOrderCount}" /> đơn (<c:out value="${report.codPercent}" />%)
                            </span>
                            <span class="status-badge pay-method-bank">
                                Chuyển khoản QR: <c:out value="${report.bankTransferOrderCount}" /> đơn (<c:out value="${report.bankTransferPercent}" />%)
                            </span>
                        </div>
                    </div>
                </div>
            </article>
        </section>

        <section class="charts-grid" aria-label="Top sản phẩm bán chạy và đơn hàng gần đây">
            <article class="card">
                <div class="card-header">
                    <h2 class="card-title">Top 5 sản phẩm bán chạy trong kỳ</h2>
                    <span class="badge-parent">Loại trừ đơn hủy</span>
                </div>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">#</th>
                            <th scope="col">Sản phẩm</th>
                            <th scope="col" class="num-cell">SL bán</th>
                            <th scope="col" class="price-cell">Doanh thu ước tính</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty report.topProducts}">
                                <tr><td colspan="4" class="empty-state">Chưa có dữ liệu bán hàng trong kỳ lọc.</td></tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="tp" items="${report.topProducts}" varStatus="idx">
                                    <tr>
                                        <td class="col-id"><strong><c:out value="${idx.index + 1}" /></strong></td>
                                        <td class="product-cell">
                                            <div class="product-name"><c:out value="${tp.productName}" /></div>
                                            <div class="user-meta-sub">SP #<c:out value="${tp.productId}" /></div>
                                        </td>
                                        <td class="num-cell"><strong><c:out value="${tp.totalQuantity}" /></strong></td>
                                        <td class="price-cell order-money-emerald">
                                            <fmt:formatNumber value="${tp.estimatedRevenue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </article>

            <article class="card">
                <div class="card-header">
                    <h2 class="card-title">Đơn hàng gần đây trong kỳ</h2>
                    <a href="${pageContext.request.contextPath}/staff/sales/orders" class="btn btn-sm btn-secondary">Xem tất cả</a>
                </div>
                <div class="table-wrap">
                    <table class="admin-table">
                        <thead>
                        <tr>
                            <th scope="col">Đơn</th>
                            <th scope="col">Khách hàng</th>
                            <th scope="col" class="price-cell">Tổng cuối</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty report.recentOrders}">
                                <tr><td colspan="4" class="empty-state">Chưa có đơn hàng nào trong kỳ lọc.</td></tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="ord" items="${report.recentOrders}">
                                    <c:url var="ordDetailUrl" value="/staff/sales/orders">
                                        <c:param name="id" value="${ord.orderId}" />
                                    </c:url>
                                    <tr>
                                        <td class="col-id">
                                            <a href="<c:out value='${ordDetailUrl}' />" class="admin-inline-link">#<c:out value="${ord.orderId}" /></a>
                                            <div class="user-meta-sub"><c:out value="${orderDates[ord.orderId]}" /></div>
                                        </td>
                                        <td><c:out value="${ord.customerName}" /></td>
                                        <td class="price-cell">
                                            <fmt:formatNumber value="${ord.finalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                        <td>
                                            <div class="status-stack">
                                                <span class="badge-parent"><c:out value="${ord.status}" /></span>
                                                <c:choose>
                                                    <c:when test="${ord.paymentStatus == 'PAID'}">
                                                        <span class="status-badge pay-st-paid">PAID</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="status-badge pay-st-unpaid">UNPAID</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </article>
        </section>
    </main>
</div>
</body>
</html>
