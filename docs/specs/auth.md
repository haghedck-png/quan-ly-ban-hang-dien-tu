# Spec: Module Đăng nhập / Đăng xuất / Phân quyền (Y1, Y2) — V2

- **Tài liệu:** Đặc tả kỹ thuật module Xác thực (Authentication) & Phân quyền (Authorization)
- **Mã module:** `auth`
- **Tiêu chuẩn đáp ứng:** Y1 (Đăng nhập / Đăng xuất) & Y2 (Phân quyền $\ge$ 2 role)
- **Trạng thái:** Chờ phê duyệt (Pending Review)

---

## 1. Objective (Mục tiêu)
Xây dựng phân hệ xác thực và kiểm soát truy cập an toàn, chặt chẽ cho hệ thống CoreTech theo mô hình Classic MVC 3-Layer:
- Cho phép người dùng đăng nhập hệ thống bằng **`username`** hợp lệ và mật khẩu bảo mật (băm bằng **BCrypt**).
- Chỉ cho phép đăng nhập khi **`Users.is_active = 1`** (nếu `is_active = 0` chặn và báo lỗi tài khoản bị khóa).
- **Chống Session Fixation:** Gọi `request.changeSessionId()` ngay sau khi xác thực thành công.
- **Bảo mật dữ liệu Session:** Xóa mật khẩu khỏi đối tượng trước khi đưa vào session (`user.setPassword(null)`).
- **Phân quyền dựa trên `role_name`:**
  - `ADMIN`: Toàn quyền hệ thống, quản lý `/admin/*`.
  - `SALES`, `WAREHOUSE`, `TECHNICAL` (và `ADMIN`): Truy cập khu vực nghiệp vụ `/staff/*`.
  - `CUSTOMER` (và các tài khoản đã đăng nhập): Truy cập khu vực khách hàng cá nhân `/checkout`, `/profile`, `/orders/*`.
- **Cơ chế chặn quyền nghiêm ngặt:**
  - Chưa đăng nhập $\rightarrow$ Chuyển hướng về `/login?error=login_required` (kèm `redirectAfterLogin` chỉ chấp nhận đường dẫn nội bộ).
  - Đã đăng nhập nhưng không đủ quyền $\rightarrow$ **Trả về mã lỗi HTTP 403 và hiển thị trang `WEB-INF/views/common/403.jsp`**, tuyệt đối không chuyển hướng lặng lẽ về trang đăng nhập.
- **Bảo vệ tài nguyên & Chống xem lại bằng nút Back:**
  - Toàn bộ file JSP được đặt trong **`WEB-INF/views/`**, ngăn chặn hoàn toàn việc người dùng gõ trực tiếp URL file `.jsp`.
  - Bổ sung header chống cache (`Cache-Control: no-cache, no-store, must-revalidate`, `Pragma: no-cache`, `Expires: 0`) cho mọi trang được bảo vệ để sau khi đăng xuất, nút Back trên trình duyệt không thể xem lại trang nội bộ.
- Đăng xuất an toàn: Hủy bỏ toàn bộ `HttpSession` (`session.invalidate()`).
- File CSDL `database/QLBHDTnew.sql` sử dụng mã băm BCrypt sinh ra trực tiếp từ `PasswordUtil` của dự án cho mật khẩu gốc `123456`.
- Giao diện `login.jsp` chuyển đúng thiết kế bố cục chia đôi từ `khachhang/login.html`, bảng màu Dark Navy `#0F172A` & Emerald `#10B981`, nhãn "Tên đăng nhập", bỏ link "Bạn là nhân viên".
*(Lưu ý: Chức năng Đăng ký tài khoản sẽ được viết spec riêng sau).*

---

## 2. Tech Stack & Dependencies
- **Ngôn ngữ:** Java 17+
- **Nền tảng Web:** Jakarta Servlet 5.0/6.0 (`jakarta.servlet.*`), JSP, JSTL 2.0
- **Web Server:** Apache Tomcat 10.1+
- **CSDL:** Microsoft SQL Server (database: `QLBHDTnew`), JDBC Driver `com.microsoft.sqlserver:mssql-jdbc`
- **Bảo mật:** `org.mindrot:jbcrypt:0.4` (chuẩn băm `$2a$`)
- **Giao diện:** HTML5, CSS chuẩn Dark Theme (nền `#0F172A`, điểm nhấn `#10B981`), JavaScript thuần validate client.

