<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Quản lý Mã giảm giá &amp; Voucher | CoreTech Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="promotions" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Quản lý Mã giảm giá &amp; Voucher</h1>
                <p class="page-subtitle">
                    Tạo, chỉnh sửa và kiểm soát hiệu lực các mã khuyến mãi (<code>Promotions</code>) áp dụng trực tiếp khi khách thanh toán.
                </p>
            </div>
        </header>

        <!-- Thanh KPI lọc nhanh theo trạng thái hiệu lực -->
        <c:url var="urlAll" value="/admin/promotions" />
        <c:url var="urlActive" value="/admin/promotions"><c:param name="status" value="active" /></c:url>
        <c:url var="urlUpcoming" value="/admin/promotions"><c:param name="status" value="upcoming" /></c:url>
        <c:url var="urlExpired" value="/admin/promotions"><c:param name="status" value="expired" /></c:url>

        <section class="stats-strip stats-strip-4" aria-label="Thống kê nhanh mã khuyến mãi">
            <a href="<c:out value='${urlAll}' />"
               class="stat-card stat-card-link ${filterStatus == 'all' ? 'is-active' : ''}">
                <span class="stat-label">Tổng mã voucher</span>
                <span class="stat-value"><c:out value="${totalCount}" /></span>
            </a>
            <a href="<c:out value='${urlActive}' />"
               class="stat-card stat-card-link ${filterStatus == 'active' ? 'is-active' : ''}">
                <span class="stat-label">Đang hoạt động</span>
                <span class="stat-value accent"><c:out value="${activeCount}" /></span>
            </a>
            <a href="<c:out value='${urlUpcoming}' />"
               class="stat-card stat-card-link ${filterStatus == 'upcoming' ? 'is-active' : ''}">
                <span class="stat-label">Sắp diễn ra</span>
                <span class="stat-value"><c:out value="${upcomingCount}" /></span>
            </a>
            <a href="<c:out value='${urlExpired}' />"
               class="stat-card stat-card-link ${filterStatus == 'expired' ? 'is-active' : ''}">
                <span class="stat-label">Đã hết hạn</span>
                <span class="stat-value stat-value-warning"><c:out value="${expiredCount}" /></span>
            </a>
        </section>

        <!-- Thông báo thành công (PRG) -->
        <c:if test="${param.message == 'created' or param.message == 'updated' or param.message == 'deleted'}">
            <div class="alert alert-success" role="status" aria-live="polite">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span>
                    <c:choose>
                        <c:when test="${param.message == 'created'}">Đã tạo mã khuyến mãi mới thành công.</c:when>
                        <c:when test="${param.message == 'updated'}">Đã cập nhật thông tin mã khuyến mãi thành công.</c:when>
                        <c:when test="${param.message == 'deleted'}">Đã xóa mã khuyến mãi thành công.</c:when>
                    </c:choose>
                </span>
            </div>
        </c:if>

        <!-- Thông báo lỗi -->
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

        <!-- Thanh lọc GET -->
        <section class="card filter-card" aria-label="Bộ lọc mã khuyến mãi">
            <div class="card-body">
                <form class="filter-form" method="get" action="${pageContext.request.contextPath}/admin/promotions">
                    <div class="form-group">
                        <label class="form-label" for="filterKeyword">Tìm theo mã voucher</label>
                        <input id="filterKeyword"
                               type="text"
                               name="keyword"
                               class="form-control"
                               maxlength="50"
                               placeholder="Ví dụ: WELCOME10, GIAM500K..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="filterStatus">Trạng thái hiệu lực</label>
                        <select id="filterStatus" name="status" class="form-select">
                            <option value="all" ${filterStatus == 'all' ? 'selected' : ''}>Tất cả trạng thái</option>
                            <option value="active" ${filterStatus == 'active' ? 'selected' : ''}>Đang hoạt động</option>
                            <option value="upcoming" ${filterStatus == 'upcoming' ? 'selected' : ''}>Sắp diễn ra</option>
                            <option value="expired" ${filterStatus == 'expired' ? 'selected' : ''}>Đã hết hạn</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc dữ liệu</button>
                        <a href="${pageContext.request.contextPath}/admin/promotions" class="btn btn-secondary">Xóa lọc</a>
                    </div>
                </form>
            </div>
        </section>

        <!-- Bố cục 2 cột: Form Tạo/Sửa + Bảng danh sách -->
        <div class="workspace-grid">
            <section class="card" aria-labelledby="promoFormHeading">
                <div class="card-header">
                    <h2 id="promoFormHeading" class="card-title">
                        <c:choose>
                            <c:when test="${formMode == 'edit'}">Chỉnh sửa mã #<c:out value="${formPromoId}" /></c:when>
                            <c:otherwise>Thêm mã giảm giá mới</c:otherwise>
                        </c:choose>
                    </h2>
                    <span class="mode-badge ${formMode == 'edit' ? 'mode-edit' : ''}">
                        <c:choose>
                            <c:when test="${formMode == 'edit'}">Đang sửa</c:when>
                            <c:otherwise>Tạo mới</c:otherwise>
                        </c:choose>
                    </span>
                </div>

                <div class="card-body">
                    <form id="promotionForm"
                          method="post"
                          action="${pageContext.request.contextPath}/admin/promotions"
                          novalidate>
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <input type="hidden" name="action" value="${formMode == 'edit' ? 'update' : 'create'}">
                        <c:if test="${formMode == 'edit'}">
                            <input type="hidden" name="promo_id" value="<c:out value='${formPromoId}' />">
                        </c:if>

                        <div class="form-group">
                            <label class="form-label" for="promoCode">
                                Mã voucher <span class="required" aria-hidden="true">*</span>
                            </label>
                            <input id="promoCode"
                                   type="text"
                                   name="code"
                                   class="form-control"
                                   maxlength="30"
                                   required
                                   placeholder="VD: SALE20, GIAM200K"
                                   value="<c:out value='${formCode}' />">
                            <p class="form-hint">3–30 ký tự in hoa, chữ số, dấu gạch ngang (-) hoặc gạch dưới (_).</p>
                            <p id="promoCodeError" class="field-error" role="alert"></p>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="discountType">
                                Loại giảm giá <span class="required" aria-hidden="true">*</span>
                            </label>
                            <select id="discountType" name="discount_type" class="form-select" required>
                                <option value="PERCENT" ${formDiscountType == 'PERCENT' ? 'selected' : ''}>
                                    Phần trăm (% — từ 1 đến 100)
                                </option>
                                <option value="AMOUNT" ${formDiscountType == 'AMOUNT' ? 'selected' : ''}>
                                    Số tiền cố định (VNĐ)
                                </option>
                            </select>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="discountValue">
                                Giá trị giảm <span class="required" aria-hidden="true">*</span>
                            </label>
                            <input id="discountValue"
                                   type="number"
                                   name="discount_value"
                                   class="form-control"
                                   min="1"
                                   step="1"
                                   required
                                   placeholder="VD: 10 (cho 10%) hoặc 500000 (cho 500.000 ₫)"
                                   value="<c:out value='${formDiscountValue}' />">
                            <p id="discountValueHint" class="form-hint">Nếu chọn PERCENT thì tối đa 100; nếu chọn AMOUNT thì nhập số tiền VNĐ.</p>
                            <p id="discountValueError" class="field-error" role="alert"></p>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="startDate">
                                Ngày bắt đầu <span class="required" aria-hidden="true">*</span>
                            </label>
                            <input id="startDate"
                                   type="date"
                                   name="start_date"
                                   class="form-control"
                                   required
                                   value="<c:out value='${formStartDate}' />">
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="endDate">
                                Ngày kết thúc <span class="required" aria-hidden="true">*</span>
                            </label>
                            <input id="endDate"
                                   type="date"
                                   name="end_date"
                                   class="form-control"
                                   required
                                   value="<c:out value='${formEndDate}' />">
                            <p id="dateRangeError" class="field-error" role="alert"></p>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <c:choose>
                                    <c:when test="${formMode == 'edit'}">Lưu thay đổi</c:when>
                                    <c:otherwise>Tạo voucher</c:otherwise>
                                </c:choose>
                            </button>
                            <c:if test="${formMode == 'edit'}">
                                <a href="${pageContext.request.contextPath}/admin/promotions" class="btn btn-secondary">
                                    Hủy sửa
                                </a>
                            </c:if>
                        </div>
                    </form>
                </div>
            </section>

            <!-- Bảng danh sách voucher -->
            <section class="card" aria-labelledby="promoTableHeading">
                <div class="card-header">
                    <h2 id="promoTableHeading" class="card-title">
                        Danh sách mã khuyến mãi (<c:out value="${promotions.size()}" />)
                    </h2>
                </div>

                <div class="table-wrap">
                    <c:choose>
                        <c:when test="${empty promotions}">
                            <div class="empty-state">
                                <p>Chưa có mã khuyến mãi nào khớp điều kiện lọc hiện tại.</p>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <table class="admin-table">
                                <thead>
                                <tr>
                                    <th scope="col" class="col-id">ID</th>
                                    <th scope="col">Mã voucher</th>
                                    <th scope="col">Mức giảm</th>
                                    <th scope="col">Hiệu lực</th>
                                    <th scope="col">Trạng thái</th>
                                    <th scope="col" class="col-num">Đơn dùng</th>
                                    <th scope="col" class="col-actions">Thao tác</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="p" items="${promotions}">
                                    <c:url var="editPromoUrl" value="/admin/promotions">
                                        <c:param name="action" value="edit" />
                                        <c:param name="id" value="${p.promoId}" />
                                    </c:url>
                                    <tr class="${formMode == 'edit' and formPromoId == p.promoId ? 'is-editing' : ''}">
                                        <td class="col-id">#<c:out value="${p.promoId}" /></td>
                                        <td>
                                            <span class="badge-root"><c:out value="${p.code}" /></span>
                                        </td>
                                        <td class="price-cell order-money-emerald">
                                            <c:choose>
                                                <c:when test="${p.discountType == 'PERCENT'}">
                                                    Giảm <fmt:formatNumber value="${p.discountValue}" type="number" maxFractionDigits="0" />%
                                                </c:when>
                                                <c:otherwise>
                                                    Giảm <fmt:formatNumber value="${p.discountValue}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-id">
                                            <c:out value="${startDates[p.promoId]}" /> &rarr; <c:out value="${endDates[p.promoId]}" />
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${p.validityStatus == 'ACTIVE'}">
                                                    <span class="status-badge status-active">Đang hoạt động</span>
                                                </c:when>
                                                <c:when test="${p.validityStatus == 'UPCOMING'}">
                                                    <span class="status-badge order-st-confirmed">Sắp diễn ra</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge status-inactive">Đã hết hạn</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-num">
                                            <span class="count-pill ${p.orderCount > 0 ? 'has-items' : ''}">
                                                <c:out value="${p.orderCount}" />
                                            </span>
                                        </td>
                                        <td class="col-actions">
                                            <div class="action-group">
                                                <a href="<c:out value='${editPromoUrl}' />"
                                                   class="btn btn-sm btn-edit"
                                                   aria-label="Sửa mã <c:out value='${p.code}' />">Sửa</a>
                                                <form class="inline-form js-delete-promo-form"
                                                      method="post"
                                                      action="${pageContext.request.contextPath}/admin/promotions"
                                                      data-promo-code="<c:out value='${p.code}' />">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="delete">
                                                    <input type="hidden" name="promo_id" value="<c:out value='${p.promoId}' />">
                                                    <button type="submit"
                                                            class="btn btn-sm btn-danger"
                                                            <c:if test="${p.orderCount > 0}">title="Mã đã gắn đơn hàng, hệ thống sẽ chặn xóa"</c:if>
                                                            aria-label="Xóa mã <c:out value='${p.code}' />">
                                                        Xóa
                                                    </button>
                                                </form>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </c:otherwise>
                    </c:choose>
                </div>
            </section>
        </div>
    </main>
