<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="isEdit" value="${formMode == 'edit'}" />
<c:set var="currentAdminId" value="${sessionScope.currentUser.userId}" />
<c:set var="isEditingSelf" value="${isEdit and formUserId == currentAdminId}" />
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Quản lý người dùng</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="users" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Quản lý người dùng &amp; Phân quyền</h1>
                <p class="page-subtitle">Thêm, sửa tài khoản nhân viên/khách hàng, phân quyền 5 vai trò hệ thống và quản lý trạng thái khóa/hoạt động.</p>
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
                        <c:when test="${param.message == 'created'}">Thêm người dùng mới thành công.</c:when>
                        <c:when test="${param.message == 'updated'}">Cập nhật thông tin người dùng thành công.</c:when>
                        <c:when test="${param.message == 'toggled'}">Cập nhật trạng thái hoạt động tài khoản thành công.</c:when>
                        <c:when test="${param.message == 'deleted'}">Xóa người dùng thành công.</c:when>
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
        <section class="card filter-card" aria-label="Bộ lọc người dùng">
            <div class="card-body">
                <form class="filter-form" method="get" action="${pageContext.request.contextPath}/admin/users">
                    <div class="filter-field">
                        <label for="filter_keyword" class="form-label">Tìm theo tài khoản, họ tên, email, SĐT</label>
                        <input type="text"
                               id="filter_keyword"
                               name="keyword"
                               class="form-control"
                               maxlength="100"
                               placeholder="Ví dụ: sales01, Nguyễn Văn An, @coretech.vn..."
                               value="<c:out value='${filterKeyword}' />">
                    </div>

                    <div class="filter-field">
                        <label for="filter_role" class="form-label">Vai trò</label>
                        <select id="filter_role" name="role" class="form-control">
                            <option value="">-- Tất cả vai trò --</option>
                            <c:forEach var="r" items="${roles}">
                                <option value="<c:out value='${r}' />" <c:if test="${filterRole == r}">selected</c:if>>
                                    <c:out value="${r}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-field">
                        <label for="filter_status" class="form-label">Trạng thái</label>
                        <select id="filter_status" name="status" class="form-control">
                            <option value="all" <c:if test="${filterStatus == 'all'}">selected</c:if>>Tất cả</option>
                            <option value="active" <c:if test="${filterStatus == 'active'}">selected</c:if>>Đang hoạt động</option>
                            <option value="inactive" <c:if test="${filterStatus == 'inactive'}">selected</c:if>>Đã khóa</option>
                        </select>
                    </div>

                    <div class="filter-actions">
                        <button type="submit" class="btn btn-primary">Lọc</button>
                        <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-secondary">Đặt lại</a>
                    </div>
                </form>
            </div>
        </section>

        <div class="crud-grid">
            <!-- Form Thêm / Sửa người dùng -->
            <section class="card" aria-labelledby="userFormTitle">
                <div class="card-header">
                    <h2 id="userFormTitle" class="card-title">
                        <c:choose>
                            <c:when test="${isEdit}">
                                Cập nhật người dùng #<c:out value="${formUserId}" />
                            </c:when>
                            <c:otherwise>
                                Thêm người dùng mới
                            </c:otherwise>
                        </c:choose>
                    </h2>
                    <span class="mode-badge ${isEdit ? 'edit' : ''}">
                        <c:out value="${isEdit ? 'Đang sửa' : 'Thêm mới'}" />
                    </span>
                </div>

                <div class="card-body">
                    <form id="userForm"
                          method="post"
                          action="${pageContext.request.contextPath}/admin/users"
                          data-edit-mode="${isEdit ? 'true' : 'false'}"
                          novalidate>
                        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
                        <c:if test="${isEdit}">
                            <input type="hidden" name="user_id" value="<c:out value='${formUserId}' />">
                        </c:if>

                        <div class="form-group">
                            <label for="username" class="form-label">
                                Tên đăng nhập <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <input type="text"
                                   id="username"
                                   name="username"
                                   class="form-control"
                                   maxlength="50"
                                   autocomplete="off"
                                   placeholder="Ví dụ: sales02, kho02..."
                                   aria-describedby="usernameHint usernameError"
                                   aria-invalid="false"
                                   value="<c:out value='${formUsername}' />"
                                   <c:if test="${isEdit}">readonly</c:if>
                                   <c:if test="${not isEdit}">required</c:if>>
                            <div id="usernameError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="usernameHint" class="field-hint">
                                <c:choose>
                                    <c:when test="${isEdit}">Tên đăng nhập cố định, không thay đổi khi cập nhật.</c:when>
                                    <c:otherwise>3–50 ký tự, chỉ gồm chữ cái, số và dấu gạch dưới (_).</c:otherwise>
                                </c:choose>
                            </div>
                        </div>

                        <div class="form-group">
                            <label for="fullname" class="form-label">
                                Họ và tên <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <input type="text"
                                   id="fullname"
                                   name="fullname"
                                   class="form-control"
                                   required
                                   maxlength="100"
                                   placeholder="Ví dụ: Nguyễn Minh Tuấn"
                                   aria-describedby="fullnameError"
                                   aria-invalid="false"
                                   value="<c:out value='${formFullname}' />">
                            <div id="fullnameError" class="field-error" role="alert" aria-live="polite"></div>
                        </div>

                        <div class="form-row-2">
                            <div class="form-group">
                                <label for="email" class="form-label">Email</label>
                                <input type="email"
                                       id="email"
                                       name="email"
                                       class="form-control"
                                       maxlength="100"
                                       placeholder="ten@coretech.vn"
                                       aria-describedby="emailError"
                                       aria-invalid="false"
                                       value="<c:out value='${formEmail}' />">
                                <div id="emailError" class="field-error" role="alert" aria-live="polite"></div>
                            </div>

                            <div class="form-group">
                                <label for="phone" class="form-label">Số điện thoại</label>
                                <input type="tel"
                                       id="phone"
                                       name="phone"
                                       class="form-control"
                                       maxlength="15"
                                       placeholder="0901234567"
                                       aria-describedby="phoneError"
                                       aria-invalid="false"
                                       value="<c:out value='${formPhone}' />">
                                <div id="phoneError" class="field-error" role="alert" aria-live="polite"></div>
                            </div>
                        </div>

                        <div class="form-group">
                            <label for="role" class="form-label">
                                Vai trò <span class="required-mark" aria-hidden="true">*</span>
                            </label>
                            <c:choose>
                                <c:when test="${isEditingSelf}">
                                    <input type="hidden" name="role" value="ADMIN">
                                    <select id="role" class="form-control" disabled aria-describedby="roleSelfHint">
                                        <option value="ADMIN" selected>ADMIN</option>
                                    </select>
                                    <div id="roleSelfHint" class="field-hint warning">
                                        Không thể tự hạ vai trò ADMIN của tài khoản đang đăng nhập.
                                    </div>
                                </c:when>
                                <c:otherwise>
                                    <select id="role"
                                            name="role"
                                            class="form-control"
                                            required
                                            aria-describedby="roleError"
                                            aria-invalid="false">
                                        <c:forEach var="r" items="${roles}">
                                            <option value="<c:out value='${r}' />" <c:if test="${formRoleName == r}">selected</c:if>>
                                                <c:out value="${r}" />
                                            </option>
                                        </c:forEach>
                                    </select>
                                    <div id="roleError" class="field-error" role="alert" aria-live="polite"></div>
                                </c:otherwise>
                            </c:choose>
                        </div>

                        <div class="form-group">
                            <label for="password" class="form-label">
                                <c:choose>
                                    <c:when test="${isEdit}">Mật khẩu mới</c:when>
                                    <c:otherwise>
                                        Mật khẩu <span class="required-mark" aria-hidden="true">*</span>
                                    </c:otherwise>
                                </c:choose>
                            </label>
                            <input type="password"
                                   id="password"
                                   name="password"
                                   class="form-control"
                                   maxlength="50"
                                   autocomplete="new-password"
                                   placeholder="${isEdit ? 'Để trống nếu giữ nguyên mật khẩu hiện tại' : 'Tối thiểu 6 ký tự'}"
                                   aria-describedby="passwordHint passwordError"
                                   aria-invalid="false"
                                   <c:if test="${not isEdit}">required</c:if>>
                            <div id="passwordError" class="field-error" role="alert" aria-live="polite"></div>
                            <div id="passwordHint" class="field-hint">
                                <c:choose>
                                    <c:when test="${isEdit}">Để trống nếu giữ nguyên mật khẩu hiện tại; nếu đổi phải nhập 6–50 ký tự.</c:when>
                                    <c:otherwise>Từ 6 đến 50 ký tự, được mã hóa BCrypt an toàn.</c:otherwise>
                                </c:choose>
                            </div>
                        </div>

                        <div class="form-group">
                            <c:choose>
                                <c:when test="${isEditingSelf}">
                                    <input type="hidden" name="is_active" value="true">
                                    <label class="checkbox-row" for="is_active_locked">
                                        <input type="checkbox" id="is_active_locked" checked disabled>
                                        <span>Đang hoạt động (không thể tự khóa chính mình)</span>
                                    </label>
                                </c:when>
                                <c:otherwise>
                                    <label class="checkbox-row" for="is_active">
                                        <input type="checkbox"
                                               id="is_active"
                                               name="is_active"
                                               value="true"
                                               <c:if test="${formIsActive}">checked</c:if>>
                                        <span>Kích hoạt tài khoản (cho phép đăng nhập)</span>
                                    </label>
                                </c:otherwise>
                            </c:choose>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">
                                <c:out value="${isEdit ? 'Lưu cập nhật' : 'Thêm người dùng'}" />
                            </button>
                            <c:if test="${isEdit}">
                                <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-secondary">
                                    Hủy
                                </a>
                            </c:if>
                        </div>
                    </form>
                </div>
            </section>

            <!-- Bảng danh sách người dùng + phân trang -->
            <section class="card" aria-labelledby="userListTitle">
                <div class="card-header">
                    <h2 id="userListTitle" class="card-title">Danh sách tài khoản</h2>
                    <span class="badge-parent">
                        Tìm thấy: <c:out value="${totalItems}" /> tài khoản
                    </span>
                </div>

                <div class="table-wrap">
                    <table class="admin-table">
                        <caption class="sr-only">Danh sách tài khoản người dùng CoreTech kèm vai trò, liên hệ và trạng thái</caption>
                        <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Tài khoản &amp; Họ tên</th>
                            <th scope="col">Liên hệ</th>
                            <th scope="col">Vai trò</th>
                            <th scope="col">Trạng thái</th>
                            <th scope="col" class="col-actions">Thao tác</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty users}">
                                <tr>
                                    <td colspan="6" class="empty-state">
                                        Không tìm thấy tài khoản phù hợp với điều kiện lọc hiện tại.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="u" items="${users}">
                                    <c:set var="isCurrentRow" value="${u.userId == currentAdminId}" />
                                    <tr class="${isEdit and u.userId == formUserId ? 'is-editing' : ''}">
                                        <td class="col-id">#<c:out value="${u.userId}" /></td>
                                        <td class="product-cell">
                                            <div class="product-name">
                                                <c:out value="${u.fullname}" />
                                                <c:if test="${isCurrentRow}">
                                                    <span class="self-pill">Bạn</span>
                                                </c:if>
                                            </div>
                                            <div class="user-meta-sub">
                                                @<c:out value="${u.username}" />
                                            </div>
                                        </td>
                                        <td>
                                            <div class="user-meta-sub">
                                                <c:choose>
                                                    <c:when test="${not empty u.email}">
                                                        <c:out value="${u.email}" />
                                                    </c:when>
                                                    <c:otherwise>Chưa có email</c:otherwise>
                                                </c:choose>
                                            </div>
                                            <c:if test="${not empty u.phone}">
                                                <div class="user-meta-sub"><c:out value="${u.phone}" /></div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${u.roleName == 'ADMIN'}">
                                                    <span class="role-badge role-admin">ADMIN</span>
                                                </c:when>
                                                <c:when test="${u.roleName == 'SALES'}">
                                                    <span class="role-badge role-sales">SALES</span>
                                                </c:when>
                                                <c:when test="${u.roleName == 'WAREHOUSE'}">
                                                    <span class="role-badge role-warehouse">WAREHOUSE</span>
                                                </c:when>
                                                <c:when test="${u.roleName == 'TECHNICAL'}">
                                                    <span class="role-badge role-technical">TECHNICAL</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="role-badge role-customer"><c:out value="${u.roleName}" /></span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${u.isActive}">
                                                    <span class="status-badge status-available">Hoạt động</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="status-badge status-unavailable">Đã khóa</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="col-actions">
                                            <div class="action-group">
                                                <c:url var="editUrl" value="/admin/users">
                                                    <c:param name="action" value="edit" />
                                                    <c:param name="id" value="${u.userId}" />
                                                    <c:if test="${not empty filterKeyword}">
                                                        <c:param name="keyword" value="${filterKeyword}" />
                                                    </c:if>
                                                    <c:if test="${not empty filterRole}">
                                                        <c:param name="role" value="${filterRole}" />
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
                                                   aria-label="Sửa tài khoản <c:out value='${u.username}' />">Sửa</a>

                                                <c:choose>
                                                    <c:when test="${isCurrentRow}">
                                                        <span class="badge-parent" title="Tài khoản đang đăng nhập được bảo vệ">Đang đăng nhập</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <form class="inline-form"
                                                              method="post"
                                                              action="${pageContext.request.contextPath}/admin/users">
                                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                            <input type="hidden" name="action" value="toggle">
                                                            <input type="hidden" name="user_id" value="<c:out value='${u.userId}' />">
                                                            <button type="submit"
                                                                    class="btn btn-sm ${u.isActive ? 'btn-toggle-off' : 'btn-toggle-on'}"
                                                                    aria-label="${u.isActive ? 'Khóa' : 'Mở khóa'} tài khoản <c:out value='${u.username}' />">
                                                                <c:out value="${u.isActive ? 'Khóa' : 'Mở khóa'}" />
                                                            </button>
                                                        </form>

                                                        <form class="inline-form delete-user-form"
                                                              method="post"
                                                              action="${pageContext.request.contextPath}/admin/users"
                                                              data-username="<c:out value='${u.username}' />">
                                                            <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                                                            <input type="hidden" name="action" value="delete">
                                                            <input type="hidden" name="user_id" value="<c:out value='${u.userId}' />">
                                                            <button type="submit"
                                                                    class="btn btn-sm btn-danger"
                                                                    aria-label="Xóa tài khoản <c:out value='${u.username}' />">
                                                                Xóa
                                                            </button>
                                                        </form>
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

                <!-- Phân trang giữ nguyên bộ lọc -->
                <c:if test="${totalPages > 1}">
                    <nav class="pagination-bar" aria-label="Phân trang danh sách người dùng">
                        <div class="pagination-info">
                            Trang <c:out value="${currentPage}" /> / <c:out value="${totalPages}" />
                            (Tổng <c:out value="${totalItems}" /> tài khoản)
                        </div>
                        <ul class="pagination-list">
                            <li>
                                <c:choose>
                                    <c:when test="${currentPage > 1}">
                                        <c:url var="prevUrl" value="/admin/users">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterRole}"><c:param name="role" value="${filterRole}" /></c:if>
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
                                            <c:url var="pageUrl" value="/admin/users">
                                                <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                                <c:if test="${not empty filterRole}"><c:param name="role" value="${filterRole}" /></c:if>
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
                                        <c:url var="nextUrl" value="/admin/users">
                                            <c:if test="${not empty filterKeyword}"><c:param name="keyword" value="${filterKeyword}" /></c:if>
                                            <c:if test="${not empty filterRole}"><c:param name="role" value="${filterRole}" /></c:if>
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
        var form = document.getElementById('userForm');
        var isEditMode = form && form.getAttribute('data-edit-mode') === 'true';

        var usernameInput = document.getElementById('username');
        var fullnameInput = document.getElementById('fullname');
        var emailInput = document.getElementById('email');
        var phoneInput = document.getElementById('phone');
        var passwordInput = document.getElementById('password');

        var usernameError = document.getElementById('usernameError');
        var fullnameError = document.getElementById('fullnameError');
        var emailError = document.getElementById('emailError');
        var phoneError = document.getElementById('phoneError');
        var passwordError = document.getElementById('passwordError');
        var serverErrorAlert = document.getElementById('serverErrorAlert');

        if (serverErrorAlert) {
            serverErrorAlert.focus();
        }

        function setFieldError(inputEl, errorEl, message) {
            if (!inputEl || !errorEl) return true;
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

        function validateUsername() {
            if (isEditMode) return true;
            var val = usernameInput.value.trim();
            if (val.length < 3 || val.length > 50 || !/^[a-zA-Z0-9_]+$/.test(val)) {
                return setFieldError(usernameInput, usernameError,
                    'Tên đăng nhập từ 3 đến 50 ký tự, chỉ gồm chữ cái, chữ số và dấu gạch dưới.');
            }
            return setFieldError(usernameInput, usernameError, '');
        }

        function validateFullname() {
            var val = fullnameInput.value.trim();
            if (val.length < 2 || val.length > 100) {
                return setFieldError(fullnameInput, fullnameError, 'Họ và tên phải từ 2 đến 100 ký tự.');
            }
            return setFieldError(fullnameInput, fullnameError, '');
        }

        function validateEmail() {
            var val = emailInput.value.trim();
            if (val.length > 0 && (val.length > 100 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val))) {
                return setFieldError(emailInput, emailError, 'Email không hợp lệ hoặc vượt quá 100 ký tự.');
            }
            return setFieldError(emailInput, emailError, '');
        }

        function validatePhone() {
            var val = phoneInput.value.replace(/\s+/g, '');
            if (val.length > 0 && (val.length > 15 || !/^\+?\d{9,15}$/.test(val))) {
                return setFieldError(phoneInput, phoneError, 'Số điện thoại gồm 9 đến 15 chữ số (ví dụ: 0901234567).');
            }
            return setFieldError(phoneInput, phoneError, '');
        }

        function validatePassword() {
            var val = passwordInput.value;
            if (!isEditMode && val.length === 0) {
                return setFieldError(passwordInput, passwordError, 'Mật khẩu phải từ 6 đến 50 ký tự.');
            }
            if (val.length > 0 && (val.length < 6 || val.length > 50)) {
                return setFieldError(passwordInput, passwordError, 'Mật khẩu phải từ 6 đến 50 ký tự.');
            }
            return setFieldError(passwordInput, passwordError, '');
        }

        if (form) {
            usernameInput.addEventListener('input', function () {
                if (usernameInput.classList.contains('is-invalid')) validateUsername();
            });
            fullnameInput.addEventListener('input', function () {
                if (fullnameInput.classList.contains('is-invalid')) validateFullname();
            });
            emailInput.addEventListener('input', function () {
                if (emailInput.classList.contains('is-invalid')) validateEmail();
            });
            phoneInput.addEventListener('input', function () {
                if (phoneInput.classList.contains('is-invalid')) validatePhone();
            });
            passwordInput.addEventListener('input', function () {
                if (passwordInput.classList.contains('is-invalid')) validatePassword();
            });

            form.addEventListener('submit', function (event) {
                var okUser = validateUsername();
                var okName = validateFullname();
                var okEmail = validateEmail();
                var okPhone = validatePhone();
                var okPass = validatePassword();

                if (!okUser || !okName || !okEmail || !okPhone || !okPass) {
                    event.preventDefault();
                    if (!okUser) usernameInput.focus();
                    else if (!okName) fullnameInput.focus();
                    else if (!okEmail) emailInput.focus();
                    else if (!okPhone) phoneInput.focus();
                    else passwordInput.focus();
                }
            });
        }

        var deleteForms = document.querySelectorAll('.delete-user-form');
        for (var i = 0; i < deleteForms.length; i++) {
            deleteForms[i].addEventListener('submit', function (event) {
                var uname = this.getAttribute('data-username') || 'này';
                if (!window.confirm('Bạn có chắc chắn muốn xóa tài khoản "' + uname + '" không?')) {
                    event.preventDefault();
                }
            });
        }
    })();
</script>
</body>
</html>