---

## 3. Commands
- **Biên dịch & đóng gói:** `mvn clean package`
- **Chạy kiểm thử unit/dao:** `mvn test`
- **Deploy Tomcat:** Copy file `.war` vào thư mục `webapps/` của Tomcat 10 hoặc chạy qua cấu hình Server trong IDE.

---

## 4. Project Structure (Cấu trúc file liên quan)
Tuân thủ package `com.coretech.{entity, dao, controller, filter, util}` và toàn bộ JSP nằm trong `WEB-INF/views/`:

```text
src/main/
├── java/com/coretech/
│   ├── controller/
│   │   ├── LoginServlet.java          # Servlet đăng nhập (/login)
│   │   ├── LogoutServlet.java         # Servlet đăng xuất (/logout)
│   │   ├── HomeServlet.java           # Điều hướng trang chủ (@WebServlet({"", "/home"}))
│   │   ├── admin/
│   │   │   └── AdminDashboardServlet.java # Trang quản trị (/admin/dashboard)
│   │   └── staff/
│   │       └── StaffDashboardServlet.java # Trang nghiệp vụ (/staff/dashboard)
│   ├── filter/
│   │   ├── EncodingFilter.java        # UTF-8 Request/Response (/*)
│   │   └── AuthFilter.java            # Phân quyền & gán Header chống cache (/admin/*, /staff/*, /checkout, /profile, /orders/*)
│   ├── dao/
│   │   └── UserDAO.java               # Truy vấn bảng Users, Roles (PreparedStatement)
│   ├── entity/
│   │   ├── User.java                  # Entity User (ánh xạ đúng các cột snake_case)
│   │   └── Role.java                  # Entity Role
│   └── util/
│       ├── DBConnection.java          # Đọc db.properties, cung cấp Connection
│       └── PasswordUtil.java          # Hash & check mật khẩu BCrypt, có hàm main sinh hash cho db
├── resources/
│   ├── db.properties                  # File cấu hình kết nối CSDL (chứa url, user, password)
│   └── db.properties.example          # File mẫu để chia sẻ cấu hình
└── webapp/
    └── WEB-INF/
        ├── web.xml                    # Cấu hình mapping Servlet & Filter
        └── views/                     # Toàn bộ JSP nằm tại đây (chặn truy cập trực tiếp qua URL)
            ├── auth/
            │   └── login.jsp          # Form đăng nhập chia đôi từ khachhang/login.html
            ├── common/
            │   ├── 403.jsp            # Trang báo lỗi 403 Forbidden
            │   └── 404.jsp            # Trang báo không tìm thấy
            ├── admin/
            │   └── dashboard.jsp      # Trang tổng quan quản trị viên
            ├── staff/
            │   └── dashboard.jsp      # Trang tổng quan nhân viên
            └── client/
                └── home.jsp           # Trang chủ phía khách hàng
.gitignore                             # Chặn file db.properties
```

---

## 5. Luồng xử lý chính (Core Flows)

### 5.1. Luồng Đăng nhập (Login Flow)
1. **Truy cập:** Người dùng vào `GET /login`. Servlet hiển thị trang `WEB-INF/views/auth/login.jsp`.
   - *Nếu người dùng đã có session hợp lệ*: Tự động điều hướng theo `role_name`:
     - `ADMIN` $\rightarrow$ `/admin/dashboard`
     - `SALES`, `WAREHOUSE`, `TECHNICAL` $\rightarrow$ `/staff/dashboard`
     - `CUSTOMER` $\rightarrow$ `/home`
