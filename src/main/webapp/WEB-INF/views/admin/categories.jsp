<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="isEdit" value="${formMode == 'edit'}" />
<c:set var="totalCategories" value="${empty categories ? 0 : categories.size()}" />
<c:set var="totalRootCategories" value="${empty rootCategories ? 0 : rootCategories.size()}" />
<c:set var="totalChildCategories" value="${totalCategories - totalRootCategories}" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Quản lý danh mục</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="categories" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Quản lý danh mục</h1>
                <p class="page-subtitle">Tổ chức danh mục sản phẩm CoreTech theo cấu trúc 2 cấp (danh mục gốc và danh mục con).</p>
            </div>
        </header>

        <!-- Tóm tắt nhanh số lượng danh mục -->
        <section class="stats-strip" aria-label="Thống kê danh mục">
            <div class="stat-card">
                <span class="stat-label">Tổng danh mục</span>
                <span class="stat-value"><c:out value="${totalCategories}" /></span>
            </div>
            <div class="stat-card">
                <span class="stat-label">Danh mục gốc</span>
                <span class="stat-value accent"><c:out value="${totalRootCategories}" /></span>
            </div>
            <div class="stat-card">
                <span class="stat-label">Danh mục con</span>
                <span class="stat-value"><c:out value="${totalChildCategories}" /></span>
            </div>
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
                        <c:when test="${param.message == 'created'}">Thêm danh mục thành công.</c:when>
                        <c:when test="${param.message == 'updated'}">Cập nhật danh mục thành công.</c:when>
                        <c:when test="${param.message == 'deleted'}">Xóa danh mục thành công.</c:when>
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

        <div class="crud-grid">
            <!-- Form Thêm / Sửa danh mục -->
            <section class="card" aria-labelledby="categoryFormTitle">
                <div class="card-header">
                    <h2 id="categoryFormTitle" class="card-title">
                        <c:choose>
                            <c:when test="${isEdit}">
                                Cập nhật danh mục #<c:out value="${formCategoryId}" />
                            </c:when>
                            <c:otherwise>
                                Thêm danh mục mới
                            </c:otherwise>
                        </c:choose>
                    </h2>
                    <span class="mode-badge ${isEdit ? 'edit' : ''}">
                        <c:out value="${isEdit ? 'Đang sửa' : 'Thêm mới'}" />
                    </span>
                </div>

                <div class="card-body">
                    <form id="categoryForm" method="post"
                          action="${pageContext.request.contextPath}/admin/categories" novalidate>
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
                        <c:if test="${isEdit}">
                            <input type="hidden" name="category_id" value="<c:out value='${formCategoryId}' />">
                        </c:if>

                        <div class="form-group">
                            <label for="category_name" class="form-label">
                                Tên danh mục <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <input type="text"
                                   id="category_name"
                                   name="category_name"
                                   class="form-control"
                                   required
                                   maxlength="100"
                                   autocomplete="off"
                                   placeholder="Ví dụ: Laptop Gaming"
                                   aria-describedby="categoryNameHint categoryNameError"
                                   aria-invalid="false"
                                   value="<c:out value='${formCategoryName}' />">
                            <div id="categoryNameError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="categoryNameHint" class="field-hint">
                                Từ 2 đến 100 ký tự, không trùng với danh mục khác.
                            </div>
                        </div>

                        <div class="form-group">
                            <label for="parent_id" class="form-label">Danh mục cha</label>
                            <c:choose>
                                <c:when test="${isEdit and formHasChildren}">
                                    <select id="parent_id" class="form-control" disabled
                                            aria-describedby="parentCategoryHint">
                                        <option value="" selected>-- Không có (Danh mục gốc) --</option>
                                    </select>
                                    <input type="hidden" name="parent_id" value="">
                                    <div id="parentCategoryHint" class="field-hint warning">
                                        Danh mục này đang có danh mục con, chỉ được giữ làm danh mục gốc.
                                    </div>
                                </c:when>
                                <c:otherwise>
                                    <select id="parent_id" name="parent_id" class="form-control"
                                            aria-describedby="parentCategoryHint">
                                        <option value="">-- Không có (Danh mục gốc) --</option>
                                        <c:forEach var="root" items="${rootCategories}">
                                            <c:if test="${not isEdit or root.categoryId != formCategoryId}">
                                                <c:set var="rootIdStr">${root.categoryId}</c:set>
                                                <option value="<c:out value='${root.categoryId}' />"
                                                        <c:if test="${formParentId eq rootIdStr}">selected</c:if>>
                                                    <c:out value="${root.categoryName}" />
                                                </option>
                                            </c:if>
                                        </c:forEach>
                                    </select>
                                    <div id="parentCategoryHint" class="field-hint">
                                        Chỉ chọn danh mục gốc hoặc để trống để tạo danh mục gốc mới.
                                    </div>
                                </c:otherwise>
                            </c:choose>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <c:out value="${isEdit ? 'Lưu cập nhật' : 'Thêm danh mục'}" />
                            </button>
                            <c:if test="${isEdit}">
                                <a href="${pageContext.request.contextPath}/admin/categories" class="btn btn-secondary">
                                    Hủy
                                </a>
                            </c:if>
                        </div>
                    </form>
                </div>
            </section>

            <!-- Bảng danh sách danh mục -->
            <section class="card" aria-labelledby="categoryListTitle">
                <div class="card-header">
                    <h2 id="categoryListTitle" class="card-title">Danh sách danh mục</h2>
                    <span class="badge-parent">
                        Tổng: <c:out value="${totalCategories}" /> danh mục
                    </span>
                </div>

                <div class="table-wrap">
                    <table class="admin-table">
                        <caption class="sr-only">Danh sách danh mục sản phẩm CoreTech gồm danh mục gốc và danh mục con</caption>
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Tên danh mục</th>
                            <th scope="col">Danh mục cha</th>
                            <th scope="col" class="col-num">Danh mục con</th>
                            <th scope="col" class="col-num">Sản phẩm</th>
                            <th scope="col" class="col-actions">Thao tác</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty categories}">
                                <tr>
                                    <td colspan="6" class="empty-state">
                                        Chưa có danh mục nào trong hệ thống. Hãy thêm danh mục đầu tiên ở biểu mẫu bên cạnh.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="cat" items="${categories}">
                                    <tr class="${isEdit and cat.categoryId == formCategoryId ? 'is-editing' : ''}">
                                        <td class="col-id">#<c:out value="${cat.categoryId}" /></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${empty cat.parentId}">
                                                    <span class="cat-root-name">
                                                        <c:out value="${cat.categoryName}" />
                                                    </span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="cat-child-wrap">
                                                        <span class="cat-tree-branch" aria-hidden="true">↳</span>
                                                        <span><c:out value="${cat.categoryName}" /></span>
                                                    </span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${empty cat.parentId}">
                                                    <span class="badge-root">Danh mục gốc</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="badge-parent">
                                                        Con của: <c:out value="${cat.parentName}" />
                                                    </span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-num">
                                            <span class="count-pill ${cat.childCount > 0 ? 'has-items' : ''}">
                                                <c:out value="${cat.childCount}" />
                                            </span>
                                        </td>
                                        <td class="col-num">
                                            <span class="count-pill ${cat.productCount > 0 ? 'has-items' : ''}">
                                                <c:out value="${cat.productCount}" />
                                            </span>
                                        </td>
                                        <td class="col-actions">
                                            <div class="action-group">
                                                <c:url var="editCategoryUrl" value="/admin/categories">
                                                    <c:param name="action" value="edit" />
                                                    <c:param name="id" value="${cat.categoryId}" />
                                                </c:url>
                                                <a href="<c:out value='${editCategoryUrl}' />"
                                                   class="btn btn-sm btn-edit"
                                                   aria-label="Sửa danh mục <c:out value='${cat.categoryName}' />">Sửa</a>
                                                <form class="inline-form delete-category-form"
                                                      method="post"
                                                      action="${pageContext.request.contextPath}/admin/categories"
                                                      data-category-name="<c:out value='${cat.categoryName}' />">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                    <input type="hidden" name="action" value="delete">
                                                    <input type="hidden" name="category_id"
                                                           value="<c:out value='${cat.categoryId}' />">
                                                    <button type="submit"
                                                            class="btn btn-sm btn-danger"
                                                            aria-label="Xóa danh mục <c:out value='${cat.categoryName}' />">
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
            </section>
        </div>
    </main>
