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
    <title>Tư vấn cấu hình PC - CoreTech</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/client.css?v=7">
</head>
<body>
<jsp:include page="_header.jsp">
    <jsp:param name="activeNav" value="consultations" />
</jsp:include>

<main id="main-content" class="client-main" tabindex="-1">
    <div class="container consult-page-container">
        <nav class="breadcrumb" aria-label="Đường dẫn điều hướng">
            <a href="${pageContext.request.contextPath}/home">Trang chủ</a>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span aria-current="page">Tư vấn cấu hình PC</span>
        </nav>

        <div class="page-head-row">
            <div>
                <h1 class="catalog-heading">Tư vấn cấu hình PC &amp; Nâng cấp</h1>
                <p class="catalog-count">
                    Gửi nhu cầu và ngân sách dự kiến — đội ngũ tư vấn CoreTech sẽ đề xuất bộ cấu hình tối ưu từ linh kiện đang sẵn kho.
                </p>
            </div>
            <div class="page-head-actions">
                <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">
                    Xem danh mục sản phẩm
                </a>
            </div>
        </div>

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

        <section class="consult-card" aria-labelledby="consultFormTitle">
            <div class="consult-card-head">
                <h2 id="consultFormTitle" class="consult-section-title">Gửi yêu cầu tư vấn mới</h2>
                <span class="consult-hint-pill">Phản hồi miễn phí 1–1</span>
            </div>

            <form method="post" action="${pageContext.request.contextPath}/consultations" class="consult-form">
                <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                <input type="hidden" name="action" value="create">

                <div class="consult-form-grid">
                    <div class="form-group">
                        <label for="consultPurpose" class="form-label">Nhu cầu sử dụng chính</label>
                        <select id="consultPurpose" name="purpose" class="form-control" required>
                            <c:forEach var="p" items="${purposes}">
                                <option value="<c:out value='${p}' />"
                                        <c:if test="${draftPurpose == p}">selected</c:if>>
                                    <c:out value="${p}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="form-group">
                        <label for="consultBudget" class="form-label">Ngân sách dự kiến (VNĐ)</label>
                        <input type="text"
                               id="consultBudget"
                               name="budget"
                               class="form-control"
                               inputmode="numeric"
                               maxlength="20"
                               placeholder="Ví dụ: 25.000.000"
                               value="<c:out value='${draftBudget}' />"
                               required>
                        <div class="budget-presets" aria-label="Chọn nhanh ngân sách">
                            <button type="button" class="budget-preset-btn js-budget-preset" data-budget="15000000" data-formatted="15.000.000" aria-pressed="false">15tr</button>
                            <button type="button" class="budget-preset-btn js-budget-preset" data-budget="25000000" data-formatted="25.000.000" aria-pressed="false">25tr</button>
                            <button type="button" class="budget-preset-btn js-budget-preset" data-budget="35000000" data-formatted="35.000.000" aria-pressed="false">35tr</button>
                            <button type="button" class="budget-preset-btn js-budget-preset" data-budget="50000000" data-formatted="50.000.000" aria-pressed="false">50tr</button>
                        </div>
                    </div>
                </div>

                <div class="form-group">
                    <label for="consultNote" class="form-label">Mô tả chi tiết nhu cầu (tựa game, phần mềm, màn hình, linh kiện có sẵn...)</label>
                    <textarea id="consultNote"
                              name="note"
                              class="form-control"
                              rows="4"
                              maxlength="1000"
                              placeholder="Ví dụ: Mình cần build bộ PC chơi Valorant / Cyberpunk 2K, làm thêm Premiere nhẹ, đã có sẵn màn hình và chuột phím..."
                              required><c:out value="${draftNote}" /></textarea>
                </div>

                <div class="consult-form-actions">
                    <button type="submit" class="btn btn-primary">Gửi yêu cầu tư vấn</button>
                    <span class="consult-meta-sub">Ngân sách hỗ trợ từ 1.000.000 ₫ đến 500.000.000 ₫.</span>
                </div>
            </form>
        </section>

        <section class="consult-card" aria-labelledby="consultListTitle">
            <div class="consult-card-head">
                <h2 id="consultListTitle" class="consult-section-title">
                    Lịch sử phiếu tư vấn của bạn (<c:out value="${fn:length(consultationRequests)}" />)
                </h2>
            </div>

            <c:choose>
                <c:when test="${empty consultationRequests}">
                    <div class="consult-empty-state">
                        Bạn chưa gửi yêu cầu tư vấn cấu hình nào. Hãy điền thông tin ở khung phía trên để nhận gợi ý từ nhân viên CoreTech.
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="consult-list">
                        <c:forEach var="item" items="${consultationRequests}">
                            <article class="consult-item-card">
                                <div class="consult-item-head">
                                    <div class="consult-item-title-group">
                                        <strong class="consult-item-id">Phiếu #<c:out value="${item.requestId}" /></strong>
                                        <span class="consult-purpose-pill"><c:out value="${item.purpose}" /></span>
                                        <span class="consult-budget-tag">
                                            Ngân sách: <fmt:formatNumber value="${item.budget}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </span>
                                    </div>
                                    <div class="consult-item-status-group">
                                        <c:choose>
                                            <c:when test="${item.status == 'PENDING'}">
                                                <span class="badge badge-order-pending">Chờ tư vấn</span>
                                            </c:when>
                                            <c:when test="${item.status == 'ANSWERED'}">
                                                <span class="badge badge-order-completed">Đã tư vấn</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge badge-consult-closed">Đã đóng</span>
                                            </c:otherwise>
                                        </c:choose>
                                        <span class="consult-meta-sub">Gửi lúc: <c:out value="${createdDates[item.requestId]}" /></span>
                                    </div>
                                </div>

                                <div class="consult-note-box">
                                    <span class="consult-box-label">Yêu cầu của bạn</span>
                                    <p class="consult-multiline-text"><c:out value="${item.note}" /></p>
                                </div>

                                <c:choose>
                                    <c:when test="${not empty item.recommendation}">
                                        <div class="consult-reply-box">
                                            <div class="consult-reply-head">
                                                <span class="consult-box-label consult-reply-label">Cấu hình đề xuất từ CoreTech</span>
                                                <span class="consult-meta-sub">
                                                    <c:if test="${not empty item.staffName}">
                                                        Tư vấn bởi <strong><c:out value="${item.staffName}" /></strong>
                                                    </c:if>
                                                    <c:if test="${not empty updatedDates[item.requestId]}">
                                                        &middot; Cập nhật: <c:out value="${updatedDates[item.requestId]}" />
                                                    </c:if>
                                                </span>
                                            </div>
                                            <p class="consult-multiline-text"><c:out value="${item.recommendation}" /></p>
                                        </div>
                                    </c:when>
                                    <c:when test="${item.status == 'PENDING'}">
                                        <p class="consult-waiting-note">
                                            Nhân viên bán hàng đang tiếp nhận yêu cầu của bạn và sẽ gửi đề xuất cấu hình trong thời gian sớm nhất.
                                        </p>
                                    </c:when>
                                </c:choose>

                                <c:if test="${not item.closed}">
                                    <div class="consult-item-footer">
                                        <form method="post"
                                              action="${pageContext.request.contextPath}/consultations"
                                              class="inline-form js-confirm-form"
                                              data-confirm-msg="Bạn có chắc chắn muốn đóng phiếu tư vấn #<c:out value='${item.requestId}' />?">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                            <input type="hidden" name="action" value="close">
                                            <input type="hidden" name="requestId" value="<c:out value='${item.requestId}' />">
                                            <button type="submit" class="btn btn-sm btn-secondary">Đóng yêu cầu</button>
                                        </form>
                                    </div>
                                </c:if>
                            </article>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</main>

<jsp:include page="_footer.jsp" />
<script src="${pageContext.request.contextPath}/assets/js/consultation.js?v=1" defer></script>
</body>
</html>