2. **Gửi form:** Người dùng nhập `username`, `password` và submit (`POST /login`).
3. **Validate Client:** JavaScript kiểm tra rỗng, định dạng trước khi submit.
4. **Xử lý tại Server (`POST /login`):**
   - Đọc tham số `username` và `password`, thực hiện `trim()`.
   - Validate Server: Bắt buộc không để trống. Nếu rỗng $\rightarrow$ forward về `WEB-INF/views/auth/login.jsp` kèm thông báo lỗi.
   - Gọi `UserDAO.findByUsername(username)`.
   - **Kiểm tra tồn tại:** Nếu `user == null` $\rightarrow$ Báo lỗi: *"Tên đăng nhập hoặc mật khẩu không chính xác"*.
   - **Kiểm tra trạng thái:** Nếu `user.isIsActive() == false` $\rightarrow$ Báo lỗi: *"Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên."*.
   - **So khớp mật khẩu băm:** Gọi `PasswordUtil.checkPassword(rawPassword, user.getPassword())`.
     - Nếu không khớp $\rightarrow$ Báo lỗi: *"Tên đăng nhập hoặc mật khẩu không chính xác"*.
   - **Đăng nhập thành công:**
     1. **Khởi tạo session trước:** Gọi `HttpSession session = request.getSession(true);` (bắt buộc phải lấy/tạo session trước, vì `request.changeSessionId()` sẽ ném ngoại lệ `IllegalStateException` nếu chưa tồn tại session).
     2. **Chống Session Fixation:** Gọi `request.changeSessionId()` để cấp Session ID mới an toàn.
     3. **Bảo mật dữ liệu:** Thực hiện `user.setPassword(null)` để xóa sạch mã băm mật khẩu trước khi đưa vào bộ nhớ session.
     4. **Lưu vào session:** `session.setAttribute("currentUser", user);` và đặt `session.setMaxInactiveInterval(1800);` (30 phút).
     5. **Xử lý chuyển hướng an toàn:**
        - Kiểm tra thuộc tính session `redirectAfterLogin`.
        - **Quy tắc an toàn (Chống Open Redirect):** Chỉ chấp nhận chuyển hướng nếu `redirectAfterLogin` là **đường dẫn nội bộ** (bắt đầu bằng ký tự `/`, không bắt đầu bằng `//`, và không chứa `://`).
        - Nếu có URL hợp lệ $\rightarrow$ Chuyển hướng tới `redirectAfterLogin`.
        - Nếu không có URL trước đó $\rightarrow$ Điều hướng theo `user.getRoleName()`:
          - `ADMIN` $\rightarrow$ Redirect `/admin/dashboard`
          - `SALES`, `WAREHOUSE`, `TECHNICAL` $\rightarrow$ Redirect `/staff/dashboard`
          - `CUSTOMER` $\rightarrow$ Redirect `/home`

### 5.2. Luồng Đăng xuất (Logout Flow)
1. Người dùng bấm "Đăng xuất" (`GET /logout` hoặc `POST /logout`).
2. Server lấy session hiện tại: `HttpSession session = request.getSession(false);`.
3. Nếu session tồn tại: `session.invalidate();`.
4. Chuyển hướng an toàn về `/login?message=logged_out`.

### 5.3. Luồng Bộ lọc Phân quyền & Chống Cache (`AuthFilter`)
Được ánh xạ áp dụng cho các URL được bảo vệ: `/admin`, `/admin/*`, `/staff`, `/staff/*`, `/checkout`, `/profile`, `/orders/*`.

1. **Gán Header chống Cache (Anti-caching Headers):**
   Với mọi request qua `AuthFilter`, gán các header phản hồi:
   ```java
   HttpServletResponse httpResponse = (HttpServletResponse) response;
   httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate"); // HTTP 1.1
   httpResponse.setHeader("Pragma", "no-cache");                                  // HTTP 1.0
   httpResponse.setDateHeader("Expires", 0);                                       // Proxies
   ```
2. **Xác định đường dẫn qua `request.getServletPath()`:**
   - Dùng trực tiếp `String path = httpRequest.getServletPath();` (chuẩn Servlet API, không cắt chuỗi URI thủ công).
   - Kiểm tra cả đường dẫn không có dấu gạch chéo cuối (`/admin`, `/staff`) lẫn đường dẫn con (`/admin/*`, `/staff/*`):
     - Tuyến quản trị: `boolean isAdminPath = "/admin".equals(path) || path.startsWith("/admin/");`
     - Tuyến nhân viên: `boolean isStaffPath = "/staff".equals(path) || path.startsWith("/staff/");`