</div>

<script>
    (function () {
        var form = document.getElementById('categoryForm');
        var nameInput = document.getElementById('category_name');
        var nameError = document.getElementById('categoryNameError');
        var serverErrorAlert = document.getElementById('serverErrorAlert');

        if (serverErrorAlert) {
            serverErrorAlert.focus();
        }

        function setFieldError(message) {
            if (message) {
                nameInput.classList.add('is-invalid');
                nameInput.setAttribute('aria-invalid', 'true');
                nameError.textContent = message;
                nameError.classList.add('visible');
                return false;
            }
            nameInput.classList.remove('is-invalid');
            nameInput.setAttribute('aria-invalid', 'false');
            nameError.textContent = '';
            nameError.classList.remove('visible');
            return true;
        }

        function validateName() {
            var value = nameInput.value.trim();
            if (value.length === 0) {
                return setFieldError('Vui lòng nhập tên danh mục.');
            }
            if (value.length < 2 || value.length > 100) {
                return setFieldError('Tên danh mục phải từ 2 đến 100 ký tự.');
            }
            return setFieldError('');
        }

        if (nameInput && form) {
            nameInput.addEventListener('input', function () {
                if (nameInput.classList.contains('is-invalid')) {
                    validateName();
                }
            });
            form.addEventListener('submit', function (event) {
                if (!validateName()) {
                    event.preventDefault();
                    nameInput.focus();
                }
            });
        }

        var deleteForms = document.querySelectorAll('.delete-category-form');
        for (var i = 0; i < deleteForms.length; i++) {
            deleteForms[i].addEventListener('submit', function (event) {
                var catName = this.getAttribute('data-category-name') || 'này';
                if (!window.confirm('Bạn có chắc chắn muốn xóa danh mục "' + catName + '" không?')) {
                    event.preventDefault();
                }
            });
        }
    })();
</script>
</body>
</html>
