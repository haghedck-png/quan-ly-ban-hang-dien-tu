<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Xử lý Đổi trả &amp; Khiếu nại</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=4">
</head>
<body>
<div class="admin-layout">
    <c:choose>
        <c:when test="${isAdmin}">
            <jsp:include page="../admin/_sidebar.jsp">
                <jsp:param name="activeMenu" value="returns" />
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
                            id="returnSidebarToggle"
                            class="sidebar-toggle"
                            aria-expanded="false"
                            aria-controls="returnSidebarContent"
                            aria-label="Mở hoặc đóng menu điều hướng">
                        <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                            <line x1="4" y1="6" x2="20" y2="6"></line>
                            <line x1="4" y1="12" x2="20" y2="12"></line>
                            <line x1="4" y1="18" x2="20" y2="18"></line>
                        </svg>
                    </button>
                </div>

                <div id="returnSidebarContent" class="sidebar-collapsible">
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
                        <a href="${pageContext.request.contextPath}/staff/sales/orders" class="nav-item">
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
                        <a href="${pageContext.request.contextPath}/staff/returns" class="nav-item active" aria-current="page">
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
                <h1 class="page-title">
                    <c:choose>
                        <c:when test="${isAdmin}">Quản lý Bảo hành, Đổi trả &amp; Khiếu nại (Toàn cấp)</c:when>
                        <c:otherwise>Xử lý Đổi trả cơ bản (SALES)</c:otherwise>
                    </c:choose>
                </h1>
                <p class="page-subtitle">
                    <c:choose>
                        <c:when test="${isAdmin}">
                            Theo dõi toàn bộ 3 cấp phiếu (Bảo hành, Đổi trả cơ bản, Khiếu nại / Phức tạp) và xử lý trực tiếp các ca phức tạp.
                        </c:when>
                        <c:otherwise>
                            Tiếp nhận và xử lý phiếu Đổi trả cơ bản (RETURN_BASIC); chuyển lên Quản trị viên nếu phát sinh khiếu nại phức tạp.
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
        </header>

        <c:url var="urlAllReturns" value="/staff/returns" />
        <c:url var="urlReceived" value="/staff/returns"><c:param name="status" value="RECEIVED" /></c:url>
        <c:url var="urlProcessing" value="/staff/returns"><c:param name="status" value="PROCESSING" /></c:url>
        <c:url var="urlDone" value="/staff/returns"><c:param name="status" value="DONE" /></c:url>
        <c:url var="urlReturned" value="/staff/returns"><c:param name="status" value="RETURNED" /></c:url>
        <c:url var="urlRejected" value="/staff/returns"><c:param name="status" value="REJECTED" /></c:url>

        <section class="stats-strip stats-strip-6" aria-label="Thống kê nhanh phiếu đổi trả và khiếu nại">
            <a href="<c:out value='${urlAllReturns}' />" class="stat-card stat-card-link ${empty filterStatus ? 'is-active' : ''}">
                <span class="stat-label">Tổng phiếu</span>
                <span class="stat-value"><c:out value="${not empty summary['ALL'] ? summary['ALL'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlReceived}' />" class="stat-card stat-card-link ${filterStatus == 'RECEIVED' ? 'is-active' : ''}">
                <span class="stat-label">Chờ tiếp nhận</span>
                <span class="stat-value stat-value-warning"><c:out value="${not empty summary['RECEIVED'] ? summary['RECEIVED'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlProcessing}' />" class="stat-card stat-card-link ${filterStatus == 'PROCESSING' ? 'is-active' : ''}">
                <span class="stat-label">Đang xử lý</span>
                <span class="stat-value stat-value-info"><c:out value="${not empty summary['PROCESSING'] ? summary['PROCESSING'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlDone}' />" class="stat-card stat-card-link ${filterStatus == 'DONE' ? 'is-active' : ''}">
                <span class="stat-label">Đã xử lý xong</span>
                <span class="stat-value stat-value-cyan"><c:out value="${not empty summary['DONE'] ? summary['DONE'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlReturned}' />" class="stat-card stat-card-link ${filterStatus == 'RETURNED' ? 'is-active' : ''}">
                <span class="stat-label">Đã bàn giao</span>
                <span class="stat-value accent"><c:out value="${not empty summary['RETURNED'] ? summary['RETURNED'] : 0}" /></span>
            </a>
            <a href="<c:out value='${urlRejected}' />" class="stat-card stat-card-link ${filterStatus == 'REJECTED' ? 'is-active' : ''}">
                <span class="stat-label">Đã từ chối</span>
                <span class="stat-value stat-value-danger"><c:out value="${not empty summary['REJECTED'] ? summary['REJECTED'] : 0}" /></span>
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
            <div id="serverErrorAlert" class="alert alert-error" role="alert" tabindex="-1">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <circle cx="12" cy="12" r="10"></circle>
                    <line x1="12" y1="8" x2="12" y2="12"></line>
                    <line x1="12" y1="16" x2="12.01" y2="16"></line>
                </svg>
                <span><c:out value="${error}" /></span>
            </div>
        </c:if>

        <c:if test="${not empty selectedRequest}">
            <section class="card order-detail-panel" aria-labelledby="returnDetailTitle">
                <div class="card-header">
                    <div class="order-detail-head-left">
                        <h2 id="returnDetailTitle" class="card-title">
                            Chi tiết phiếu #<c:out value="${selectedRequest.requestId}" />
                        </h2>
                        <c:choose>
                            <c:when test="${selectedRequest.requestType == 'WARRANTY'}">
                                <span class="type-badge type-warranty">Bảo hành kỹ thuật</span>
                            </c:when>
                            <c:when test="${selectedRequest.requestType == 'RETURN_COMPLEX'}">
                                <span class="type-badge type-complex">Khiếu nại / Phức tạp</span>
                            </c:when>
                            <c:otherwise>
                                <span class="type-badge type-return">Đổi trả cơ bản</span>
                            </c:otherwise>
                        </c:choose>
                        <c:choose>
                            <c:when test="${selectedRequest.status == 'RECEIVED'}">
                                <span class="status-badge wr-st-received"><span class="status-dot" aria-hidden="true"></span>Chờ tiếp nhận</span>
                            </c:when>
                            <c:when test="${selectedRequest.status == 'PROCESSING'}">
                                <span class="status-badge wr-st-processing"><span class="status-dot" aria-hidden="true"></span>Đang xử lý</span>
                            </c:when>
                            <c:when test="${selectedRequest.status == 'DONE'}">
                                <span class="status-badge wr-st-done"><span class="status-dot" aria-hidden="true"></span>Đã xử lý xong</span>
                            </c:when>
                            <c:when test="${selectedRequest.status == 'RETURNED'}">
                                <span class="status-badge wr-st-returned"><span class="status-dot" aria-hidden="true"></span>Đã bàn giao</span>
                            </c:when>
                            <c:when test="${selectedRequest.status == 'REJECTED'}">
                                <span class="status-badge wr-st-rejected"><span class="status-dot" aria-hidden="true"></span>Đã từ chối</span>
                            </c:when>
                        </c:choose>
                    </div>
                    <c:url var="closeDetailUrl" value="/staff/returns">
                        <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                        <c:if test="${isAdmin and not empty filterRequestType}"><c:param name="requestType" value="${filterRequestType}" /></c:if>
                        <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                        <c:if test="${currentPage > 1}"><c:param name="page" value="${currentPage}" /></c:if>
                    </c:url>
                    <a href="<c:out value='${closeDetailUrl}' />" class="btn btn-sm btn-secondary">Đóng chi tiết</a>
                </div>

                <div class="card-body">
                    <div class="wr-detail-meta-grid">
                        <div class="order-meta-box">
                            <span class="order-meta-label">Khách hàng gửi yêu cầu</span>
                            <strong class="order-meta-val">
                                <c:out value="${selectedRequest.customerName}" />
                                <c:if test="${not empty selectedRequest.customerUsername}">(@<c:out value="${selectedRequest.customerUsername}" />)</c:if>
                            </strong>
                            <c:if test="${not empty selectedRequest.customerPhone}">
                                <span class="user-meta-sub">SĐT: <c:out value="${selectedRequest.customerPhone}" /></span>
                            </c:if>
                        </div>
                        <div class="order-meta-box">
                            <span class="order-meta-label">Đơn hàng gốc &amp; Sản phẩm</span>
                            <strong class="order-meta-val"><c:out value="${selectedRequest.productName}" /></strong>
                            <span class="user-meta-sub">
                                Đơn #<c:out value="${selectedRequest.orderId}" /> (<c:out value="${selectedRequest.orderStatus}" />)
                                &middot; SL: <c:out value="${selectedRequest.quantity}" />
                                &middot; Đơn giá: <fmt:formatNumber value="${selectedRequest.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                            </span>
                        </div>
                        <div class="order-meta-box">
                            <span class="order-meta-label">Người xử lý gần nhất &amp; Ngày tạo</span>
                            <strong class="order-meta-val">
                                <c:choose>
                                    <c:when test="${not empty selectedRequest.techStaffName}"><c:out value="${selectedRequest.techStaffName}" /></c:when>
                                    <c:otherwise>Chưa phân công</c:otherwise>
                                </c:choose>
                            </strong>
                            <span class="user-meta-sub">Ngày tạo: <c:out value="${selectedRequestDate}" /></span>
                        </div>
                    </div>

                    <div class="wr-issue-box">
                        <span class="order-meta-label">Mô tả lý do từ khách hàng</span>
                        <p class="wr-issue-text"><c:out value="${selectedRequest.issueDescription}" /></p>
                    </div>

                    <c:if test="${not empty selectedRequest.resolutionNote}">
                        <div class="wr-issue-box wr-resolution-box">
                            <span class="order-meta-label">Ghi chú kết quả / Phản hồi hiện tại</span>
                            <p class="wr-issue-text"><c:out value="${selectedRequest.resolutionNote}" /></p>
                        </div>
                    </c:if>

                    <c:if test="${not selectedRequest.terminalStatus}">
                        <div class="wr-note-input-wrap">
                            <label for="sharedResolutionNote" class="form-label">Ghi chú kết quả xử lý / đối soát kho (tùy chọn, tối đa 500 ký tự)</label>
                            <textarea id="sharedResolutionNote"
                                      class="form-control"
                                      rows="2"
                                      maxlength="500"
                                      placeholder="Ví dụ: Đã kiểm tra đủ điều kiện đổi trả, chuyển Kho đối soát nhập lại hàng..."><c:out value="${selectedRequest.resolutionNote}" /></textarea>
                        </div>
                    </c:if>

                    <div class="order-action-bar">
                        <c:choose>
                            <c:when test="${selectedRequest.status == 'RECEIVED'}">
                                <div class="action-group">
                                    <form class="inline-form js-sync-note-form" method="post" action="${pageContext.request.contextPath}/staff/returns">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="PROCESSING">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-primary">Tiếp nhận xử lý (PROCESSING)</button>
                                    </form>
                                    <c:if test="${selectedRequest.requestType == 'RETURN_BASIC'}">
                                        <form class="inline-form js-sync-note-form"
                                              method="post"
                                              action="${pageContext.request.contextPath}/staff/returns"
                                              data-confirm-msg="Chuyển phiếu #<c:out value='${selectedRequest.requestId}' /> lên Quản trị viên (Khiếu nại / Phức tạp)?">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                            <input type="hidden" name="action" value="escalate">
                                            <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                            <input type="hidden" name="resolutionNote" value="">
                                            <button type="submit" class="btn btn-warning-outline">Chuyển Admin xử lý</button>
                                        </form>
                                    </c:if>
                                    <form class="inline-form js-sync-note-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/returns"
                                          data-confirm-msg="Bạn có chắc chắn muốn TỪ CHỐI phiếu #<c:out value='${selectedRequest.requestId}' />?">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="REJECTED">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-danger">Từ chối (REJECTED)</button>
                                    </form>
                                </div>
                            </c:when>

                            <c:when test="${selectedRequest.status == 'PROCESSING'}">
                                <div class="action-group">
                                    <form class="inline-form js-sync-note-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/returns"
                                          data-confirm-msg="Xác nhận đã xử lý xong (DONE) cho phiếu #<c:out value='${selectedRequest.requestId}' />?">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="DONE">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-primary">Xử lý xong (DONE)</button>
                                    </form>
                                    <form class="inline-form js-sync-note-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/returns"
                                          data-confirm-msg="Xác nhận đã đổi trả / bàn giao hoàn tất (RETURNED) cho phiếu #<c:out value='${selectedRequest.requestId}' />?">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="RETURNED">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-toggle-on">Đã đổi trả / Hoàn tất (RETURNED)</button>
                                    </form>
                                    <c:if test="${selectedRequest.requestType == 'RETURN_BASIC'}">
                                        <form class="inline-form js-sync-note-form"
                                              method="post"
                                              action="${pageContext.request.contextPath}/staff/returns"
                                              data-confirm-msg="Chuyển phiếu #<c:out value='${selectedRequest.requestId}' /> lên Quản trị viên (Khiếu nại / Phức tạp)?">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                            <input type="hidden" name="action" value="escalate">
                                            <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                            <input type="hidden" name="resolutionNote" value="">
                                            <button type="submit" class="btn btn-warning-outline">Chuyển Admin xử lý</button>
                                        </form>
                                    </c:if>
                                    <form class="inline-form js-sync-note-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/returns"
                                          data-confirm-msg="Bạn có chắc chắn muốn TỪ CHỐI phiếu #<c:out value='${selectedRequest.requestId}' />?">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="REJECTED">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-danger">Từ chối (REJECTED)</button>
                                    </form>
                                </div>
                            </c:when>

                            <c:when test="${selectedRequest.status == 'DONE'}">
                                <div class="action-group">
                                    <form class="inline-form js-sync-note-form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/staff/returns"
                                          data-confirm-msg="Xác nhận đã bàn giao hoàn tất (RETURNED) cho phiếu #<c:out value='${selectedRequest.requestId}' />?">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                        <input type="hidden" name="action" value="update_status">
                                        <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                        <input type="hidden" name="nextStatus" value="RETURNED">
                                        <input type="hidden" name="resolutionNote" value="">
                                        <button type="submit" class="btn btn-primary">Xác nhận đã trả khách (RETURNED)</button>
                                    </form>
                                    <c:if test="${selectedRequest.requestType == 'RETURN_BASIC'}">
                                        <form class="inline-form js-sync-note-form"
                                              method="post"
                                              action="${pageContext.request.contextPath}/staff/returns"
                                              data-confirm-msg="Chuyển phiếu #<c:out value='${selectedRequest.requestId}' /> lên Quản trị viên (Khiếu nại / Phức tạp)?">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                            <input type="hidden" name="action" value="escalate">
                                            <input type="hidden" name="requestId" value="<c:out value='${selectedRequest.requestId}' />">
                                            <input type="hidden" name="resolutionNote" value="">
                                            <button type="submit" class="btn btn-warning-outline">Chuyển Admin xử lý</button>
                                        </form>
                                    </c:if>
                                </div>
                            </c:when>

                            <c:otherwise>
                                <span class="wr-terminal-note">Phiếu đã ở trạng thái kết thúc — không thể thay đổi thêm.</span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </section>
        </c:if>

        <section class="card filter-card" aria-label="Bộ lọc phiếu đổi trả và khiếu nại">
            <div class="card-body">
                <form class="tech-filter-form" method="get" action="${pageContext.request.contextPath}/staff/returns">
                    <div class="filter-field">
                        <label for="ret_keyword" class="form-label">Tìm theo mã phiếu, khách hàng, sản phẩm hoặc lý do</label>
                        <input type="text"
                               id="ret_keyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Ví dụ: #2, Nguyễn Văn An, chuột..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <c:if test="${isAdmin}">
                        <div class="filter-field">
                            <label for="ret_type" class="form-label">Phân loại xử lý</label>
                            <select id="ret_type" name="requestType" class="form-control">
                                <option value="">-- Tất cả 3 loại --</option>
                                <option value="RETURN_COMPLEX" <c:if test="${filterRequestType == 'RETURN_COMPLEX'}">selected</c:if>>Khiếu nại / Phức tạp (ADMIN)</option>
                                <option value="RETURN_BASIC" <c:if test="${filterRequestType == 'RETURN_BASIC'}">selected</c:if>>Đổi trả cơ bản (SALES)</option>
                                <option value="WARRANTY" <c:if test="${filterRequestType == 'WARRANTY'}">selected</c:if>>Bảo hành kỹ thuật (TECHNICAL)</option>
                            </select>
                        </div>
                    </c:if>

                    <div class="filter-field">
                        <label for="ret_status" class="form-label">Trạng thái</label>
                        <select id="ret_status" name="status" class="form-control">
                            <option value="">-- Tất cả trạng thái --</option>
                            <option value="RECEIVED" <c:if test="${filterStatus == 'RECEIVED'}">selected</c:if>>Chờ tiếp nhận (RECEIVED)</option>
                            <option value="PROCESSING" <c:if test="${filterStatus == 'PROCESSING'}">selected</c:if>>Đang xử lý (PROCESSING)</option>
                            <option value="DONE" <c:if test="${filterStatus == 'DONE'}">selected</c:if>>Đã xử lý xong (DONE)</option>
                            <option value="RETURNED" <c:if test="${filterStatus == 'RETURNED'}">selected</c:if>>Đã bàn giao (RETURNED)</option>
                            <option value="REJECTED" <c:if test="${filterStatus == 'REJECTED'}">selected</c:if>>Đã từ chối (REJECTED)</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/staff/returns" class="btn btn-secondary">Xóa bộ lọc</a>
                    </div>
                </form>
            </div>
        </section>

        <section class="card" aria-labelledby="returnsListTitle">
            <div class="card-header">
                <h2 id="returnsListTitle" class="card-title">Danh sách phiếu đổi trả &amp; khiếu nại</h2>
                <span class="badge-parent">Tìm thấy: <c:out value="${totalItems}" /> phiếu</span>
            </div>

            <div class="table-wrap">
                <table class="admin-table">
                    <thead>
                    <tr>
                        <th scope="col">Mã phiếu</th>
                        <th scope="col">Phân loại</th>
                        <th scope="col">Khách hàng</th>
                        <th scope="col">Sản phẩm &amp; Đơn gốc</th>
                        <th scope="col">Lý do &amp; Ghi chú</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col" class="col-actions">Thao tác</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty requests}">
                            <tr>
                                <td colspan="7" class="empty-state">Không có phiếu nào khớp với bộ lọc hiện tại.</td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="req" items="${requests}">
                                <c:url var="detailUrl" value="/staff/returns">
                                    <c:param name="id" value="${req.requestId}" />
                                    <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                    <c:if test="${isAdmin and not empty filterRequestType}"><c:param name="requestType" value="${filterRequestType}" /></c:if>
                                    <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                    <c:if test="${currentPage > 1}"><c:param name="page" value="${currentPage}" /></c:if>
                                </c:url>
                                <tr class="${not empty selectedRequest and selectedRequest.requestId == req.requestId ? 'is-editing' : ''}">
                                    <td class="col-id">
                                        <strong>#<c:out value="${req.requestId}" /></strong>
                                        <div class="user-meta-sub"><c:out value="${requestDates[req.requestId]}" /></div>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${req.requestType == 'WARRANTY'}">
                                                <span class="type-badge type-warranty">Bảo hành</span>
                                            </c:when>
                                            <c:when test="${req.requestType == 'RETURN_COMPLEX'}">
                                                <span class="type-badge type-complex">Khiếu nại / Phức tạp</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="type-badge type-return">Đổi trả cơ bản</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <div class="product-name"><c:out value="${req.customerName}" /></div>
                                        <c:if test="${not empty req.customerPhone}">
                                            <div class="user-meta-sub"><c:out value="${req.customerPhone}" /></div>
                                        </c:if>
                                    </td>
                                    <td class="product-cell">
                                        <div class="product-name"><c:out value="${req.productName}" /></div>
                                        <div class="user-meta-sub">Đơn #<c:out value="${req.orderId}" /> &middot; SL: <c:out value="${req.quantity}" /></div>
                                    </td>
                                    <td>
                                        <div class="wr-issue-excerpt" title="<c:out value='${req.issueDescription}' />">
                                            <c:out value="${req.issueDescription}" />
                                        </div>
                                        <c:if test="${not empty req.resolutionNote}">
                                            <div class="user-meta-sub">Ghi chú: <c:out value="${req.resolutionNote}" /></div>
                                        </c:if>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${req.status == 'RECEIVED'}">
                                                <span class="status-badge wr-st-received"><span class="status-dot" aria-hidden="true"></span>Chờ tiếp nhận</span>
                                            </c:when>
                                            <c:when test="${req.status == 'PROCESSING'}">
                                                <span class="status-badge wr-st-processing"><span class="status-dot" aria-hidden="true"></span>Đang xử lý</span>
                                            </c:when>
                                            <c:when test="${req.status == 'DONE'}">
                                                <span class="status-badge wr-st-done"><span class="status-dot" aria-hidden="true"></span>Đã xử lý xong</span>
                                            </c:when>
                                            <c:when test="${req.status == 'RETURNED'}">
                                                <span class="status-badge wr-st-returned"><span class="status-dot" aria-hidden="true"></span>Đã bàn giao</span>
                                            </c:when>
                                            <c:when test="${req.status == 'REJECTED'}">
                                                <span class="status-badge wr-st-rejected"><span class="status-dot" aria-hidden="true"></span>Đã từ chối</span>
                                            </c:when>
                                        </c:choose>
                                    </td>
                                    <td class="col-actions">
                                        <a href="<c:out value='${detailUrl}' />" class="btn btn-sm btn-edit">Chi tiết</a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>

            <c:if test="${totalPages > 1}">
                <nav class="pagination-bar" aria-label="Phân trang danh sách đổi trả">
                    <div class="pagination-info">
                        Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" /> (Tổng <c:out value="${totalItems}" /> phiếu)
                    </div>
                    <ul class="pagination-list">
                        <c:forEach begin="1" end="${totalPages}" var="pg">
                            <li>
                                <c:choose>
                                    <c:when test="${pg == currentPage}">
                                        <span class="page-link active" aria-current="page"><c:out value="${pg}" /></span>
                                    </c:when>
                                    <c:otherwise>
                                        <c:url var="pageUrl" value="/staff/returns">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${isAdmin and not empty filterRequestType}"><c:param name="requestType" value="${filterRequestType}" /></c:if>
                                            <c:if test="${not empty filterStatus}"><c:param name="status" value="${filterStatus}" /></c:if>
                                            <c:param name="page" value="${pg}" />
                                        </c:url>
                                        <a href="<c:out value='${pageUrl}' />" class="page-link"><c:out value="${pg}" /></a>
                                    </c:otherwise>
                                </c:choose>
                            </li>
                        </c:forEach>
                    </ul>
                </nav>
            </c:if>
        </section>
    </main>
</div>
<script src="${pageContext.request.contextPath}/assets/js/staff-warranty.js?v=1" defer></script>
</body>
</html>