3. **Kiểm tra Session & Quyền:**
   - Lấy `User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;`
   - **Trường hợp 1: Chưa đăng nhập (`currentUser == null`):**
     - Lưu đường dẫn nội bộ hiện tại vào session: `session.setAttribute("redirectAfterLogin", path);`.
     - Chuyển hướng về `/login?error=login_required`.
   - **Trường hợp 2: Đã đăng nhập nhưng SAI QUYỀN HẠN:**
     - Lấy `String roleName = currentUser.getRoleName();`
     - Nếu là `isAdminPath` mà `roleName` KHÔNG PHẢI là `"ADMIN"`:
       $\rightarrow$ Đặt `httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN)` (403), chuyển tiếp (`forward`) tới `WEB-INF/views/common/403.jsp`. Tuyệt đối **không** chuyển về trang đăng nhập.
     - Nếu là `isStaffPath` mà `roleName` KHÔNG THUỘC `{"ADMIN", "SALES", "WAREHOUSE", "TECHNICAL"}`:
       $\rightarrow$ Đặt mã 403, forward tới `WEB-INF/views/common/403.jsp`.
     - Nếu truy cập `/checkout`, `/profile`, `/orders/*`: Cho phép mọi user đã đăng nhập (`roleName != null`).
   - **Trường hợp 3: Đủ quyền hạn:**
     - Cho phép request đi tiếp qua `chain.doFilter(request, response);`.

---

## 6. Quy tắc Validate Dữ liệu (Validation Rules)

### 6.1. Phía Client (JavaScript & HTML5)
- **Tên đăng nhập (`username`):**
  - Nhãn hiển thị: **"Tên đăng nhập"**.
  - Bắt buộc nhập (`required`).
  - Độ dài từ 3 đến 50 ký tự, không chứa khoảng trắng.
- **Mật khẩu (`password`):**
  - Bắt buộc nhập, tối thiểu 6 ký tự.
- **Giao diện phản hồi:** Hiển thị viền đỏ và text lỗi ngay dưới input khi dữ liệu không hợp lệ.

### 6.2. Phía Server (LoginServlet)
- Luôn kiểm tra lại tính hợp lệ của `username` và `password`.
- Giữ lại giá trị `username` đã nhập trên form khi có lỗi.
- Xóa sạch giá trị mật khẩu khỏi form để bảo vệ người dùng.

---

## 7. Ma trận Phân quyền theo URL & `role_name` (Role Matrix)

| Đường dẫn (URL Pattern) | Khách vãng lai (Guest) | Khách hàng (`CUSTOMER`) | Nhóm Nhân viên (`SALES`, `WAREHOUSE`, `TECHNICAL`) | Quản trị viên (`ADMIN`) |
|---|:---:|:---:|:---:|:---:|
| `/home`, `/`, `/products`, `/product-detail` | Cho phép | Cho phép | Cho phép | Cho phép |
| `/cart` | Cho phép xem & thêm giỏ | Cho phép | Cho phép | Cho phép |
| `/checkout` (Đặt hàng) | Chặn $\rightarrow$ `/login` | Cho phép | Cho phép | Cho phép |
| `/profile`, `/orders/*` | Chặn $\rightarrow$ `/login` | Cho phép | Cho phép | Cho phép |
| `/login` | Cho phép | Redirect `/home` | Redirect `/staff/dashboard` | Redirect `/admin/dashboard` |
| `/logout` | Bỏ qua | Cho phép | Cho phép | Cho phép |
| `/staff/*` (Xử lý đơn, kho, kỹ thuật) | Chặn $\rightarrow$ `/login` | **Chặn $\rightarrow$ 403.jsp** | **Cho phép** | **Cho phép** |
| `/admin/*` (CRUD Sản phẩm, Danh mục, Người dùng) | Chặn $\rightarrow$ `/login` | **Chặn $\rightarrow$ 403.jsp** | **Chặn $\rightarrow$ 403.jsp** | **Cho phép** |
| `/WEB-INF/*` hoặc `/views/*` | **Chặn (404/403)** | **Chặn (404/403)** | **Chặn (404/403)** | **Chặn (404/403)** |

