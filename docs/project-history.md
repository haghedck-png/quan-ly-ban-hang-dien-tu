# BÀN GIAO DỰ ÁN CORETECH (bản cập nhật, dành cho Gemini / Antigravity)

> Lưu file này vào `docs/project-history.md` trong thư mục dự án `C:\Users\haghe\Downloads\QLBHDT`.
> Đây là bản tóm tắt các quyết định và trạng thái, không phải bản ghi nguyên văn cuộc trò chuyện.

---

## 0. Yêu cầu cho AI khi đọc file này
1. Đọc file này, `docs/CONTEXT.md`, `docs/plan.md`, `docs/specs/auth.md`. Tóm tắt lại trong tối đa 8 dòng: dự án là gì, đã xong gì, đang ở bước nào, việc tiếp theo.
2. **Không suy đoán trạng thái.** Muốn biết bước nào đã xong thì mở code thật trong `src/main` và báo kết quả. Chỉ coi là xong khi có code chạy được, không tính phần chỉ mô tả trong docs.
3. Làm **từng bước một**, mỗi bước xong thì chạy kiểm tra thật (build, test, chạy ứng dụng), báo kết quả thật, rồi **dừng chờ mình duyệt**. Không tự sang bước sau.
4. Không in mật khẩu SQL Server (`sa`) ra log, câu trả lời hay bất kỳ file nào ngoài `src/main/resources/db.properties`.
5. Không đổi tên bảng/cột trong CSDL và không đổi `jakarta.*` sang `javax.*` nếu chưa hỏi mình.
6. Trả lời bằng tiếng Việt, ngắn gọn. Lệnh PowerShell viết trên một dòng.

## 1. Dự án và yêu cầu chấm điểm
- **CoreTech** – website quản lý bán hàng điện tử (nhóm làm). Môn **Dự án Java 1**, FPT Polytechnic, 40% điểm.
- Công nghệ: Java Servlet/JSP/JSTL, JDBC, SQL Server, Maven, Tomcat 10.1 (`jakarta.servlet`), MVC 3 lớp, Java 17.
- **Y1** đăng nhập/đăng xuất; **Y2** phân quyền ≥ 2 role; **Y3** CRUD ≥ 3 thực thể; **Y4** validate client + server. Đạt đủ Y1-Y4 là mức A; không chạy hoặc không kết nối được CSDL là rớt.
- Phải nộp: **N1** mã nguồn, **N2** script CSDL có dữ liệu, **N3** zip thư mục Publish, **N4** tài liệu hướng dẫn cài đặt và triển khai. Gói thành `MSSV_Assignment.zip`.
- Bài lab 1-4 (PolyCoffee) chỉ nộp kèm, **không liên quan**. File `yeucau_banhang.pdf` là đề môn khác, **không áp dụng**.
- Thầy yêu cầu **bỏ vai trò Kế toán**. Thầy sẽ góp ý và sửa tài liệu/sơ đồ Giai đoạn 1.

## 2. Vai trò và nghiệp vụ
- 5 vai trò: **ADMIN, SALES, WAREHOUSE, TECHNICAL, CUSTOMER**. Không viết chức năng kế toán (đối soát, hóa đơn, báo cáo kế toán). Admin xem báo cáo doanh thu.
- Khách hàng: xem, tìm kiếm, thêm giỏ hàng **không cần đăng nhập**; **phải đăng nhập mới đặt hàng**. Giỏ hàng lưu trong Session. Đặt hàng ghi Orders + OrderDetails trong **một transaction**.
- Một trang đăng nhập chung cho mọi vai trò, đăng nhập bằng `username`, chuyển hướng theo `role_name`.
- Đề xuất cho các điểm chưa chốt (nhóm chưa xác nhận): đổi trả trong 90 ngày, bảo hành 36 tháng; đơn lớn (ví dụ từ 50 triệu) vào `PENDING_APPROVAL` chờ Admin duyệt; khách chỉ tự hủy khi đơn ở `PENDING`/`PENDING_APPROVAL`; **trừ kho ngay lúc đặt hàng** (trong cùng transaction), hủy đơn thì cộng lại. Chốt trước khi làm module Đặt hàng.