</div>

<script>
    (function () {
        var form = document.getElementById('promotionForm');
        var codeInput = document.getElementById('promoCode');
        var typeSelect = document.getElementById('discountType');
        var valInput = document.getElementById('discountValue');
        var startInput = document.getElementById('startDate');
        var endInput = document.getElementById('endDate');

        var codeErr = document.getElementById('promoCodeError');
        var valErr = document.getElementById('discountValueError');
        var dateErr = document.getElementById('dateRangeError');

        if (codeInput) {
            codeInput.addEventListener('input', function () {
                codeInput.value = codeInput.value.toUpperCase();
            });
        }

        if (form) {
            form.addEventListener('submit', function (e) {
                var valid = true;
                codeErr.textContent = '';
                valErr.textContent = '';
                dateErr.textContent = '';

                var code = codeInput.value.trim().toUpperCase();
                if (!/^[A-Z0-9_-]{3,30}$/.test(code)) {
                    codeErr.textContent = 'Mã voucher từ 3–30 ký tự (chữ in hoa, số, - hoặc _).';
                    valid = false;
                }

                var num = Number(valInput.value);
                if (!valInput.value || isNaN(num) || num <= 0 || !Number.isInteger(num)) {
                    valErr.textContent = 'Giá trị giảm phải là số nguyên dương lớn hơn 0.';
                    valid = false;
                } else if (typeSelect.value === 'PERCENT' && num > 100) {
                    valErr.textContent = 'Mức giảm theo phần trăm phải từ 1% đến 100%.';
                    valid = false;
                }

                if (!startInput.value || !endInput.value) {
                    dateErr.textContent = 'Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.';
                    valid = false;
                } else if (endInput.value < startInput.value) {
                    dateErr.textContent = 'Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.';
                    valid = false;
                }

                if (!valid) {
                    e.preventDefault();
                }
            });
        }

        var delForms = document.querySelectorAll('.js-delete-promo-form');
        delForms.forEach(function (f) {
            f.addEventListener('submit', function (e) {
                var code = f.getAttribute('data-promo-code') || '';
                if (!window.confirm('Bạn có chắc muốn xóa mã khuyến mãi "' + code + '"?')) {
                    e.preventDefault();
                }
            });
        });
    })();
</script>
</body>
</html>