---

## 8. Xử lý Lỗi & Tình huống Ngoại lệ (Error Handling)

| Mã lỗi / Tình huống | Điều kiện xảy ra | Xử lý & Thông báo |
|---|---|---|
| **AUTH_EMPTY_INPUT** | Bỏ trống username hoặc password | Forward lại `WEB-INF/views/auth/login.jsp`, báo: *"Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu."* |
| **AUTH_INVALID_CREDENTIALS** | Không tìm thấy username hoặc sai mật khẩu BCrypt | Forward lại `login.jsp`, báo: *"Tên đăng nhập hoặc mật khẩu không chính xác."* |
| **AUTH_ACCOUNT_LOCKED** | `is_active == 0` | Forward lại `login.jsp`, báo: *"Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên."* |
| **AUTH_UNAUTHENTICATED** | Chưa đăng nhập nhưng vào trang yêu cầu auth | Lưu URI nội bộ vào `redirectAfterLogin`, redirect về `/login?error=login_required`. |
| **AUTH_FORBIDDEN_403** | Đã đăng nhập nhưng sai `role_name` | Gán mã HTTP 403, forward sang `WEB-INF/views/common/403.jsp` (Giao diện Dark theme, hiển thị: *"Truy cập bị từ chối - Bạn không có quyền truy cập trang này"* kèm nút quay về trang tương ứng). |
| **DIRECT_VIEW_ACCESS** | Gõ trực tiếp link `.jsp` hoặc `/WEB-INF/...` | Server tự động trả về 404 Not Found vì file nằm trong `WEB-INF`. |
| **DB_CONNECTION_ERROR** | Lỗi đọc file `db.properties` hoặc SQL Server ngắt kết nối | Bắt `SQLException`, log console, trả về thông báo: *"Hệ thống đang bảo trì, vui lòng thử lại sau."* |

---

## 9. Code Style & Mẫu Triển khai (Code Snippets)

### 9.1. Tạo mã băm chuẩn BCrypt `$2a$` trong `PasswordUtil.java`
Phương thức băm và kiểm tra mật khẩu sử dụng thư viện `org.mindrot.jbcrypt.BCrypt`:

```java
package com.coretech.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {
    // Tạo mã băm BCrypt chuẩn dạng $2a$ với cost factor = 12
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) return null;
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    // Kiểm tra khớp mật khẩu
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) return false;
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    // Hàm main độc lập dùng để sinh mã băm cho script CSDL ban đầu
    public static void main(String[] args) {
        String raw = "123456";
        String hash = hashPassword(raw);
        System.out.println("Mã băm BCrypt của " + raw + ": " + hash);
        // Kết quả này sẽ được dùng để cập nhật câu lệnh INSERT trong database/QLBHDTnew.sql
    }
}
```

