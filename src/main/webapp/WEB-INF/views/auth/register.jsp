<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đăng ký Coretech - Thế giới công nghệ chính hãng</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/register.css">
</head>
<body>

    <div class="login-wrapper">
        <!-- CỘT TRÁI (NỀN NAVY #0F172A) -->
        <aside class="login-left">
            <a href="${pageContext.request.contextPath}/home" class="left-logo">CORETECH</a>

            <div class="left-content">
                <h1 class="left-title">Tạo tài khoản,<br>nhận ưu đãi ngay!</h1>
                <p class="left-subtitle">Chỉ mất chưa đến một phút để trở thành thành viên Coretech và bắt đầu tích điểm từ đơn hàng đầu tiên.</p>

                <div class="benefits-card">
                    <h3 class="benefits-title">Quyền lợi thành viên mới</h3>
                    <ul class="benefits-list">
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Tặng voucher cho thành viên mới</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Tích điểm &amp; hoàn tiền từ đơn đầu tiên</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Ưu đãi độc quyền cho Học sinh - Sinh viên</span>
                        </li>
                        <li>
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>
                            <span>Theo dõi đơn hàng &amp; bảo hành dễ dàng</span>
                        </li>
                    </ul>
                </div>
            </div>

            <footer class="left-footer">
                <p>&copy; 2026 Coretech. Công nghệ dẫn đầu.</p>
            </footer>
        </aside>

        <!-- CỘT PHẢI (NỀN TRẮNG - FORM ĐĂNG KÝ) -->
        <main class="login-right">
            <div class="login-form-container">
                <h2 class="right-title">Đăng ký tài khoản</h2>
                <p class="right-subtitle">Điền thông tin bên dưới để tạo tài khoản mới</p>

                <c:if test="${not empty error}">
                    <div class="alert alert-error" role="alert">
                        <c:out value="${error}" />
                    </div>
                </c:if>

                <form id="registerForm" action="${pageContext.request.contextPath}/register" method="POST" novalidate>
                    <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                    <!-- 1. Họ và tên -->
                    <div class="input-group">
                        <label for="fullname" class="input-label">Họ và tên</label>
                        <input type="text"
                               id="fullname"
                               name="fullname"
                               class="input-field"
                               value="<c:out value='${fullname}' />"
                               placeholder="Ví dụ: Nguyễn Văn A"
                               autocomplete="name"
                               required>
                        <div class="error-text" aria-live="polite">Họ và tên phải từ 2 đến 100 ký tự.</div>
                    </div>

                    <!-- 2. Tên đăng nhập -->
                    <div class="input-group">
                        <label for="username" class="input-label">Tên đăng nhập</label>
                        <input type="text"
                               id="username"
                               name="username"
                               class="input-field"
                               value="<c:out value='${username}' />"
                               placeholder="Ví dụ: nguyenvana"
                               autocomplete="username"
                               required>
                        <div class="error-text" aria-live="polite">Tên đăng nhập từ 3–50 ký tự, chỉ gồm chữ, số và dấu gạch dưới.</div>
                    </div>

                    <!-- 3. Số điện thoại (tùy chọn) -->
                    <div class="input-group">
                        <label for="phone" class="input-label">Số điện thoại</label>
                        <input type="tel"
                               id="phone"
                               name="phone"
                               class="input-field"
                               value="<c:out value='${phone}' />"
                               placeholder="Ví dụ: 0901234567 (không bắt buộc)"
                               autocomplete="tel">
                        <div class="error-text" aria-live="polite">Số điện thoại không hợp lệ (ví dụ: 0901234567).</div>
                    </div>

                    <!-- 4. Email (tùy chọn) -->
                    <div class="input-group">
                        <label for="email" class="input-label">Email</label>
                        <input type="email"
                               id="email"
                               name="email"
                               class="input-field"
                               value="<c:out value='${email}' />"
                               placeholder="Ví dụ: ten@email.com (không bắt buộc)"
                               autocomplete="email">
                        <div class="error-text" aria-live="polite">Email không hợp lệ hoặc vượt quá 100 ký tự.</div>
                    </div>

                    <!-- 5. Mật khẩu -->
                    <div class="input-group">
                        <label for="password" class="input-label">Mật khẩu</label>
                        <div class="password-wrap">
                            <input type="password"
                                   id="password"
                                   name="password"
                                   class="input-field"
                                   placeholder="Từ 6 đến 50 ký tự"
                                   autocomplete="new-password"
                                   required>
                            <button type="button" class="toggle-password" aria-label="Hiện mật khẩu" data-target="password">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>
                            </button>
                        </div>
                        <div class="error-text" aria-live="polite">Mật khẩu phải từ 6 đến 50 ký tự.</div>
                        <div class="strength" id="strength" data-level="0">
                            <div class="strength-bar"><span></span><span></span><span></span><span></span></div>
                            <div class="strength-text" id="strengthText"></div>
                        </div>
                    </div>

                    <!-- 6. Nhập lại mật khẩu -->
                    <div class="input-group">
                        <label for="confirm" class="input-label">Nhập lại mật khẩu</label>
                        <div class="password-wrap">
                            <input type="password"
                                   id="confirm"
                                   name="confirm"
                                   class="input-field"
                                   placeholder="Nhập lại mật khẩu"
                                   autocomplete="new-password"
                                   required>
                            <button type="button" class="toggle-password" aria-label="Hiện mật khẩu" data-target="confirm">
                                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>
                            </button>
                        </div>
                        <div class="error-text" aria-live="polite">Mật khẩu nhập lại chưa khớp.</div>
                    </div>

                    <!-- 7. Điều khoản -->
                    <div class="terms-group">
                        <label class="terms">
                            <input type="checkbox" id="agree" name="agree" value="on">
                            <span>Tôi đồng ý với <a href="#">Điều khoản sử dụng</a> và <a href="#">Chính sách bảo mật</a></span>
                        </label>
                        <div class="error-text" id="agreeError" aria-live="polite">Bạn cần đồng ý với điều khoản để tiếp tục.</div>
                    </div>

                    <!-- Nút Đăng ký -->
                    <button type="submit" class="btn-login">Đăng ký</button>
                </form>

                <!-- Link đăng nhập -->
                <div class="register-link">
                    Đã có tài khoản? <a href="${pageContext.request.contextPath}/login">Đăng nhập</a>
                </div>
            </div>
        </main>
    </div>

    <script>
        (function () {
            const byId = (id) => document.getElementById(id);
            const form = byId('registerForm');
            const fullnameEl = byId('fullname');
            const usernameEl = byId('username');
            const phoneEl = byId('phone');
            const emailEl = byId('email');
            const pw = byId('password');
            const confirmPw = byId('confirm');
            const agreeEl = byId('agree');
            const agreeError = byId('agreeError');

            // Hiện / ẩn mật khẩu
            document.querySelectorAll('.toggle-password').forEach((btn) => {
                btn.addEventListener('click', () => {
                    const input = byId(btn.dataset.target);
                    const show = input.type === 'password';
                    input.type = show ? 'text' : 'password';
                    btn.setAttribute('aria-label', show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
                });
            });

            // Độ mạnh mật khẩu (điều kiện độ dài 6-50 ký tự)
            const strengthEl = byId('strength');
            const strengthText = byId('strengthText');
            const labels = ['', 'Yếu', 'Trung bình', 'Khá', 'Mạnh'];

            function getStrength(v) {
                if (!v) return 0;
                let score = 0;
                if (v.length >= 6) score++;
                if (v.length >= 8 && /[a-z]/.test(v) && /[A-Z]/.test(v)) score++;
                if (/\d/.test(v)) score++;
                if (/[^A-Za-z0-9]/.test(v)) score++;
                return Math.max(score, 1);
            }

            pw.addEventListener('input', () => {
                const level = getStrength(pw.value);
                strengthEl.dataset.level = level;
                strengthText.textContent = level ? 'Độ mạnh: ' + labels[level] : '';
            });

            // Kiểm tra từng ô khớp 100% quy tắc phía server
            function setInvalid(input, bad) {
                input.closest('.input-group').classList.toggle('invalid', bad);
                if (bad) {
                    input.setAttribute('aria-invalid', 'true');
                } else {
                    input.removeAttribute('aria-invalid');
                }
                return !bad;
            }

            const checks = {
                fullname: () => {
                    const val = fullnameEl.value.trim();
                    return setInvalid(fullnameEl, val.length < 2 || val.length > 100);
                },
                username: () => {
                    const val = usernameEl.value.trim();
                    return setInvalid(usernameEl, val.length < 3 || val.length > 50 || !/^[a-zA-Z0-9_]+$/.test(val));
                },
                phone: () => {
                    const val = phoneEl.value.replace(/\s+/g, '');
                    if (!val) return setInvalid(phoneEl, false);
                    return setInvalid(phoneEl, !/^(0|\+84)\d{9}$/.test(val));
                },
                email: () => {
                    const val = emailEl.value.trim();
                    if (!val) return setInvalid(emailEl, false);
                    return setInvalid(emailEl, val.length > 100 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val));
                },
                password: () => setInvalid(pw, pw.value.length < 6 || pw.value.length > 50),
                confirm: () => setInvalid(confirmPw, !confirmPw.value || confirmPw.value !== pw.value)
            };

            Object.keys(checks).forEach((id) => {
                const el = byId(id);
                el.addEventListener('blur', checks[id]);
                el.addEventListener('input', () => {
                    if (el.closest('.input-group').classList.contains('invalid')) checks[id]();
                });
            });

            pw.addEventListener('input', () => {
                if (confirmPw.value) checks.confirm();
            });

            agreeEl.addEventListener('change', () => {
                if (agreeEl.checked) agreeError.classList.remove('show');
            });

            // Chỉ chặn submit khi có lỗi; khi hợp lệ thì submit thật lên server
            form.addEventListener('submit', (e) => {
                const order = ['fullname', 'username', 'phone', 'email', 'password', 'confirm'];
                let firstInvalid = null;
                order.forEach((id) => {
                    const ok = checks[id]();
                    if (!ok && !firstInvalid) firstInvalid = byId(id);
                });

                const agreed = agreeEl.checked;
                agreeError.classList.toggle('show', !agreed);

                if (firstInvalid || !agreed) {
                    e.preventDefault();
                    if (firstInvalid) {
                        firstInvalid.focus();
                    } else {
                        agreeEl.focus();
                    }
                }
            });
        })();
    </script>

</body>
</html>
