<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đăng nhập Coretech - Thế giới công nghệ chính hãng</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/login.css">
</head>
<body>

    <div class="login-wrapper">
        <!-- CỘT TRÁI (NỀN NAVY #0F172A) -->
        <aside class="login-left">
            <a href="${pageContext.request.contextPath}/home" class="left-logo">CORETECH</a>

            <div class="left-content">
                <h1 class="left-title">Chào mừng bạn<br>đến với Coretech!</h1>
                <p class="left-subtitle">Đăng nhập để tích điểm, nhận ưu đãi độc quyền và quản lý đơn hàng dễ dàng.</p>

                <!-- Thẻ quyền lợi thành viên -->
                <div class="benefits-card">
                    <h3 class="benefits-title">Ưu đãi dành riêng cho bạn</h3>
                    <ul class="benefits-list">
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Tích điểm &amp; hoàn tiền đến 1% mọi đơn hàng</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Giảm thêm đến 5% cho thành viên S-Member</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Ưu đãi độc quyền cho Học sinh - Sinh viên</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Hỗ trợ kỹ thuật &amp; bảo hành nhanh chóng</span>
                        </li>
                    </ul>
                </div>
            </div>

            <footer class="left-footer">
                <p>&copy; 2026 Coretech. Công nghệ dẫn đầu.</p>
            </footer>
        </aside>

        <!-- CỘT PHẢI (NỀN TRẮNG - FORM ĐĂNG NHẬP) -->
        <main class="login-right">
            <div class="login-form-container">
                <h2 class="right-title">Đăng nhập hệ thống</h2>
                <p class="right-subtitle">Nhập tên đăng nhập và mật khẩu của bạn</p>

                <c:if test="${not empty error}">
                    <div class="alert alert-error" role="alert">
                        <c:out value="${error}" />
                    </div>
                </c:if>

                <c:if test="${empty error and param.error == 'login_required'}">
                    <div class="alert alert-error" role="alert">
                        Vui lòng đăng nhập để tiếp tục
                    </div>
                </c:if>

                <c:if test="${empty error and param.message == 'logged_out'}">
                    <div class="alert alert-success" role="status">
                        Bạn đã đăng xuất
                    </div>
                </c:if>

                <c:if test="${empty error and param.message == 'registered'}">
                    <div class="alert alert-success" role="status">
                        Đăng ký thành công, hãy đăng nhập
                    </div>
                </c:if>

                <form id="loginForm" action="${pageContext.request.contextPath}/login" method="POST" novalidate>
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                    <!-- Tên đăng nhập -->
                    <div class="input-group">
                        <label for="username" class="input-label">Tên đăng nhập</label>
                        <input type="text"
                               id="username"
                               name="username"
                               class="input-field"
                               value="<c:out value='${username}' />"
                               placeholder="Ví dụ: admin"
                               autocomplete="username"
                               required>
                        <span id="usernameError" class="field-error" aria-live="polite"></span>
                    </div>

                    <!-- Mật khẩu -->
                    <div class="input-group">
                        <label for="password" class="input-label">Mật khẩu</label>
                        <input type="password"
                               id="password"
                               name="password"
                               class="input-field"
                               placeholder="••••••••"
                               autocomplete="current-password"
                               required>
                        <span id="passwordError" class="field-error" aria-live="polite"></span>
                    </div>

                    <!-- Quên mật khẩu -->
                    <div class="forgot-password">
                        <a href="#">Quên mật khẩu?</a>
                    </div>

                    <!-- Nút Đăng nhập -->
                    <button type="submit" class="btn-login">Đăng nhập</button>
                </form>

                <!-- Link đăng ký -->
                <div class="register-link">
                    Bạn chưa có tài khoản? <a href="${pageContext.request.contextPath}/register">Đăng ký ngay</a>
                </div>
            </div>
        </main>
    </div>

    <script>
        (function () {
            const form = document.getElementById("loginForm");
            const usernameInput = document.getElementById("username");
            const passwordInput = document.getElementById("password");
            const usernameError = document.getElementById("usernameError");
            const passwordError = document.getElementById("passwordError");

            function showError(input, errorEl, message) {
                input.classList.add("is-invalid");
                input.setAttribute("aria-invalid", "true");
                errorEl.textContent = message;
                errorEl.classList.add("is-visible");
            }

            function clearError(input, errorEl) {
                input.classList.remove("is-invalid");
                input.removeAttribute("aria-invalid");
                errorEl.textContent = "";
                errorEl.classList.remove("is-visible");
            }

            function validateUsername() {
                const val = usernameInput.value.trim();
                usernameInput.value = val;
                if (!val) {
                    showError(usernameInput, usernameError, "Vui lòng nhập tên đăng nhập.");
                    return false;
                }
                if (val.length < 3 || val.length > 50 || !/^[a-zA-Z0-9_]+$/.test(val)) {
                    showError(usernameInput, usernameError, "Tên đăng nhập từ 3-50 ký tự, chỉ gồm chữ, số và dấu gạch dưới.");
                    return false;
                }
                clearError(usernameInput, usernameError);
                return true;
            }

            function validatePassword() {
                const val = passwordInput.value;
                if (!val) {
                    showError(passwordInput, passwordError, "Vui lòng nhập mật khẩu.");
                    return false;
                }
                if (val.length < 6) {
                    showError(passwordInput, passwordError, "Mật khẩu phải có ít nhất 6 ký tự.");
                    return false;
                }
                clearError(passwordInput, passwordError);
                return true;
            }

            usernameInput.addEventListener("blur", validateUsername);
            passwordInput.addEventListener("blur", validatePassword);
            usernameInput.addEventListener("input", function () {
                if (usernameInput.classList.contains("is-invalid")) validateUsername();
            });
            passwordInput.addEventListener("input", function () {
                if (passwordInput.classList.contains("is-invalid")) validatePassword();
            });

            form.addEventListener("submit", function (e) {
                const okUser = validateUsername();
                const okPass = validatePassword();
                if (!okUser || !okPass) {
                    e.preventDefault();
                    if (!okUser) {
                        usernameInput.focus();
                    } else {
                        passwordInput.focus();
                    }
                }
            });
        })();
    </script>
</body>
</html>
