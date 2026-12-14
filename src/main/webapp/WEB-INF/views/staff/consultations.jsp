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
    <title>CoreTech - Tư vấn cấu hình PC</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=7">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="consultations" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Tư vấn cấu hình PC cho khách hàng</h1>
                <p class="page-subtitle">
                    Tiếp nhận yêu cầu nhu cầu &amp; ngân sách từ khách hàng, chọn nhanh linh kiện đang có trong kho để gửi cấu hình đề xuất.
                </p>
            </div>
        </header>

        <c:url var="urlAll" value="/staff/consultations" />
        <c:url var="urlPending" value="/staff/consultations"><c:param name="status" value="PENDING" /></c:url>
        <c:url var="urlAnswered" value="/staff/consultations"><c:param name="status" value="ANSWERED" /></c:url>
        <c:url var="urlClosed" value="/staff/consultations"><c:param name="status" value="CLOSED" /></c:url>

        <section class="stats-strip stats-strip-4" aria-label="Thống kê phiếu tư vấn PC">
            <a href="<c:out value='${urlAll}' />" class="stat-card stat-card-link ${filterStatus == 'ALL' ? 'is-active' : ''}">
                <span class="stat-label">Tổng phiếu tư vấn</span>
                <span class="stat-value"><c:out value="${not empty statusCounts['ALL'] ? statusCounts['ALL'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlPending}' />" class="stat-card stat-card-link ${filterStatus == 'PENDING' ? 'is-active' : ''}">
                <span class="stat-label">Chờ tư vấn</span>
                <span class="stat-value stat-value-warning"><c:out value="${not empty statusCounts['PENDING'] ? statusCounts['PENDING'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlAnswered}' />" class="stat-card stat-card-link ${filterStatus == 'ANSWERED' ? 'is-active' : ''}">
                <span class="stat-label">Đã tư vấn</span>
                <span class="stat-value accent"><c:out value="${not empty statusCounts['ANSWERED'] ? statusCounts['ANSWERED'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlClosed}' />" class="stat-card stat-card-link ${filterStatus == 'CLOSED' ? 'is-active' : ''}">
                <span class="stat-label">Đã đóng</span>
                <span class="stat-value stat-value-info"><c:out value="${not empty statusCounts['CLOSED'] ? statusCounts['CLOSED'] : 0}" /></span>
            </a>
        </section>

        <c:if test="${not empty successNotice}">
            <div class="alert alert-success" role="status" aria-live="polite">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span><c:out value="${successNotice}" /></span>
            </div>
        </c:if>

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

        <section class="card" aria-labelledby="staffConsultTitle">
            <div class="card-header">
                <h2 id="staffConsultTitle" class="card-title">Danh sách yêu cầu tư vấn</h2>
                <span class="badge-parent">Hiển thị: <c:out value="${fn:length(consultationRequests)}" /> phiếu</span>
            </div>

            <div class="card-body">
                <c:choose>
                    <c:when test="${empty consultationRequests}">
                        <div class="staff-empty-done">
                            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                                <polyline points="22 4 12 14.01 9 11.01"></polyline>
                            </svg>
                            <span>Không có phiếu tư vấn nào trong trạng thái đã chọn.</span>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="staff-consult-list">
                            <c:forEach var="item" items="${consultationRequests}">
                                <article class="staff-consult-card">
                                    <div class="staff-consult-head">
                                        <div class="staff-consult-meta">
                                            <strong class="staff-consult-id">Phiếu #<c:out value="${item.requestId}" /></strong>
                                            <span class="type-badge type-warranty"><c:out value="${item.purpose}" /></span>
                                            <span class="staff-consult-budget">
                                                <fmt:formatNumber value="${item.budget}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </span>
                                            <c:choose>
                                                <c:when test="${item.status == 'PENDING'}">
                                                    <span class="status-badge wr-st-received"><span class="status-dot" aria-hidden="true"></span>Chờ tư vấn</span>
                                                </c:when>
                                                <c:when test="${item.status == 'ANSWERED'}">
                                                    <span class="status-badge wr-st-returned"><span class="status-dot" aria-hidden="true"></span>Đã tư vấn</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge-parent">Đã đóng</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                        <div class="user-meta-sub">
                                            Khách: <strong><c:out value="${item.customerName}" /></strong>
                                            <c:if test="${not empty item.customerUsername}">(@<c:out value="${item.customerUsername}" />)</c:if>
                                            <c:if test="${not empty item.customerPhone}"> &middot; <c:out value="${item.customerPhone}" /></c:if>
                                            &middot; Gửi lúc <c:out value="${createdDates[item.requestId]}" />
                                        </div>
                                    </div>

                                    <div class="wr-issue-box">
                                        <span class="order-meta-label">Mô tả nhu cầu khách hàng</span>
                                        <p class="consult-multiline-dark"><c:out value="${item.note}" /></p>
                                    </div>

                                    <c:if test="${not empty item.recommendation}">
                                        <div class="wr-issue-box staff-consult-reply-preview">
                                            <span class="order-meta-label">
                                                Phản hồi gần nhất
                                                <c:if test="${not empty item.staffName}"> — <c:out value="${item.staffName}" /></c:if>
                                                <c:if test="${not empty updatedDates[item.requestId]}"> (<c:out value="${updatedDates[item.requestId]}" />)</c:if>
                                            </span>
                                            <p class="consult-multiline-dark"><c:out value="${item.recommendation}" /></p>
                                        </div>
                                    </c:if>

                                    <c:choose>
                                        <c:when test="${not item.closed}">
                                            <div class="staff-part-picker-row">
                                                <label for="partSelect_<c:out value='${item.requestId}' />" class="sr-only">Chọn linh kiện chèn nhanh</label>
                                                <select id="partSelect_<c:out value='${item.requestId}' />" class="form-control staff-part-select">
                                                    <option value="">-- Chọn sản phẩm / linh kiện sẵn kho để chèn nhanh --</option>
                                                    <c:forEach var="prod" items="${availableProducts}">
                                                        <fmt:formatNumber var="fmtPrice" value="${prod.price}" type="number" groupingUsed="true" maxFractionDigits="0" />
                                                        <option value="<c:out value='${prod.productId}' />"
                                                                data-name="<c:out value='${prod.productName}' />"
                                                                data-price="<c:out value='${fmtPrice}' />">
                                                            #<c:out value="${prod.productId}" /> - <c:out value="${prod.productName}" /> (<c:out value="${fmtPrice}" /> ₫ | Tồn: <c:out value="${prod.stockQuantity}" />)
                                                        </option>
                                                    </c:forEach>
                                                </select>
                                                <button type="button"
                                                        class="btn btn-secondary js-insert-part"
                                                        data-select="partSelect_<c:out value='${item.requestId}' />"
                                                        data-target="recInput_<c:out value='${item.requestId}' />">
                                                    + Chèn linh kiện
                                                </button>
                                            </div>

                                            <form method="post" action="${pageContext.request.contextPath}/staff/consultations" class="staff-consult-reply-form">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                <input type="hidden" name="action" value="reply">
                                                <input type="hidden" name="requestId" value="<c:out value='${item.requestId}' />">
                                                <input type="hidden" name="returnStatus" value="<c:out value='${filterStatus}' />">

                                                <label for="recInput_<c:out value='${item.requestId}' />" class="form-label">
                                                    Nội dung cấu hình đề xuất (tối đa 2000 ký tự)
                                                </label>
                                                <textarea id="recInput_<c:out value='${item.requestId}' />"
                                                          name="recommendation"
                                                          class="form-control"
                                                          rows="4"
                                                          maxlength="2000"
                                                          placeholder="Nhập danh sách linh kiện gợi ý, lý do lựa chọn và tổng dự toán..."
                                                          required><c:out value="${item.recommendation}" /></textarea>

                                                <div class="staff-consult-actions">
                                                    <button type="submit" class="btn btn-primary">
                                                        <c:choose>
                                                            <c:when test="${item.status == 'ANSWERED'}">Cập nhật cấu hình đề xuất</c:when>
                                                            <c:otherwise>Gửi tư vấn (ANSWERED)</c:otherwise>
                                                        </c:choose>
                                                    </button>
                                                </div>
                                            </form>

                                            <form method="post"
                                                  action="${pageContext.request.contextPath}/staff/consultations"
                                                  class="staff-consult-close-form js-confirm-form"
                                                  data-confirm-msg="Xác nhận đóng phiếu tư vấn #<c:out value='${item.requestId}' />? Sau khi đóng sẽ không thể sửa phản hồi.">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                <input type="hidden" name="action" value="close">
                                                <input type="hidden" name="requestId" value="<c:out value='${item.requestId}' />">
                                                <input type="hidden" name="returnStatus" value="<c:out value='${filterStatus}' />">
                                                <button type="submit" class="btn btn-sm btn-secondary">Đóng phiếu (CLOSED)</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <div class="wr-terminal-note">Phiếu tư vấn đã đóng — chỉ xem lịch sử.</div>
                                        </c:otherwise>
                                    </c:choose>
                                </article>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </section>
    </main>
</div>

<script src="${pageContext.request.contextPath}/assets/js/consultation.js?v=1" defer></script>
</body>
</html>