### 9.2. Triển khai `LoginServlet.java` (Session Fixation + Xóa Password)
```java
package com.coretech.controller;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            User user = (User) session.getAttribute("currentUser");
            redirectByRole(user.getRoleName(), request, response);
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username != null) username = username.trim();

        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            request.setAttribute("error", "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
            request.setAttribute("username", username);
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
            return;
        }

        User user = userDAO.findByUsername(username);
        if (user == null || !PasswordUtil.checkPassword(password, user.getPassword())) {
            request.setAttribute("error", "Tên đăng nhập hoặc mật khẩu không chính xác.");
            request.setAttribute("username", username);
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
            return;
        }

        if (!user.isIsActive()) {
            request.setAttribute("error", "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên.");
            request.setAttribute("username", username);
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
            return;
        }

        // 1. Khởi tạo phiên TRƯỚC (bắt buộc trước khi changeSessionId để tránh IllegalStateException khi chưa có session)
        HttpSession session = request.getSession(true);

        // 2. Chống Session Fixation (đổi sang session ID mới an toàn)
        request.changeSessionId();

        // 3. Xóa mật khẩu băm trước khi đưa vào Session
        user.setPassword(null);

        // 4. Lưu thông tin người dùng vào Session
        session.setAttribute("currentUser", user);
        session.setMaxInactiveInterval(1800); // 30 phút

        // 4. Xử lý chuyển hướng nội bộ an toàn
        String redirect = (String) session.getAttribute("redirectAfterLogin");
        session.removeAttribute("redirectAfterLogin");

        if (redirect != null && isValidInternalUrl(redirect)) {
            response.sendRedirect(request.getContextPath() + redirect);
        } else {
            redirectByRole(user.getRoleName(), request, response);
        }
    }

    private boolean isValidInternalUrl(String url) {
        return url != null && url.startsWith("/") && !url.startsWith("//") && !url.contains("://");
    }

    private void redirectByRole(String roleName, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String ctx = req.getContextPath();
        if ("ADMIN".equals(roleName)) {
            resp.sendRedirect(ctx + "/admin/dashboard");
        } else if ("SALES".equals(roleName) || "WAREHOUSE".equals(roleName) || "TECHNICAL".equals(roleName)) {
            resp.sendRedirect(ctx + "/staff/dashboard");
        } else {
            resp.sendRedirect(ctx + "/home");
        }
    }
}
```

### 9.3. Triển khai `AuthFilter.java` (Role Name, Anti-caching & Mã 403)
```java
package com.coretech.filter;

import com.coretech.entity.User;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebFilter(urlPatterns = {"/admin", "/admin/*", "/staff", "/staff/*", "/checkout", "/profile", "/orders/*"})
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Gán Header chống Cache cho mọi tài nguyên được bảo vệ
        httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        httpResponse.setHeader("Pragma", "no-cache");
        httpResponse.setDateHeader("Expires", 0);

        HttpSession session = httpRequest.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        // Dùng getServletPath() chuẩn Servlet API
        String path = httpRequest.getServletPath();

        // Chưa đăng nhập -> Lưu URL nội bộ và chuyển về login
        if (currentUser == null) {
            if (session == null) session = httpRequest.getSession(true);
            session.setAttribute("redirectAfterLogin", path);
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login?error=login_required");
            return;
        }

        String role = currentUser.getRoleName();
        boolean isAdminPath = "/admin".equals(path) || path.startsWith("/admin/");
        boolean isStaffPath = "/staff".equals(path) || path.startsWith("/staff/");

        // Kiểm tra quyền theo URL
        if (isAdminPath) {
            if (!"ADMIN".equals(role)) {
                httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
                httpRequest.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
                return;
            }
        } else if (isStaffPath) {
            if (!"ADMIN".equals(role) && !"SALES".equals(role) && !"WAREHOUSE".equals(role) && !"TECHNICAL".equals(role)) {
                httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
                httpRequest.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
```

---

## 10. Giao diện Đăng nhập `login.jsp` (Kế thừa từ `khachhang/login.html`)
- **Cấu trúc:** Bố cục chia đôi (Split Screen Layout):
  - **Cột trái:** Khối nhận diện thương hiệu CoreTech, slogan, minh họa đồ họa trên nền Dark Navy `#0F172A`, điểm nhấn gradient `#10B981`.
  - **Cột phải:** Form đăng nhập gồm Logo, tiêu đề, ô nhập **"Tên đăng nhập"** (`username`), ô nhập **"Mật khẩu"** (`password`), nút submit "Đăng nhập".
- **Chỉnh sửa quy chuẩn:**
  - Nhãn input đổi thành: **"Tên đăng nhập"** (thay vì "Email / Tên đăng nhập").
  - **Loại bỏ hoàn toàn link "Bạn là nhân viên?"** vì hệ thống sử dụng một cổng đăng nhập duy nhất cho mọi vai trò.
  - Tích hợp thông báo lỗi động qua JSTL: `${not empty error ? ... : ''}`.

---

