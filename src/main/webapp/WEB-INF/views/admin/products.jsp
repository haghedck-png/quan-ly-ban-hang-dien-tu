<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN" />
<c:set var="isEdit" value="${formMode == 'edit'}" />
<c:url var="defaultProductImg" value="/assets/images/products/default-product.svg" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Quản lý sản phẩm</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css?v=2">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="products" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Quản lý sản phẩm</h1>
                <p class="page-subtitle">Thêm, cập nhật, lọc theo danh mục/trạng thái, điều chỉnh tồn kho và bật/tắt trạng thái bán cho sản phẩm CoreTech.</p>
            </div>
        </header>

        <!-- Thông báo thành công (PRG) -->
        <c:if test="${param.message == 'created' or param.message == 'updated' or param.message == 'toggled' or param.message == 'deleted'}">
            <div class="alert alert-success" role="status" aria-live="polite">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path>
                    <polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
                <span>
                    <c:choose>
                        <c:when test="${param.message == 'created'}">Thêm sản phẩm thành công.</c:when>
                        <c:when test="${param.message == 'updated'}">Cập nhật sản phẩm thành công.</c:when>
                        <c:when test="${param.message == 'toggled'}">Cập nhật trạng thái bán sản phẩm thành công.</c:when>
                        <c:when test="${param.message == 'deleted'}">Xóa sản phẩm thành công.</c:when>
                    </c:choose>
                </span>
            </div>
        </c:if>

        <!-- Thông báo lỗi từ server -->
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

        <!-- Thanh lọc & tìm kiếm (GET) -->
        <section class="card filter-card" aria-label="Bộ lọc sản phẩm">
            <div class="card-body">
                <form class="filter-form" method="get" action="${pageContext.request.contextPath}/admin/products">
                    <div class="filter-field">
                        <label for="filter_keyword" class="form-label">Tìm theo tên hoặc thông số</label>
                        <input type="text"
                               id="filter_keyword"
                               name="keyword"
                               class="form-control"
                               placeholder="Ví dụ: iPhone, RTX 4060, RAM 16GB..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-field">
                        <label for="filter_category" class="form-label">Danh mục</label>
                        <select id="filter_category" name="categoryId" class="form-control">
                            <option value="">-- Tất cả danh mục --</option>
                            <c:forEach var="cat" items="${categories}">
                                <c:set var="catIdStr">${cat.categoryId}</c:set>
                                <option value="<c:out value='${cat.categoryId}' />"
                                        <c:if test="${filterCategoryId eq catIdStr}">selected</c:if>>
                                    <c:if test="${not empty cat.parentId}">↳ </c:if><c:out value="${cat.categoryName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-field">
                        <label for="filter_status" class="form-label">Trạng thái</label>
                        <select id="filter_status" name="status" class="form-control">
                            <option value="all" <c:if test="${filterStatus == 'all'}">selected</c:if>>Tất cả</option>
                            <option value="available" <c:if test="${filterStatus == 'available'}">selected</c:if>>Đang bán</option>
                            <option value="unavailable" <c:if test="${filterStatus == 'unavailable'}">selected</c:if>>Ngừng bán</option>
                            <option value="out_of_stock" <c:if test="${filterStatus == 'out_of_stock'}">selected</c:if>>Hết hàng</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-secondary">Đặt lại</a>
                    </div>
                </form>
            </div>
        </section>

        <div class="crud-grid">
            <!-- Form Thêm / Sửa sản phẩm -->
            <section class="card" aria-labelledby="productFormTitle">
                <div class="card-header">
                    <h2 id="productFormTitle" class="card-title">
                        <c:choose>
                            <c:when test="${isEdit}">
                                Cập nhật sản phẩm #<c:out value="${formProductId}" />
                            </c:when>
                            <c:otherwise>
                                Thêm sản phẩm mới
                            </c:otherwise>
                        </c:choose>
                    </h2>
                    <span class="mode-badge ${isEdit ? 'edit' : ''}">
                        <c:out value="${isEdit ? 'Đang sửa' : 'Thêm mới'}" />
                    </span>
                </div>

                <div class="card-body">
                    <form id="productForm" method="post"
                          action="${pageContext.request.contextPath}/admin/products" novalidate>
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
                        <c:if test="${isEdit}">
                            <input type="hidden" name="product_id" value="<c:out value='${formProductId}' />">
                        </c:if>

                        <div class="form-group">
                            <label for="product_name" class="form-label">
                                Tên sản phẩm <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <input type="text"
                                   id="product_name"
                                   name="product_name"
                                   class="form-control"
                                   required
                                   maxlength="200"
                                   autocomplete="off"
                                   placeholder="Ví dụ: Laptop ASUS ROG Strix G16"
                                   aria-describedby="productNameHint productNameError"
                                   aria-invalid="false"
                                   value="<c:out value='${formProductName}' />">
                            <div id="productNameError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="productNameHint" class="field-hint">Từ 2 đến 200 ký tự, không trùng tên sản phẩm khác.</div>
                        </div>

                        <div class="form-group">
                            <label for="category_id" class="form-label">
                                Danh mục <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <select id="category_id"
                                    name="category_id"
                                    class="form-control"
                                    required
                                    aria-describedby="categoryIdError"
                                    aria-invalid="false">
                                <option value="">-- Chọn danh mục --</option>
                                <c:forEach var="cat" items="${categories}">
                                    <c:set var="catOptionId">${cat.categoryId}</c:set>
                                    <option value="<c:out value='${cat.categoryId}' />"
                                            <c:if test="${formCategoryId eq catOptionId}">selected</c:if>>
                                        <c:if test="${not empty cat.parentId}">↳ </c:if><c:out value="${cat.categoryName}" />
                                    </option>
                                </c:forEach>
                            </select>
                            <div id="categoryIdError" class="field-error" role="alert" aria-live="polite"></div>
                        </div>

                        <div class="form-row-2">
                            <div class="form-group">
                                <label for="price" class="form-label">
                                    Giá bán (VNĐ) <span class="required-mark" aria-hidden="true">*</span>
                                </label>
                                <input type="number"
                                       id="price"
                                       name="price"
                                       class="form-control"
                                       required
                                       min="0"
                                       max="999999999999"
                                       step="1"
                                       placeholder="Ví dụ: 15990000"
                                       aria-describedby="priceError"
                                       aria-invalid="false"
                                       value="<c:out value='${formPrice}' />">
                                <div id="priceError" class="field-error" role="alert" aria-live="polite"></div>
                            </div>

                            <div class="form-group">
                                <label for="stock_quantity" class="form-label">
                                    Tồn kho <span class="required-mark" aria-hidden="true">*</span>
                                </label>
                                <input type="number"
                                       id="stock_quantity"
                                       name="stock_quantity"
                                       class="form-control"
                                       required
                                       min="0"
                                       step="1"
                                       placeholder="Ví dụ: 10"
                                       aria-describedby="stockError"
                                       aria-invalid="false"
                                       value="<c:out value='${not empty formStockQuantity ? formStockQuantity : 0}' />">
                                <div id="stockError" class="field-error" role="alert" aria-live="polite"></div>
                            </div>
                        </div>

                        <div class="form-group">
                            <label for="specs" class="form-label">Thông số kỹ thuật</label>
                            <textarea id="specs"
                                      name="specs"
                                      class="form-control form-textarea"
                                      maxlength="500"
                                      placeholder="Ví dụ: Core i7 | RAM 16GB | SSD 512GB | RTX 4060"
                                      aria-describedby="specsHint specsError"
                                      aria-invalid="false"><c:out value="${formSpecs}" /></textarea>
                            <div id="specsError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="specsHint" class="field-hint">Tùy chọn, tối đa 500 ký tự.</div>
                        </div>

                        <c:set var="formImageLower" value="${fn:toLowerCase(formImageUrl)}" />
                        <c:choose>
                            <c:when test="${not empty formImageUrl and (fn:startsWith(formImageLower, 'https://') or fn:startsWith(formImageLower, 'http://'))}">
                                <c:set var="previewImgSrc" value="${formImageUrl}" />
                            </c:when>
                            <c:when test="${not empty formImageUrl and fn:startsWith(formImageUrl, '/assets/images/')}">
                                <c:url var="previewImgSrc" value="${formImageUrl}" />
                            </c:when>
                            <c:otherwise>
                                <c:set var="previewImgSrc" value="${defaultProductImg}" />
                            </c:otherwise>
                        </c:choose>
                        <div class="form-group">
                            <label for="imageUrl" class="form-label">Link hình ảnh (URL)</label>
                            <input type="text"
                                   id="imageUrl"
                                   name="imageUrl"
                                   class="form-control"
                                   maxlength="500"
                                   autocomplete="off"
                                   placeholder="https://... hoặc /assets/images/products/..."
                                   aria-describedby="imageUrlHint imageUrlError"
                                   aria-invalid="false"
                                   value="<c:out value='${formImageUrl}' />">
                            <div id="imageUrlError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="imageUrlHint" class="field-hint">Tùy chọn (tối đa 500 ký tự). Chỉ chấp nhận link https://, http:// hoặc /assets/images/. Để trống sẽ dùng ảnh mặc định.</div>
                            <div class="image-preview-card" aria-label="Xem trước hình ảnh sản phẩm">
                                <div class="image-preview-frame">
                                    <img id="imageUrlPreview"
                                         src="<c:out value='${previewImgSrc}' />"
                                         alt="<c:out value='${not empty formProductName ? formProductName : "Xem trước ảnh sản phẩm"}' />"
                                         class="image-preview-img"
                                         referrerpolicy="no-referrer"
                                         loading="lazy"
                                         onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                                </div>
                                <div class="image-preview-meta">
                                    <span class="image-preview-title">Xem trước hình ảnh</span>
                                    <span id="imagePreviewStatus" class="image-preview-status">
                                        <c:out value="${not empty formImageUrl ? 'Đang hiển thị ảnh từ đường dẫn đã nhập.' : 'Đang dùng ảnh mặc định CoreTech.'}" />
                                    </span>
                                </div>
                            </div>
                        </div>

                        <div class="form-group">
                            <label class="checkbox-row" for="is_available">
                                <input type="checkbox"
                                       id="is_available"
                                       name="is_available"
                                       value="true"
                                       <c:if test="${formIsAvailable}">checked</c:if>>
                                <span>Đang mở bán (hiển thị cho khách hàng)</span>
                            </label>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <c:out value="${isEdit ? 'Lưu cập nhật' : 'Thêm sản phẩm'}" />
                            </button>
                            <c:if test="${isEdit}">
                                <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-secondary">
                                    Hủy
                                </a>
                            </c:if>
                        </div>
                    </form>
                </div>
            </section>

            <!-- Bảng danh sách sản phẩm + phân trang -->
            <section class="card" aria-labelledby="productListTitle">
                <div class="card-header">
                    <h2 id="productListTitle" class="card-title">Danh sách sản phẩm</h2>
                    <span class="badge-parent">
                        Tìm thấy: <c:out value="${totalItems}" /> sản phẩm
                    </span>
                </div>

                <div class="table-wrap">
                    <table class="admin-table">
                        <caption class="sr-only">Danh sách sản phẩm điện tử CoreTech kèm danh mục, giá bán, tồn kho và trạng thái</caption>
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Ảnh</th>
                            <th scope="col">Sản phẩm</th>
                            <th scope="col">Danh mục</th>
                            <th scope="col">Giá bán</th>
                            <th scope="col" class="col-num">Tồn kho</th>
                            <th scope="col">Trạng thái</th>
                            <th scope="col" class="col-actions">Thao tác</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty products}">
                                <tr>
                                    <td colspan="8" class="empty-state">
                                        Không tìm thấy sản phẩm phù hợp với điều kiện lọc hiện tại.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="p" items="${products}">
                                    <c:set var="pImgLower" value="${fn:toLowerCase(p.imageUrl)}" />
                                    <c:choose>
                                        <c:when test="${not empty p.imageUrl and (fn:startsWith(pImgLower, 'https://') or fn:startsWith(pImgLower, 'http://'))}">
                                            <c:set var="prodImgSrc" value="${p.imageUrl}" />
                                        </c:when>
                                        <c:when test="${not empty p.imageUrl and fn:startsWith(p.imageUrl, '/assets/')}">
                                            <c:url var="prodImgSrc" value="${p.imageUrl}" />
                                        </c:when>
                                        <c:otherwise>
                                            <c:set var="prodImgSrc" value="${defaultProductImg}" />
                                        </c:otherwise>
                                    </c:choose>
                                    <tr class="${isEdit and p.productId == formProductId ? 'is-editing' : ''}">
                                        <td class="col-id">#<c:out value="${p.productId}" /></td>
                                        <td class="col-thumb">
                                            <div class="admin-prod-thumb-wrap">
                                                <img src="<c:out value='${prodImgSrc}' />"
                                                     alt="<c:out value='${p.productName}' />"
                                                     class="admin-prod-thumb"
                                                     referrerpolicy="no-referrer"
                                                     loading="lazy"
                                                     onerror="this.onerror=null;this.src='<c:out value="${defaultProductImg}" />';">
                                            </div>
                                        </td>
                                        <td class="product-cell">
                                            <div class="product-name">
                                                <c:out value="${p.productName}" />
                                            </div>
                                            <c:if test="${not empty p.specs}">
                                                <div class="product-specs" title="<c:out value='${p.specs}' />">
                                                    <c:out value="${p.specs}" />
                                                </div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <span class="badge-parent">
                                                <c:out value="${p.categoryName}" />
                                            </span>
                                        </td>
                                        <td class="price-cell">
                                            <fmt:formatNumber value="${p.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                        </td>
                                        <td class="col-num">
                                            <span class="count-pill ${p.stockQuantity > 0 ? 'has-items' : ''}">
                                                <c:out value="${p.stockQuantity}" />
                                            </span>
                                        </td>
                                        <td>
                                            <div class="status-stack">
                                                <c:choose>
                                                    <c:when test="${not p.available}">
                                                        <span class="status-badge status-unavailable">Ngừng bán</span>
                                                    </c:when>
                                                    <c:when test="${p.stockQuantity == 0}">
                                                        <span class="status-badge status-out-of-stock">Hết hàng</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="status-badge status-available">Đang bán</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>
                                        </td>
                                        <td class="col-actions">
                                            <div class="action-group">
                                                <c:url var="editUrl" value="/admin/products">
                                                    <c:param name="action" value="edit" />
                                                    <c:param name="id" value="${p.productId}" />
                                                    <c:if test="${not empty filterKeyword}">
                                                        <c:param name="keyword" value="${filterKeyword}" />
                                                    </c:if>
                                                    <c:if test="${not empty filterCategoryId}">
                                                        <c:param name="categoryId" value="${filterCategoryId}" />
                                                    </c:if>
                                                    <c:if test="${filterStatus != 'all'}">
                                                        <c:param name="status" value="${filterStatus}" />
                                                    </c:if>
                                                    <c:if test="${currentPage > 1}">
                                                        <c:param name="page" value="${currentPage}" />
                                                    </c:if>
                                                </c:url>
                                                <a href="<c:out value='${editUrl}' />"
                                                   class="btn btn-sm btn-edit"
                                                   aria-label="Sửa sản phẩm <c:out value='${p.productName}' />">Sửa</a>

                                                <form class="inline-form"
                                                      method="post"
                                                      action="${pageContext.request.contextPath}/admin/products">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="toggle">
                                                    <input type="hidden" name="product_id" value="<c:out value='${p.productId}' />">
                                                    <button type="submit"
                                                            class="btn btn-sm ${p.available ? 'btn-toggle-off' : 'btn-toggle-on'}"
                                                            aria-label="${p.available ? 'Ngừng bán' : 'Mở bán lại'} sản phẩm <c:out value='${p.productName}' />">
                                                        <c:out value="${p.available ? 'Ngừng bán' : 'Mở bán lại'}" />
                                                    </button>
                                                </form>

                                                <form class="inline-form delete-product-form"
                                                      method="post"
                                                      action="${pageContext.request.contextPath}/admin/products"
                                                      data-product-name="<c:out value='${p.productName}' />">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="delete">
                                                    <input type="hidden" name="product_id" value="<c:out value='${p.productId}' />">
                                                    <button type="submit"
                                                            class="btn btn-sm btn-danger"
                                                            aria-label="Xóa sản phẩm <c:out value='${p.productName}' />">
                                                        Xóa
                                                    </button>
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

                <!-- Phân trang giữ nguyên điều kiện lọc -->
                <c:if test="${totalPages > 1}">
                    <nav class="pagination-bar" aria-label="Phân trang danh sách sản phẩm">
                        <div class="pagination-info">
                            Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                            (Tổng <c:out value="${totalItems}" /> sản phẩm)
                        </div>
                        <ul class="pagination-list">
                            <li>
                                <c:choose>
                                    <c:when test="${currentPage > 1}">
                                        <c:url var="prevUrl" value="/admin/products">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                            <c:if test="${filterStatus != 'all'}"><c:param name="status" value="${filterStatus}" /></c:if>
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
                                            <c:url var="pageUrl" value="/admin/products">
                                                <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                                <c:if test="${filterStatus != 'all'}"><c:param name="status" value="${filterStatus}" /></c:if>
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
                                        <c:url var="nextUrl" value="/admin/products">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterCategoryId}"><c:param name="categoryId" value="${filterCategoryId}" /></c:if>
                                            <c:if test="${filterStatus != 'all'}"><c:param name="status" value="${filterStatus}" /></c:if>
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
        </div>
    </main>
