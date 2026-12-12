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
    <title>Bảo hành &amp; Đổi trả - CoreTech</title>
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
            <a href="${pageContext.request.contextPath}/orders">Đơn hàng của tôi</a>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span aria-current="page">Bảo hành &amp; Đổi trả</span>
        </nav>

        <div class="page-head-row">
            <div>
                <h1 class="catalog-heading">Bảo hành &amp; Đổi trả</h1>
                <p class="catalog-count">
                    Theo dõi tiến độ xử lý bảo hành kỹ thuật, đổi trả và khiếu nại cho các đơn hàng đã hoàn tất của
                    <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${fn:length(requests)}" /> phiếu).
                </p>
            </div>
            <a href="${pageContext.request.contextPath}/orders" class="btn btn-secondary">
                Quay lại đơn hàng
            </a>
        </div>

        <c:if test="${not empty successNotice}">
            <div class="alert alert-success" role="status">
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

        <c:if test="${not empty eligibleItem}">
            <section class="order-surface-card warranty-create-card" aria-labelledby="warrantyCreateTitle">
                <div class="warranty-create-head">
                    <div>
                        <h2 id="warrantyCreateTitle" class="order-section-heading">Gửi yêu cầu Bảo hành / Đổi trả mới</h2>
                        <p class="warranty-create-sub">
                            Đơn hàng <strong>#<c:out value="${eligibleItem.orderId}" /></strong> &middot;
                            Sản phẩm: <strong><c:out value="${eligibleItem.productName}" /></strong>
                            (SL: <c:out value="${eligibleItem.quantity}" /> &middot;
                            Đơn giá: <fmt:formatNumber value="${eligibleItem.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫)
                        </p>
                    </div>
                    <a href="${pageContext.request.contextPath}/warranty-requests" class="btn btn-sm btn-secondary">Hủy</a>
                </div>

                <form method="post" action="${pageContext.request.contextPath}/warranty-requests" class="warranty-form">
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                    <input type="hidden" name="orderId" value="<c:out value='${eligibleItem.orderId}' />">
                    <input type="hidden" name="productId" value="<c:out value='${eligibleItem.productId}' />">

                    <div class="warranty-form-group">
                        <label for="wrRequestType" class="form-label">Loại yêu cầu <span class="required-mark">*</span></label>
                        <select id="wrRequestType" name="requestType" class="form-control" required>
                            <option value="WARRANTY">Bảo hành kỹ thuật (Lỗi phần cứng / Sửa chữa — Bộ phận Kỹ thuật xử lý)</option>
                            <option value="RETURN_BASIC">Đổi trả cơ bản (Đổi mới / Trả hàng theo chính sách — Bộ phận Bán hàng xử lý)</option>
                            <option value="RETURN_COMPLEX">Khiếu nại / Đổi trả phức tạp (Tranh chấp / Bồi hoàn đặc biệt — Quản trị viên xử lý)</option>
                        </select>
                    </div>

                    <div class="warranty-form-group">
                        <label for="wrReason" class="form-label">Mô tả chi tiết tình trạng / lý do <span class="required-mark">*</span></label>
                        <textarea id="wrReason"
                                  name="reason"
                                  class="form-control review-textarea"
                                  rows="4"
                                  maxlength="500"
                                  required
                                  placeholder="Mô tả rõ hiện tượng lỗi, thời điểm phát sinh hoặc yêu cầu đổi trả (tối đa 500 ký tự)..."></textarea>
                    </div>

                    <div class="warranty-form-actions">
                        <button type="submit" class="btn btn-primary">Gửi yêu cầu</button>
                        <c:url var="backOrderUrl" value="/orders">
                            <c:param name="id" value="${eligibleItem.orderId}" />
                        </c:url>
                        <a href="<c:out value='${backOrderUrl}' />" class="btn btn-secondary">Quay lại đơn #<c:out value="${eligibleItem.orderId}" /></a>
                    </div>
                </form>
            </section>
        </c:if>

        <c:choose>
            <c:when test="${empty requests}">
                <section class="empty-card" aria-labelledby="emptyWarrantyTitle">
                    <span class="empty-icon-wrap" aria-hidden="true">
                        <svg class="ui-icon" viewBox="0 0 24 24">
                            <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                        </svg>
                    </span>
                    <h2 id="emptyWarrantyTitle">Bạn chưa có phiếu bảo hành hoặc đổi trả nào</h2>
                    <p>Để gửi yêu cầu mới, hãy mở chi tiết một đơn hàng đã <strong>Hoàn tất</strong> và chọn nút <strong>Bảo hành / Đổi trả</strong> ở sản phẩm tương ứng.</p>
                    <div class="empty-actions">
                        <a href="${pageContext.request.contextPath}/orders" class="btn btn-primary">Xem đơn hàng của tôi</a>
                    </div>
                </section>
            </c:when>
            <c:otherwise>
                <section class="order-surface-card orders-list-surface" aria-labelledby="warrantyHistoryHeading">
                    <h2 id="warrantyHistoryHeading" class="order-section-heading">Danh sách phiếu đã gửi</h2>
                    <div class="warranty-cards-list">
                        <c:forEach var="wr" items="${requests}">
                            <c:url var="ordUrl" value="/orders">
                                <c:param name="id" value="${wr.orderId}" />
                            </c:url>
                            <article class="warranty-client-card">
                                <div class="warranty-client-head">
                                    <div class="warranty-client-title-wrap">
                                        <strong class="warranty-client-id">Phiếu #<c:out value="${wr.requestId}" /></strong>
                                        <span class="warranty-client-date"><c:out value="${not empty requestDates[wr.requestId] ? requestDates[wr.requestId] : '—'}" /></span>
                                        <a href="<c:out value='${ordUrl}' />" class="warranty-order-chip">Đơn #<c:out value="${wr.orderId}" /></a>
                                    </div>
                                    <div class="warranty-client-badges">
                                        <c:choose>
                                            <c:when test="${wr.requestType == 'WARRANTY'}">
                                                <span class="badge badge-wr-warranty">Bảo hành kỹ thuật</span>
                                            </c:when>
                                            <c:when test="${wr.requestType == 'RETURN_COMPLEX'}">
                                                <span class="badge badge-wr-complex">Khiếu nại / Phức tạp</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge badge-wr-basic">Đổi trả cơ bản</span>
                                            </c:otherwise>
                                        </c:choose>
                                        <c:choose>
                                            <c:when test="${wr.status == 'RECEIVED'}">
                                                <span class="badge badge-with-dot badge-order-pending"><span class="badge-dot" aria-hidden="true"></span>Đã tiếp nhận</span>
                                            </c:when>
                                            <c:when test="${wr.status == 'PROCESSING'}">
                                                <span class="badge badge-with-dot badge-order-confirmed"><span class="badge-dot" aria-hidden="true"></span>Đang xử lý</span>
                                            </c:when>
                                            <c:when test="${wr.status == 'DONE'}">
                                                <span class="badge badge-with-dot badge-order-shipping"><span class="badge-dot" aria-hidden="true"></span>Đã xử lý xong</span>
                                            </c:when>
                                            <c:when test="${wr.status == 'RETURNED'}">
                                                <span class="badge badge-with-dot badge-order-completed"><span class="badge-dot" aria-hidden="true"></span>Đã bàn giao / Hoàn tất</span>
                                            </c:when>
                                            <c:when test="${wr.status == 'REJECTED'}">
                                                <span class="badge badge-with-dot badge-order-cancelled"><span class="badge-dot" aria-hidden="true"></span>Từ chối</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge badge-category"><c:out value="${wr.status}" /></span>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>

                                <div class="warranty-client-product">
                                    <strong><c:out value="${wr.productName}" /></strong>
                                    <span class="warranty-client-meta">
                                        SL: <c:out value="${wr.quantity}" /> &middot;
                                        Đơn giá: <fmt:formatNumber value="${wr.unitPrice}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                    </span>
                                </div>

                                <div class="warranty-client-body">
                                    <div class="warranty-client-note">
                                        <span class="warranty-note-label">Lý do gửi:</span>
                                        <p><c:out value="${wr.issueDescription}" /></p>
                                    </div>
                                    <c:if test="${not empty wr.resolutionNote}">
                                        <div class="warranty-client-note warranty-store-reply">
                                            <span class="warranty-note-label">Phản hồi từ CoreTech:</span>
                                            <p><c:out value="${wr.resolutionNote}" /></p>
                                        </div>
                                    </c:if>
                                </div>
                            </article>
                        </c:forEach>
                    </div>
                </section>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<jsp:include page="_footer.jsp" />
</body>
</html>
