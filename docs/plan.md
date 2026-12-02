# Kế hoạch triển khai Chi tiết: Module Xác thực & Phân quyền (Auth & Filter)

- **Tài liệu đặc tả cơ sở:** [docs/specs/auth.md](file:///c:/Users/haghe/Downloads/QLBHDT/docs/specs/auth.md)
- **Mục tiêu:** Xây dựng hoàn chỉnh và an toàn phân hệ Đăng nhập, Đăng xuất, Phân quyền (Y1, Y2) theo mô hình Classic MVC 3-Layer.
- **Nguyên tắc thực hiện:** Chia thành các bước nhỏ độc lập. Mỗi bước đều có phương pháp kiểm thử cụ thể (Verification) chạy được ngay trước khi bước sang giai đoạn tiếp theo.

---

## Danh sách các bước triển khai

```
[Bước 1] Nền tảng Maven, .gitignore & Kết nối CSDL qua db.properties
   │
   ▼
[Bước 2] Tiện ích PasswordUtil & Cập nhật mã băm BCrypt trong database/QLBHDTnew.sql
   │
   ▼
[Bước 3] Tầng Entity & DAO (User, Role, UserDAO)
   │
   ▼
[Bước 4] Khung Views trong WEB-INF/views/ & Các Servlet Dashboard
   │
   ▼
[Bước 5] Giao diện login.jsp & Xử lý Đăng nhập an toàn (LoginServlet)
   │
   ▼
[Bước 6] Bộ lọc Phân quyền theo role_name & Chống Cache (AuthFilter)
   │
   ▼
[Bước 7] Xử lý Đăng xuất (LogoutServlet) & Kiểm thử an ninh toàn diện
```

---

## Bước 1: Nền tảng Maven, `.gitignore`, EncodingFilter & Kết nối CSDL qua `db.properties`

### 1.1. Mục tiêu
- Cấu hình file `pom.xml` chuẩn Maven Webapp hỗ trợ import và chạy trực tiếp trên Eclipse với Apache Tomcat 10.1 (`jakarta.servlet-api:6.0.0`), JSTL 2.0 (taglib `uri="jakarta.tags.core"`), MS SQL Server JDBC, và thư viện jBCrypt. Thêm `<finalName>QLBHDT</finalName>`.
- Tạo `EncodingFilter.java` lọc UTF-8 ngay từ Bước 1 cho toàn bộ request/response.
- Tạo cấu hình kết nối CSDL bảo mật bằng `db.properties`, đọc cấu hình động trong `DBConnection.java`, loại trừ file cấu hình trong `.gitignore`. File tài liệu chỉ ghi `db.password=<mat_khau_sa>` làm mẫu, mật khẩu thực tế chỉ lưu trong file cục bộ.

### 1.2. File tạo / chỉnh sửa
- `pom.xml` (tạo mới ở thư mục gốc, cấu hình Eclipse + Tomcat 10.1, `<finalName>QLBHDT</finalName>`)
- `.gitignore` (bổ sung `src/main/resources/db.properties`, `target/`)
- `src/main/resources/db.properties` (chứa URL `QLBHDTnew`, user, password thực tế)
- `src/main/resources/db.properties.example` (mẫu: `db.password=<mat_khau_sa>`)
- `src/main/java/com/coretech/util/DBConnection.java` (đọc từ `ClassLoader.getResourceAsStream("db.properties")`)
- `src/main/java/com/coretech/filter/EncodingFilter.java` (lọc UTF-8 với `jakarta.servlet.Filter`)
- `src/main/webapp/WEB-INF/web.xml` (chuẩn Jakarta EE 10 web-app schema)

### 1.3. Công việc chi tiết
1. Tạo `pom.xml`:
   - `packaging: war`, compiler Java 17, `<finalName>QLBHDT</finalName>`.
   - `jakarta.servlet:jakarta.servlet-api:6.0.0` (scope `provided`).
   - `org.glassfish.web:jakarta.servlet.jsp.jstl:2.0.0`.
   - `com.microsoft.sqlserver:mssql-jdbc:12.4.2.jre11`.
   - `org.mindrot:jbcrypt:0.4`.
2. Tạo `EncodingFilter.java`: Gán `request.setCharacterEncoding("UTF-8")` và `response.setCharacterEncoding("UTF-8")`.
3. Cập nhật `.gitignore` để bảo vệ file `db.properties`.
4. Tạo `db.properties` cấu hình kết nối tới `QLBHDTnew`:
   ```properties
   db.driver=com.microsoft.sqlserver.jdbc.SQLServerDriver
   db.url=jdbc:sqlserver://localhost:1433;databaseName=QLBHDTnew;encrypt=true;trustServerCertificate=true
   db.user=sa
   db.password=<mat_khau_sa>
   ```
5. Cập nhật `DBConnection.java` đọc cấu hình từ `db.properties` và cung cấp phương thức tĩnh `getConnection()`.

### 1.4. Cách kiểm tra chạy được (Verification)
- **Kiểm tra biên dịch Maven:** Chạy `mvn clean test-compile` trên terminal.
  - *Kỳ vọng:* Build thành công (`BUILD SUCCESS`), biên dịch sạch `DBConnection` và `EncodingFilter`.
- **Kiểm tra kết nối CSDL:** Viết một hàm `main` kiểm tra kết nối qua `DBConnection.getConnection()`.
  - *Kỳ vọng:* Kết nối thành công tới database `QLBHDTnew`, không ném ngoại lệ `SQLException`.

---

## Bước 2: Tiện ích PasswordUtil & Cập nhật mã băm BCrypt trong `database/QLBHDTnew.sql`

### 2.1. Mục tiêu
- Xây dựng tiện ích `PasswordUtil.java` chuẩn BCrypt (chuẩn `$2a$`, cost factor 12).
- Chạy tiện ích để sinh mã băm cho mật khẩu gốc `123456`.
- Cập nhật chuỗi băm vào toàn bộ 7 bản ghi mẫu trong `database/QLBHDTnew.sql`.
- Nhắc người dùng chạy lại toàn bộ file `database/QLBHDTnew.sql` trong SQL Server Management Studio (SSMS) và kiểm tra cột `password` bắt đầu bằng `$2a$`.

### 2.2. File tạo / chỉnh sửa
- `src/main/java/com/coretech/util/PasswordUtil.java`
- `database/QLBHDTnew.sql`

### 2.3. Công việc chi tiết
1. Viết `PasswordUtil.java`:
   - `hashPassword(String plain)`: `BCrypt.hashpw(plain, BCrypt.gensalt(12))`
   - `checkPassword(String plain, String hashed)`: `BCrypt.checkpw(plain, hashed)`
   - Hàm `main(String[] args)`: In ra màn hình mã băm BCrypt của chuỗi `"123456"`.
2. Chạy hàm `main` của `PasswordUtil` để lấy chuỗi băm thực tế (dạng `$2a$12$...`).
3. Cập nhật câu lệnh `INSERT INTO Users` trong [database/QLBHDTnew.sql](file:///c:/Users/haghe/Downloads/QLBHDT/database/QLBHDTnew.sql), thay thế chuỗi thô `'123456'` bằng chuỗi băm vừa sinh.
4. **Nhắc người dùng chạy lại script trong SSMS:** Nhắc người dùng thực thi file `database/QLBHDTnew.sql` và xác nhận bảng `Users` có cột `password` bắt đầu bằng `$2a$`.

### 2.4. Cách kiểm tra chạy được (Verification)
- Chạy hàm `main` của `PasswordUtil`:
  ```java
  String hash = PasswordUtil.hashPassword("123456");
  boolean match = PasswordUtil.checkPassword("123456", hash);
  boolean wrong = PasswordUtil.checkPassword("654321", hash);
  System.out.println("Match: " + match + " | Wrong: " + wrong);
  ```
  - *Kỳ vọng:* `Match: true | Wrong: false`.
- Kiểm tra dữ liệu trong CSDL: Chạy `SELECT user_id, username, password FROM Users;` trong SSMS, đảm bảo chuỗi mật khẩu bắt đầu bằng `$2a$`.
- Kiểm tra file `database/QLBHDTnew.sql`: Các dòng INSERT không còn mật khẩu plain text, cột `password` bắt đầu bằng `$2a$`.

---

## Bước 3: Tầng Entity & DAO (`User`, `Role`, `UserDAO`)

### 3.1. Mục tiêu
- Xây dựng entity ánh xạ đúng tên cột snake_case (`user_id`, `role_id`, `is_active`,...).
- Xây dựng `UserDAO.findByUsername(String username)` bằng `PreparedStatement`, truy vấn kết hợp bảng `Roles` để lấy `role_name`.

### 3.2. File tạo / chỉnh sửa
- `src/main/java/com/coretech/entity/Role.java` (`roleId`, `roleName`)
- `src/main/java/com/coretech/entity/User.java` (`userId`, `roleId`, `username`, `password`, `fullname`, `email`, `phone`, `isActive`, `roleName`)
- `src/main/java/com/coretech/dao/UserDAO.java`

### 3.3. Công việc chi tiết
1. Tạo class `Role.java` và `User.java` với đầy đủ getter, setter, constructor.
2. Viết `UserDAO.java`:
   - Câu lệnh SQL chuẩn:
     ```sql
     SELECT u.user_id, u.role_id, u.username, u.password, u.fullname,
            u.email, u.phone, u.is_active, r.role_name
     FROM Users u
     INNER JOIN Roles r ON u.role_id = r.role_id
     WHERE u.username = ?
     ```
   - Ánh xạ chính xác từng cột sang đối tượng `User`.

### 3.4. Cách kiểm tra chạy được (Verification)
- Viết hàm `main` kiểm thử nhanh trong `UserDAO`:
  - Tìm user `admin`: In ra `userId`, `roleName` (phải là `"ADMIN"`), `isActive` (phải là `true`).
  - Tìm user không tồn tại: Kết quả trả về `null`.
  - Tìm user bị khóa `khach03`: `isActive` trả về `false`.
  - *Kỳ vọng:* Trả về đúng thông tin khớp với dữ liệu trong database `QLBHDTnew`.

---

## Bước 4: Khung Views trong `WEB-INF/views/` & Các Servlet Điều hướng

### 4.1. Mục tiêu
- Thiết lập cấu trúc thư mục giao diện hoàn toàn trong `WEB-INF/views/`.
- Tạo các trang giao diện cơ sở: `403.jsp`, `home.jsp`, `admin/dashboard.jsp`, `staff/dashboard.jsp`.
- Viết các Controller điều hướng: `HomeServlet`, `AdminDashboardServlet`, `StaffDashboardServlet`.

### 4.2. File tạo / chỉnh sửa
- `src/main/webapp/WEB-INF/views/common/403.jsp` (Giao diện báo lỗi 403 Forbidden chuẩn Dark theme)
- `src/main/webapp/WEB-INF/views/client/home.jsp`
- `src/main/webapp/WEB-INF/views/admin/dashboard.jsp`
- `src/main/webapp/WEB-INF/views/staff/dashboard.jsp`
- `src/main/java/com/coretech/controller/HomeServlet.java` (ánh xạ `@WebServlet({"", "/home"})` - không dùng `"/"` để không chiếm servlet mặc định phục vụ static resources)
- `src/main/java/com/coretech/controller/admin/AdminDashboardServlet.java` (`/admin/dashboard`, `/admin`)
- `src/main/java/com/coretech/controller/staff/StaffDashboardServlet.java` (`/staff/dashboard`, `/staff`)

### 4.3. Công việc chi tiết
1. Tạo trang `403.jsp` thông báo rõ lỗi truy cập bị từ chối với nút điều hướng quay về trang chủ hoặc đăng xuất.
2. Tạo các trang Dashboard hiển thị lời chào (`Xin chào, ${currentUser.fullname} - Vai trò: ${currentUser.roleName}`).
3. Viết các Servlet thực hiện forward request vào các file jsp tương ứng trong `WEB-INF/views/`.

### 4.4. Cách kiểm tra chạy được (Verification)
- Mở trình duyệt gõ trực tiếp URL `http://localhost:8080/QLBHDT/WEB-INF/views/common/403.jsp`.
  - *Kỳ vọng:* Trình duyệt báo lỗi **404 Not Found** (chứng minh thư mục `WEB-INF` được bảo vệ tuyệt đối).
- Mở URL `http://localhost:8080/QLBHDT/home`.
  - *Kỳ vọng:* Hiển thị nội dung trang `home.jsp`.

---

## Bước 5: Giao diện `login.jsp` & Xử lý Đăng nhập An toàn (`LoginServlet`)

### 5.1. Mục tiêu
- Xây dựng giao diện `login.jsp` bố cục chia đôi theo mẫu `khachhang/login.html`, bảng màu Navy `#0F172A` và Xanh ngọc `#10B981`, nhãn "Tên đăng nhập", bỏ link nhân viên.
- Viết `LoginServlet`:
  - Gọi `request.getSession(true)` TRƯỚC.
  - Gọi `request.changeSessionId()` để chống Session Fixation.
  - Gọi `user.setPassword(null)` trước khi lưu vào session.
  - Chuyển hướng an toàn (chống Open Redirect).

### 5.2. File tạo / chỉnh sửa
- `src/main/webapp/WEB-INF/views/auth/login.jsp`
- `src/main/java/com/coretech/controller/LoginServlet.java` (`/login`)
- `src/main/java/com/coretech/filter/EncodingFilter.java` (lọc UTF-8 cho toàn bộ request/response)

### 5.3. Công việc chi tiết
1. Xây dựng `login.jsp`:
   - Bố cục 2 cột (Cột trái: Logo CoreTech, slogan đồ điện tử công nghệ; Cột phải: Form đăng nhập).
   - Ô nhập: `username` (Nhãn: "Tên đăng nhập") và `password` (Nhãn: "Mật khẩu").
   - Hiển thị thông báo lỗi và trạng thái động: `${error}`, đồng thời bắt các query parameters: `?error=login_required` ("Vui lòng đăng nhập để tiếp tục") và `?message=logged_out` ("Bạn đã đăng xuất").
   - Script JavaScript validate rỗng và trim khoảng trắng trước khi gửi form.
2. Xây dựng `LoginServlet.java`:
   - `doGet`: Kiểm tra nếu đã có session hợp lệ $\rightarrow$ điều hướng thẳng vào dashboard tương ứng. Ngược lại forward vào `login.jsp`.
   - `doPost`: Validate dữ liệu, tìm user qua `UserDAO`, so khớp mật khẩu bằng `PasswordUtil.checkPassword()`, kiểm tra `is_active == 1`.
   - **Xử lý session an toàn:**
     ```java
     HttpSession session = request.getSession(true);
     request.changeSessionId();
     user.setPassword(null);
     session.setAttribute("currentUser", user);
     session.setMaxInactiveInterval(1800);
     ```
   - Điều hướng theo `roleName` hoặc đường dẫn nội bộ hợp lệ `redirectAfterLogin`.

### 5.4. Cách kiểm tra chạy được (Verification)
- **Test 1 (Đăng nhập lần đầu - chưa có session):** Mở cửa sổ ẩn danh mới tinh, nhập tài khoản `admin` / `123456`.
  - *Kỳ vọng:* Đăng nhập thành công, không gặp ngoại lệ `IllegalStateException`, chuyển hướng về `/admin/dashboard`.
- **Test 2 (Chống Session Fixation):** Dùng DevTools (F12) kiểm tra Cookie `JSESSIONID` trước và sau khi submit form.
  - *Kỳ vọng:* Giá trị `JSESSIONID` thay đổi sang một chuỗi mới.
- **Test 3 (Bảo mật Session):** In `currentUser.getPassword()` từ session ra console.
  - *Kỳ vọng:* Giá trị là `null`.
- **Test 4 (Tài khoản bị khóa):** Đăng nhập với `khach03` / `123456` (`is_active = 0`).
  - *Kỳ vọng:* Báo lỗi rõ ràng: *"Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên."*.
- **Test 5 (Sai mật khẩu):** Đăng nhập `admin` / `sai_mat_khau`.
  - *Kỳ vọng:* Báo lỗi: *"Tên đăng nhập hoặc mật khẩu không chính xác."*.

---

## Bước 6: Bộ lọc Phân quyền theo `role_name` & Chống Cache (`AuthFilter`)

### 6.1. Mục tiêu
- Triển khai `AuthFilter` bảo vệ: `/admin`, `/admin/*`, `/staff`, `/staff/*`, `/checkout`, `/profile`, `/orders/*`.
- Sử dụng `request.getServletPath()`.
- Kiểm tra quyền dựa trên `user.getRoleName()`.
- Gán header chống cache (`Cache-Control: no-cache, no-store, must-revalidate`).
- Phản hồi mã HTTP 403 và forward tới `WEB-INF/views/common/403.jsp` khi sai quyền.

### 6.2. File tạo / chỉnh sửa
- `src/main/java/com/coretech/filter/AuthFilter.java`

### 6.3. Công việc chi tiết
1. Khai báo annotation `@WebFilter(urlPatterns = {"/admin", "/admin/*", "/staff", "/staff/*", "/checkout", "/profile", "/orders/*"})`.
2. Gán 3 header chống cache cho phản hồi.
3. Lấy đường dẫn qua `httpRequest.getServletPath()`.
4. Kiểm tra điều kiện:
   - `isAdminPath`: `/admin`.equals(path) || path.startsWith("/admin/")
   - `isStaffPath`: `/staff`.equals(path) || path.startsWith("/staff/")
5. Xử lý phân nhánh:
   - Chưa đăng nhập: Lưu `redirectAfterLogin` (chỉ đường dẫn nội bộ) và redirect về `/login?error=login_required`.
   - Đã đăng nhập nhưng sai quyền: `httpResponse.setStatus(403);` và forward sang `/WEB-INF/views/common/403.jsp`.

### 6.4. Cách kiểm tra chạy được (Verification)
- **Test 1 (Chặn khách chưa đăng nhập):** Mở ẩn danh gõ `http://localhost:8080/QLBHDT/admin` hoặc `http://localhost:8080/QLBHDT/admin/dashboard`.
  - *Kỳ vọng:* Lập tức chuyển hướng về `/login?error=login_required`.
- **Test 2 (Kiểm tra mã 403 Forbidden):** Đăng nhập với tài khoản Khách hàng `khach01`, sau đó gõ URL `/admin/dashboard` hoặc `/admin`.
  - *Kỳ vọng:* Tab mạng (F12 Network) trả về mã trạng thái **HTTP 403**, màn hình hiển thị trang `403.jsp` (không bị đẩy về trang login).
- **Test 3 (Nhân viên vào admin):** Đăng nhập `sales01`, gõ `/admin` $\rightarrow$ Nhận trang 403. Gõ `/staff` hoặc `/staff/dashboard` $\rightarrow$ Cho phép truy cập.

---

## Bước 7: Module Đăng xuất (`LogoutServlet`) & Kiểm thử An ninh Toàn diện

### 7.1. Mục tiêu
- Xây dựng `LogoutServlet` thực hiện hủy session an toàn.
- Kiểm thử cơ chế Anti-caching: nút Back trên trình duyệt không thể tải lại trang nội bộ sau khi đăng xuất.

### 7.2. File tạo / chỉnh sửa
- `src/main/java/com/coretech/controller/LogoutServlet.java` (`/logout`)

### 7.3. Công việc chi tiết
1. Viết `LogoutServlet`:
   ```java
   HttpSession session = request.getSession(false);
   if (session != null) {
       session.invalidate();
   }
   response.sendRedirect(request.getContextPath() + "/login?message=logged_out");
   ```
2. Thêm nút "Đăng xuất" trên giao diện `admin/dashboard.jsp` và `staff/dashboard.jsp`.

### 7.4. Cách kiểm tra chạy được (Verification)
- **Test 1 (Đăng xuất thành công):** Đang ở Dashboard, bấm nút "Đăng xuất".
  - *Kỳ vọng:* Chuyển hướng về `/login?message=logged_out`.
- **Test 2 (Kiểm tra nút Back của trình duyệt):** Sau khi đăng xuất, bấm nút **Back** trên thanh công cụ của trình duyệt.
  - *Kỳ vọng:* Trình duyệt không load lại trang Dashboard từ bộ nhớ đệm (cache), mà gửi request lên server $\rightarrow$ Filter bắt được do session đã bị hủy $\rightarrow$ Lập tức chuyển hướng về `/login?error=login_required`.
- **Test 3 (Tổng kết tiêu chí Y1 & Y2):** Chạy toàn bộ các kịch bản kiểm thử từ Bước 1 đến Bước 7 đảm bảo đạt 100% tiêu chí nghiệm thu.

---

## Bảng tổng hợp Tiêu chí nghiệm thu (Checklist)

| Mục kiểm thử | Yêu cầu kỹ thuật | Trạng thái |
|---|---|:---:|
| Kết nối CSDL | Kết nối thành công CSDL `QLBHDTnew` qua `db.properties` | Chờ duyệt |
| Bảo mật CSDL | File `db.properties` được loại trừ trong `.gitignore` | Chờ duyệt |
| Mã hóa mật khẩu | `database/QLBHDTnew.sql` dùng mã băm BCrypt `$2a$` tạo từ `PasswordUtil` | Chờ duyệt |
| Session Fixation | `getSession(true)` gọi trước, `changeSessionId()` cấp ID mới | Chờ duyệt |
| Xóa Password trong Session | `currentUser.getPassword()` trong Session bằng `null` | Chờ duyệt |
| Chặn tài khoản khóa | `is_active = 0` bị từ chối đăng nhập kèm thông báo | Chờ duyệt |
| Bảo vệ trang JSP | Gõ trực tiếp link `.jsp` hoặc `/WEB-INF/...` trả về 404 Not Found | Chờ duyệt |
| Phân quyền theo role_name | `/admin` & `/admin/*` chỉ cho `ADMIN`, `/staff` & `/staff/*` cho nhân viên | Chờ duyệt |
| Xử lý vi phạm quyền | Sai quyền trả về HTTP 403 và trang `403.jsp` (không chuyển về login) | Chờ duyệt |
| Chống xem lại bằng nút Back | Header `Cache-Control: no-store` ngăn nút Back xem lại trang nội bộ | Chờ duyệt |