</div>

<script>
    (function () {
        var form = document.getElementById('productForm');
        var nameInput = document.getElementById('product_name');
        var categoryInput = document.getElementById('category_id');
        var priceInput = document.getElementById('price');
        var stockInput = document.getElementById('stock_quantity');
        var specsInput = document.getElementById('specs');
        var imageUrlInput = document.getElementById('imageUrl');
        var imagePreview = document.getElementById('imageUrlPreview');
        var imagePreviewStatus = document.getElementById('imagePreviewStatus');

        var nameError = document.getElementById('productNameError');
        var categoryError = document.getElementById('categoryIdError');
        var priceError = document.getElementById('priceError');
        var stockError = document.getElementById('stockError');
        var specsError = document.getElementById('specsError');
        var imageUrlError = document.getElementById('imageUrlError');
        var serverErrorAlert = document.getElementById('serverErrorAlert');

        var contextPath = '<c:out value="${pageContext.request.contextPath}" />';
        var defaultImgUrl = '<c:out value="${defaultProductImg}" />';

        if (serverErrorAlert) {
            serverErrorAlert.focus();
        }

        function setFieldError(inputEl, errorEl, message) {
            if (message) {
                inputEl.classList.add('is-invalid');
                inputEl.setAttribute('aria-invalid', 'true');
                errorEl.textContent = message;
                errorEl.classList.add('visible');
                return false;
            }
            inputEl.classList.remove('is-invalid');
            inputEl.setAttribute('aria-invalid', 'false');
            errorEl.textContent = '';
            errorEl.classList.remove('visible');
            return true;
        }

        function validateName() {
            var val = nameInput.value.trim();
            if (val.length === 0) {
                return setFieldError(nameInput, nameError, 'Vui lòng nhập tên sản phẩm.');
            }
            if (val.length < 2 || val.length > 200) {
                return setFieldError(nameInput, nameError, 'Tên sản phẩm phải từ 2 đến 200 ký tự.');
            }
            return setFieldError(nameInput, nameError, '');
        }

        function validateCategory() {
            if (!categoryInput.value || categoryInput.value.trim() === '') {
                return setFieldError(categoryInput, categoryError, 'Vui lòng chọn danh mục sản phẩm.');
            }
            return setFieldError(categoryInput, categoryError, '');
        }

        function validatePrice() {
            var val = priceInput.value.trim();
            if (!/^\d{1,12}$/.test(val)) {
                return setFieldError(priceInput, priceError, 'Giá bán phải là số nguyên không âm (tối đa 12 chữ số).');
            }
            return setFieldError(priceInput, priceError, '');
        }

        function validateStock() {
            var val = stockInput.value.trim();
            if (!/^\d+$/.test(val) || Number(val) > 2147483647) {
                return setFieldError(stockInput, stockError, 'Số lượng tồn kho phải là số nguyên lớn hơn hoặc bằng 0.');
            }
            return setFieldError(stockInput, stockError, '');
        }

        function validateSpecs() {
            var val = specsInput.value.trim();
            if (val.length > 500) {
                return setFieldError(specsInput, specsError, 'Thông số kỹ thuật tối đa 500 ký tự.');
            }
            return setFieldError(specsInput, specsError, '');
        }

        function isAllowedImageUrl(val) {
            if (!val) return true;
            if (val.length > 500) return false;
            if (/[\s"'<>]/.test(val)) return false;
            var lower = val.toLowerCase();
            if (lower.indexOf('https://') === 0 && val.length > 8) return true;
            if (lower.indexOf('http://') === 0 && val.length > 7) return true;
            if (val.indexOf('/assets/images/') === 0 && val.length > 15 && val.indexOf('..') === -1 && val.indexOf('\\') === -1) {
                return true;
            }
            return false;
        }

        function validateImageUrl() {
            if (!imageUrlInput) return true;
            var val = imageUrlInput.value.trim();
            if (val.length > 500) {
                return setFieldError(imageUrlInput, imageUrlError, 'Link hình ảnh tối đa 500 ký tự.');
            }
            if (val.length > 0 && !isAllowedImageUrl(val)) {
                return setFieldError(imageUrlInput, imageUrlError,
                    'Link hình ảnh không hợp lệ. Chỉ chấp nhận URL bắt đầu bằng https://, http:// hoặc /assets/images/.');
            }
            return setFieldError(imageUrlInput, imageUrlError, '');
        }

        function updateImagePreview() {
            if (!imageUrlInput || !imagePreview) return;
            var val = imageUrlInput.value.trim();
            if (!val) {
                imagePreview.onerror = null;
                imagePreview.src = defaultImgUrl;
                if (imagePreviewStatus) imagePreviewStatus.textContent = 'Đang dùng ảnh mặc định CoreTech.';
                return;
            }
            if (!isAllowedImageUrl(val)) {
                imagePreview.onerror = null;
                imagePreview.src = defaultImgUrl;
                if (imagePreviewStatus) imagePreviewStatus.textContent = 'Link không hợp lệ — lùi về ảnh mặc định.';
                return;
            }
            var resolved = val.indexOf('/assets/images/') === 0 ? (contextPath + val) : val;
            imagePreview.onerror = function () {
                imagePreview.onerror = null;
                imagePreview.src = defaultImgUrl;
                if (imagePreviewStatus) imagePreviewStatus.textContent = 'Không tải được ảnh từ URL — đang hiển thị ảnh mặc định.';
            };
            imagePreview.src = resolved;
            if (imagePreviewStatus) imagePreviewStatus.textContent = 'Đang xem trước ảnh từ đường dẫn đã nhập.';
        }

        if (form) {
            nameInput.addEventListener('input', function () {
                if (nameInput.classList.contains('is-invalid')) validateName();
            });
            categoryInput.addEventListener('change', function () {
                if (categoryInput.classList.contains('is-invalid')) validateCategory();
            });
            priceInput.addEventListener('input', function () {
                if (priceInput.classList.contains('is-invalid')) validatePrice();
            });
            stockInput.addEventListener('input', function () {
                if (stockInput.classList.contains('is-invalid')) validateStock();
            });
            specsInput.addEventListener('input', function () {
                if (specsInput.classList.contains('is-invalid')) validateSpecs();
            });
            if (imageUrlInput) {
                imageUrlInput.addEventListener('input', function () {
                    updateImagePreview();
                    if (imageUrlInput.classList.contains('is-invalid')) validateImageUrl();
                });
            }

            form.addEventListener('submit', function (event) {
                var okName = validateName();
                var okCat = validateCategory();
                var okPrice = validatePrice();
                var okStock = validateStock();
                var okSpecs = validateSpecs();
                var okImage = validateImageUrl();

                if (!okName || !okCat || !okPrice || !okStock || !okSpecs || !okImage) {
                    event.preventDefault();
                    if (!okName) nameInput.focus();
                    else if (!okCat) categoryInput.focus();
                    else if (!okPrice) priceInput.focus();
                    else if (!okStock) stockInput.focus();
                    else if (!okSpecs) specsInput.focus();
                    else if (imageUrlInput) imageUrlInput.focus();
                }
            });
        }

        var deleteForms = document.querySelectorAll('.delete-product-form');
        for (var i = 0; i < deleteForms.length; i++) {
            deleteForms[i].addEventListener('submit', function (event) {
                var prodName = this.getAttribute('data-product-name') || 'này';
                if (!window.confirm('Bạn có chắc chắn muốn xóa sản phẩm "' + prodName + '" không?')) {
                    event.preventDefault();
                }
            });
        }
    })();
</script>
</body>
</html>
