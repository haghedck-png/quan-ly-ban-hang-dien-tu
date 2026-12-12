<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Kiểm duyệt Đánh giá sản phẩm</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=4">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="reviews" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Kiểm duyệt Đánh giá sản phẩm</h1>
                <p class="page-subtitle">
                    Theo dõi phản hồi từ khách hàng đã mua hàng và gỡ bỏ các đánh giá vi phạm tiêu chuẩn cộng đồng.
                </p>
            </div>
        </header>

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

        <section class="card filter-card" aria-label="Bộ lọc đánh giá sản phẩm">
            <div class="card-body">
                <form class="review-filter-form" method="get" action="${pageContext.request.contextPath}/admin/reviews">
                    <div class="filter-field">
                        <label for="rv_keyword" class="form-label">Tìm theo sản phẩm, khách hàng hoặc nội dung</label>
                        <input type="text"
                               id="rv_keyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Ví dụ: iPhone, Nguyễn Văn An, mượt..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-field">
                        <label for="rv_rating" class="form-label">Số sao</label>
                        <select id="rv_rating" name="rating" class="form-control">
                            <option value="">-- Tất cả mức sao --</option>
                            <option value="5" <c:if test="${filterRating == '5'}">selected</c:if>>5 sao</option>
                            <option value="4" <c:if test="${filterRating == '4'}">selected</c:if>>4 sao</option>
                            <option value="3" <c:if test="${filterRating == '3'}">selected</c:if>>3 sao</option>
                            <option value="2" <c:if test="${filterRating == '2'}">selected</c:if>>2 sao</option>
                            <option value="1" <c:if test="${filterRating == '1'}">selected</c:if>>1 sao</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/admin/reviews" class="btn btn-secondary">Xóa bộ lọc</a>
                    </div>
                </form>
            </div>
        </section>

        <section class="card" aria-labelledby="adminReviewsTableTitle">
            <div class="card-header">
                <h2 id="adminReviewsTableTitle" class="card-title">Danh sách đánh giá toàn hệ thống</h2>
                <span class="badge-parent">Tổng: <c:out value="${totalReviews}" /> đánh giá</span>
            </div>

            <div class="table-wrap">
                <table class="admin-table">
                    <thead>
                    <tr>
                        <th scope="col">ID</th>
                        <th scope="col">Sản phẩm</th>
                        <th scope="col">Khách hàng</th>
                        <th scope="col">Đánh giá</th>
                        <th scope="col">Nội dung nhận xét</th>
                        <th scope="col">Ngày gửi</th>
                        <th scope="col" class="col-actions">Thao tác</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty reviews}">
                            <tr>
                                <td colspan="7" class="empty-state">
                                    Không có đánh giá nào khớp với bộ lọc hiện tại.
                                </td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="rv" items="${reviews}">
                                <c:url var="prodUrl" value="/product-detail">
                                    <c:param name="id" value="${rv.productId}" />
                                </c:url>
                                <tr>
                                    <td class="col-id"><strong>#<c:out value="${rv.reviewId}" /></strong></td>
                                    <td class="product-cell">
                                        <a href="<c:out value='${prodUrl}' />" class="admin-inline-link" target="_blank" rel="noopener">
                                            <c:out value="${rv.productName}" />
                                        </a>
                                        <div class="user-meta-sub">SP #<c:out value="${rv.productId}" /></div>
                                    </td>
                                    <td>
                                        <div class="product-name"><c:out value="${rv.reviewerName}" /></div>
                                        <c:if test="${not empty rv.reviewerUsername}">
                                            <div class="user-meta-sub">@<c:out value="${rv.reviewerUsername}" /></div>
                                        </c:if>
                                    </td>
                                    <td>
                                        <span class="admin-rating-badge" aria-label="<c:out value='${rv.rating}' /> trên 5 sao">
                                            <span class="admin-star-glyph" aria-hidden="true">&#9733;</span>
                                            <span><c:out value="${rv.rating}" />/5</span>
                                        </span>
                                    </td>
                                    <td>
                                        <div class="review-comment-cell">
                                            <c:out value="${not empty rv.comment ? rv.comment : '—'}" />
                                        </div>
                                    </td>
                                    <td class="num-cell">
                                        <c:out value="${not empty reviewDates[rv.reviewId] ? reviewDates[rv.reviewId] : '—'}" />
                                    </td>
                                    <td class="col-actions">
                                        <form class="inline-form js-confirm-action-form"
                                              method="post"
                                              action="${pageContext.request.contextPath}/admin/reviews"
                                              data-confirm-msg="Bạn có chắc chắn muốn xóa đánh giá #<c:out value='${rv.reviewId}' />?">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                            <input type="hidden" name="action" value="delete">
                                            <input type="hidden" name="reviewId" value="<c:out value='${rv.reviewId}' />">
                                            <button type="submit" class="btn btn-sm btn-danger">Xóa</button>
                                        </form>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </section>
    </main>
</div>
<script src="${pageContext.request.contextPath}/assets/js/reviews.js?v=1" defer></script>
</body>
</html>