## 3. Cơ sở dữ liệu (SQL Server)
- Database **`QLBHDTnew`**. File script: **`database/QLBHDTnew.sql`** (tên file là QLBHDTnew.sql, không phải database.sql). Script tự xóa và tạo lại database, tạo 12 bảng, dữ liệu mẫu, 6 câu truy vấn kiểm tra. Collation `Vietnamese_100_CI_AS`.
- Chuỗi kết nối: `jdbc:sqlserver://localhost:1433;databaseName=QLBHDTnew;encrypt=true;trustServerCertificate=true`. Tài khoản đăng nhập SQL Server lấy từ `db.properties` (không ghi vào tài liệu).
- 12 bảng, tên cột **snake_case**: `Roles(role_id, role_name)`; `Users(user_id, role_id, username, password, fullname, email, phone, is_active)`; `Categories(category_id, parent_id, category_name)`; `Products(product_id, category_id, product_name, specs, price, stock_quantity, is_available)`; `Promotions(promo_id, code, discount_type, discount_value, start_date, end_date)`; `Orders(order_id, customer_id, staff_id, promo_id, order_channel, status, shipping_address, created_date)`; `OrderDetails(order_detail_id, order_id, product_id, quantity, unit_price)`; `Reviews(review_id, user_id, product_id, rating, comment, created_date)`; `WarrantyRequests(request_id, order_detail_id, user_id, tech_staff_id, request_type, issue_description, status, created_date)`; `Suppliers(supplier_id, supplier_name, contact_info, debt_amount)`; `StockReceipts(receipt_id, supplier_id, warehouse_staff_id, receipt_date, status)`; `StockReceiptDetails(receipt_detail_id, receipt_id, product_id, quantity, import_price)`.
- Giá trị: `Orders.status` ∈ PENDING, PENDING_APPROVAL, CONFIRMED, SHIPPING, COMPLETED, CANCELLED; `order_channel` ∈ ONLINE, POS; `request_type` ∈ WARRANTY, RETURN; `discount_type` ∈ PERCENT, AMOUNT.
- Tài khoản mẫu (mật khẩu gốc `123456`, đã băm BCrypt `$2a$12$`, dài 60 ký tự): `admin` (ADMIN), `sales01` (SALES), `kho01` (WAREHOUSE), `kythuat01` (TECHNICAL), `khach01`, `khach02` (CUSTOMER), `khach03` (CUSTOMER, **bị khóa**, `is_active = 0`). Roles: 1 ADMIN, 2 SALES, 3 WAREHOUSE, 4 TECHNICAL, 5 CUSTOMER.
- **Lưu ý khi nạp CSDL:** phải chạy **cả file** trong SSMS (bỏ chọn mọi chữ rồi F5), đóng các tab cũ. Đã từng gặp: câu SELECT chỉ đọc dữ liệu cũ nếu chưa chạy lại file.
- Chỗ ERD chưa khớp use case (chờ thầy góp ý, chưa sửa): `Categories` chưa có cột trạng thái "ẩn"; chưa có bảng phiếu xuất kho, thanh toán, kiểm kê, giỏ hàng; `Products.specs` là một cột chữ nên khó lọc Socket/RAM.

## 4. Quyết định kỹ thuật đã chốt
- Package `com.coretech.{entity,dao,controller,filter,util}`. Mỗi thực thể một servlet riêng, dùng tham số `action` cho CRUD.
- Mật khẩu BCrypt (`org.mindrot:jbcrypt:0.4`, `$2a$`, cost 12), tạo bằng `PasswordUtil`.
- Kết nối CSDL đọc từ `src/main/resources/db.properties` (đã `.gitignore`).
- **Toàn bộ JSP nằm trong `WEB-INF/views/`**. `HomeServlet` ánh xạ `{"", "/home"}` (không dùng `"/"`). JSTL dùng `uri="jakarta.tags.core"`. Liên kết luôn dùng `${pageContext.request.contextPath}`.
- `LoginServlet`: `getSession(true)` trước rồi mới `changeSessionId()`, `user.setPassword(null)` trước khi lưu session, `redirectAfterLogin` chỉ nhận đường dẫn nội bộ. Chỉ cho đăng nhập khi `is_active = 1`; thông báo lỗi chung cho cả sai tên và sai mật khẩu.
- `AuthFilter`: dùng `getServletPath()`, bảo vệ `/admin`, `/admin/*`, `/staff`, `/staff/*`, `/checkout`, `/profile`, `/orders/*`, phân quyền theo `role_name` (staff = SALES, WAREHOUSE, TECHNICAL; ADMIN vào được cả hai). Chưa đăng nhập → `/login?error=login_required`; sai quyền → HTTP 403 + `403.jsp`; thêm header `Cache-Control: no-cache, no-store, must-revalidate`, `Pragma`, `Expires`.