## 11. Boundaries (Ranh giới & Quy định nghiêm ngặt)
- **Always do (Luôn làm):**
  - Đặt 100% file JSP bên trong thư mục `WEB-INF/views/`, truy cập duy nhất qua Controller/Servlet.
  - Sử dụng `request.changeSessionId()` ngay sau khi xác thực hợp lệ.
  - Xóa mật khẩu khỏi user (`user.setPassword(null)`) trước khi lưu session.
  - Phân quyền dựa trên `role_name` (`ADMIN`, `SALES`, `WAREHOUSE`, `TECHNICAL`, `CUSTOMER`).
  - Gán bộ ba header `Cache-Control: no-cache, no-store, must-revalidate`, `Pragma: no-cache`, `Expires: 0` cho các trang bảo vệ.
  - Trả về mã HTTP 403 và trang `WEB-INF/views/common/403.jsp` khi vi phạm quyền.
  - Giữ nguyên 100% tên bảng và tên cột snake_case trong SQL.
- **Never do (Tuyệt đối không làm):**
  - Đặt file JSP ở ngoài `WEB-INF` để người dùng có thể gõ trực tiếp URL.
  - Lưu mật khẩu hoặc mã băm mật khẩu trong `HttpSession`.
  - Chuyển hướng âm thầm về `/login` khi người dùng đã đăng nhập nhưng sai quyền hạn.
  - Chấp nhận giá trị `redirectAfterLogin` trỏ ra ngoài trang web (Open Redirect).

---

## 12. Success Criteria (Tiêu chí nghiệm thu)
- [ ] Mở trực tiếp link `.jsp` (ví dụ `/views/...` hoặc `/WEB-INF/...`) trên thanh địa chỉ trình duyệt $\rightarrow$ Trình duyệt nhận lỗi **404 Not Found**, không bao giờ xem được trực tiếp file JSP.
- [ ] Giao diện đăng nhập `login.jsp` hiển thị chuẩn bố cục chia đôi từ `khachhang/login.html`, tông màu `#0F172A` & `#10B981`, nhãn "Tên đăng nhập", không có link nhân viên.
- [ ] Đăng nhập thành công với mật khẩu mẫu `123456` (đã băm BCrypt `$2a$` trong `database/QLBHDTnew.sql`):
  - `admin` $\rightarrow$ `/admin/dashboard`
  - `sales01`, `kho01`, `kythuat01` $\rightarrow$ `/staff/dashboard`
  - `khach01`, `khach02` $\rightarrow$ `/home`
- [ ] Tài khoản bị khóa (`khach03` có `is_active = 0`) bị chặn và hiển thị thông báo tài khoản bị khóa.
- [ ] Khi đã đăng nhập với vai trò Khách hàng hoặc Nhân viên, nếu gõ link `/admin/dashboard` $\rightarrow$ Hệ thống phản hồi mã **403 Forbidden** và hiển thị trang `WEB-INF/views/common/403.jsp`.
- [ ] Sau khi nhấn Đăng xuất: Bấm nút **Back** trên trình duyệt $\rightarrow$ Trang không tải lại từ bộ nhớ cache mà buộc phải chuyển hướng về `/login?error=login_required` (nhờ header `no-store`).
- [ ] Kiểm tra session tại server: `currentUser.getPassword()` trả về `null`.
- [ ] Đăng nhập khi trình duyệt chưa có session (mới mở) vẫn thành công mỹ mãn, không phát sinh ngoại lệ `IllegalStateException` từ `request.changeSessionId()` nhờ gọi `request.getSession(true)` trước.
- [ ] Thử nghiệm Session Fixation: ID session trước và sau khi đăng nhập là khác nhau hoàn toàn.
- [ ] Kiểm tra kiểm soát quyền cả với URL không có dấu gạch chéo cuối (`/admin`, `/staff`) lẫn URL con (`/admin/dashboard`, `/staff/orders`): đều bị chặn chính xác.

---

## 13. Out of Scope (Tạm hoãn sang giai đoạn sau)
- Chức năng Đăng ký tài khoản mới (`/register` - sẽ lập spec riêng).
- Chức năng Quên mật khẩu qua email / OTP.
- Chức năng liên quan đến vai trò kế toán (loại bỏ hoàn toàn khỏi dự án).
