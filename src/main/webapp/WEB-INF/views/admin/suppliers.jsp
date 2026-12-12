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
    <title>CoreTech - Quản lý Nhà cung cấp</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=5">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="suppliers" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Quản lý Nhà cung cấp</h1>
                <p class="page-subtitle">
                    Quản lý đối tác cung ứng linh kiện/thiết bị và công nợ; dữ liệu đồng bộ trực tiếp với màn hình Nhập kho.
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

        <div class="content-grid">
            <section class="card" aria-labelledby="supplierFormTitle">
                <div class="card-header">
                    <h2 id="supplierFormTitle" class="card-title">
                        <c:choose>
                            <c:when test="${not empty editingSupplier}">Chỉnh sửa Nhà cung cấp #<c:out value="${editingSupplier.supplierId}" /></c:when>
                            <c:otherwise>Thêm Nhà cung cấp mới</c:otherwise>
                        </c:choose>
                    </h2>
                    <c:if test="${not empty editingSupplier}">
                        <span class="mode-badge">Đang chỉnh sửa</span>
                    </c:if>
                </div>

                <div class="card-body">
                    <form method="post" action="${pageContext.request.contextPath}/admin/suppliers" class="admin-form">
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <c:choose>
                            <c:when test="${not empty editingSupplier}">
                                <input type="hidden" name="action" value="update">
                                <input type="hidden" name="supplierId" value="<c:out value='${editingSupplier.supplierId}' />">
                            </c:when>
                            <c:otherwise>
                                <input type="hidden" name="action" value="create">
                            </c:otherwise>
                        </c:choose>

                        <div class="form-group">
                            <label for="supplierName" class="form-label">Tên nhà cung cấp <span class="required-mark">*</span></label>
                            <input type="text"
                                   id="supplierName"
                                   name="supplierName"
                                   class="form-control"
                                   maxlength="150"
                                   required
                                   placeholder="Ví dụ: Công ty TNHH Phân phối TechVN"
                                   value="<c:out value='${not empty editingSupplier ? editingSupplier.supplierName : ""}' />">
                        </div>

                        <div class="form-group">
                            <label for="contactInfo" class="form-label">Thông tin liên hệ (SĐT / Email / Địa chỉ)</label>
                            <input type="text"
                                   id="contactInfo"
                                   name="contactInfo"
                                   class="form-control"
                                   maxlength="255"
                                   placeholder="Ví dụ: 0281234567 - contact@supplier.vn"
                                   value="<c:out value='${not empty editingSupplier ? editingSupplier.contactInfo : ""}' />">
                        </div>

                        <div class="form-group">
                            <label for="debtAmount" class="form-label">Công nợ hiện tại (VNĐ)</label>
                            <input type="number"
                                   id="debtAmount"
                                   name="debtAmount"
                                   class="form-control"
                                   min="0"
                                   step="1"
                                   value="<c:out value='${not empty editingSupplier and not empty editingSupplier.debtAmount ? editingSupplier.debtAmount : 0}' />">
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <c:choose>
                                    <c:when test="${not empty editingSupplier}">Lưu cập nhật</c:when>
                                    <c:otherwise>Thêm nhà cung cấp</c:otherwise>
                                </c:choose>
                            </button>
                            <c:if test="${not empty editingSupplier}">
                                <a href="${pageContext.request.contextPath}/admin/suppliers" class="btn btn-secondary">Hủy sửa</a>
                            </c:if>
                        </div>
                    </form>
                </div>
            </section>

            <section class="card" aria-labelledby="supplierListTitle">
                <div class="card-header">
                    <h2 id="supplierListTitle" class="card-title">Danh sách Nhà cung cấp</h2>
                    <span class="badge-parent">Tổng: <c:out value="${fn:length(suppliers)}" /> đối tác</span>
                </div>

                <div class="card-body">
                    <form method="get" action="${pageContext.request.contextPath}/admin/suppliers" class="supplier-search-row">
                        <label for="sup_kw" class="sr-only">Tìm nhà cung cấp</label>
                        <input type="text"
                               id="sup_kw"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Tìm theo tên nhà cung cấp, SĐT hoặc email..."
                               value="<c:out value='${filterKeyword}' />">
                        <button type="submit" class="btn btn-primary">Tìm</button>
                        <c:if test="${not empty filterKeyword}">
                            <a href="${pageContext.request.contextPath}/admin/suppliers" class="btn btn-secondary">Xóa lọc</a>
                        </c:if>
                    </form>

                    <div class="table-wrap">
                        <table class="admin-table">
                            <thead>
                            <tr>
                                <th scope="col">ID</th>
                                <th scope="col">Nhà cung cấp &amp; Liên hệ</th>
                                <th scope="col" class="price-cell">Công nợ</th>
                                <th scope="col">Phiếu nhập</th>
                                <th scope="col" class="col-actions">Thao tác</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty suppliers}">
                                    <tr>
                                        <td colspan="5" class="empty-state">Chưa có nhà cung cấp nào khớp bộ lọc.</td>
                                    </tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="sp" items="${suppliers}">
                                        <c:url var="editUrl" value="/admin/suppliers">
                                            <c:param name="editId" value="${sp.supplierId}" />
                                            <c:if test="${not empty filterKeyword}">
                                                <c:param name="keyword" value="${filterKeyword}" />
                                            </c:if>
                                        </c:url>
                                        <tr class="${not empty editingSupplier and editingSupplier.supplierId == sp.supplierId ? 'is-editing' : ''}">
                                            <td class="col-id"><strong>#<c:out value="${sp.supplierId}" /></strong></td>
                                            <td class="product-cell">
                                                <div class="product-name"><c:out value="${sp.supplierName}" /></div>
                                                <div class="user-meta-sub">
                                                    <c:out value="${not empty sp.contactInfo ? sp.contactInfo : 'Chưa cập nhật liên hệ'}" />
                                                </div>
                                            </td>
                                            <td class="price-cell">
                                                <fmt:formatNumber value="${not empty sp.debtAmount ? sp.debtAmount : 0}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </td>
                                            <td>
                                                <span class="badge-parent"><c:out value="${sp.receiptCount}" /> phiếu</span>
                                            </td>
                                            <td class="col-actions">
                                                <div class="action-group">
                                                    <a href="<c:out value='${editUrl}' />" class="btn btn-sm btn-edit">Sửa</a>
                                                    <form class="inline-form js-confirm-action-form"
                                                          method="post"
                                                          action="${pageContext.request.contextPath}/admin/suppliers"
                                                          data-confirm-msg="Bạn có chắc chắn muốn xóa nhà cung cấp #<c:out value='${sp.supplierId}' />?">
                                                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                        <input type="hidden" name="action" value="delete">
                                                        <input type="hidden" name="supplierId" value="<c:out value='${sp.supplierId}' />">
                                                        <button type="submit" class="btn btn-sm btn-danger">Xóa</button>
                                                    </form>
                                                </div>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </section>
        </div>
    </main>
</div>
<script src="${pageContext.request.contextPath}/assets/js/reviews.js?v=1" defer></script>
</body>
</html>