## 5. Cách chạy ứng dụng
- Thư mục dự án: `C:\Users\haghe\Downloads\QLBHDT`. Dự án có Maven wrapper, lệnh là `.\mvn.cmd` (không phải mvnw).
- Chạy bằng dòng lệnh: `cd C:\Users\haghe\Downloads\QLBHDT; .\mvn.cmd clean package cargo:run` → `http://localhost:8080/QLBHDT/home`. Dừng: Ctrl + C.
- Hoặc chạy bằng Tomcat 10.1 trong IntelliJ (artifact war exploded) → `http://localhost:8080/QLBHDT_war_exploded/home` (nên đặt Application context là `/QLBHDT`).
- **Chỉ chạy một cách tại một thời điểm** (cổng 8080). Tomcat 9 không dùng được vì dự án dùng `jakarta`.
- SQL Server phải đang chạy, bật TCP/IP cổng 1433 và chế độ đăng nhập SQL Server and Windows.
- Thư mục `design/` là bản sao giao diện HTML mẫu của nhóm (khachhang, Nhanvien, logo), chỉ để tham khảo, **không đóng gói khi nộp**. Bản gốc ở `C:\Users\haghe\Downloads\ytuongdientu`.

## 6. Trạng thái hiện tại
Kế hoạch gồm 7 bước (`docs/plan.md`):

| Bước | Nội dung | Trạng thái |
|---|---|---|
| 1 | Maven, `DBConnection`, `db.properties`, `EncodingFilter`, kết nối `QLBHDTnew` | Xong |
| 2 | `PasswordUtil` BCrypt, băm mật khẩu mẫu, test JUnit (2 test qua) | Xong |
| 3 | Entity `User`, `Role`, `UserDAO.findByUsername` (đã chạy thật: admin, khach03 bị khóa, tên không tồn tại trả null) | Xong |
| 4 | Khung views, `HomeServlet`, dashboard admin/staff, `403.jsp` | Xong |
| 5 | `LoginServlet`, `login.jsp` chuyển từ `design/khachhang/login.html` | Xong (đã chạy thật) |
| 6 | `AuthFilter` | Xong; nhóm đã tự kiểm tra khách hàng mở `/admin/dashboard` ra 403. Còn cần xác nhận: chưa đăng nhập bị chuyển về login và quay lại đúng trang; `sales01` vào `/admin/dashboard` (403) và `/staff/dashboard` (được); `admin` vào cả hai |
| 7 | `LogoutServlet`, nút Đăng xuất trên các trang, kiểm tra nút Back, rà soát bảo mật module đăng nhập | **Chưa làm (việc tiếp theo)** |

## 7. Việc còn lại (theo thứ tự)
1. Hoàn tất Bước 7, rà soát code (code-review, bảo mật), tạo Git với `.gitignore` chặn `db.properties`, `target/`, `.idea/`, `design/`, `*.iml`.
2. Spec và làm **Đăng ký tài khoản** (username không trùng, validate client + server). Link "Đăng ký ngay" ở trang đăng nhập đang tạm trỏ `/register`.
3. **CRUD Danh mục → Sản phẩm → Người dùng/nhân viên** (Y3), kiểm tra ràng buộc khóa ngoại khi xóa; validate client + server (Y4). Chỉ ADMIN truy cập `/admin/*`.
4. Phía khách: trang chủ (từ `design/khachhang/index.html`, tách `header/menu/footer`), danh sách, tìm kiếm, chi tiết, giỏ hàng (Session), đặt hàng (transaction), lịch sử đơn. Ở trang chủ, nút "Khu vực Admin/Nhân viên" chỉ hiện cho đúng vai trò.
5. Nếu còn thời gian: nhập kho/nhà cung cấp, bảo hành/đổi trả, đánh giá, khuyến mãi, thống kê doanh thu (Admin).
6. Đóng gói: tài liệu hướng dẫn cài đặt (N4, có ảnh minh họa), WAR (N3), `QLBHDTnew.sql` (N2), mã nguồn (N1), `MSSV_Assignment.zip`. Nhớ loại `.idea`, `target`, `db.properties` thật.
7. Sửa tài liệu Giai đoạn 1 và sơ đồ theo góp ý của thầy.

## 8. Quy trình làm việc đã dùng
Mỗi module: interview-me → spec (`docs/specs/<tên>.md`, mình duyệt) → writing-plans (`docs/plan.md`, mình duyệt) → làm từng bước nhỏ (TDD + verification-before-completion, báo kết quả chạy thật) → code-review + security. Mỗi prompt gọi 1 đến 2 skill, không gọi cả bộ. Nếu công cụ không có skill thì thay bằng yêu cầu mô tả bằng lời cùng quy trình trên.

## 9. Thông tin còn thiếu
- Số thành viên nhóm, phân công, hạn nộp; phiên bản IntelliJ (Community hay Ultimate).
- Các điểm "đề xuất" ở mục 2 cần nhóm xác nhận.
