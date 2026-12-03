# Spec: Module CRUD Sản phẩm (`/admin/products`) — V1

## 1. Mục tiêu (Objective)
Xây dựng module quản lý sản phẩm cho quản trị viên (`ADMIN`) tại đường dẫn `/admin/products` — hoàn thiện thực thể CRUD thứ 2 cho tiêu chí **Y3** (CRUD ≥ 3 thực thể) và **Y4** (validate client + server), đồng bộ với kiến trúc JPA/Hibernate 6 và khung giao diện quản trị Dark Navy/Emerald hiện có.

## 2. Công nghệ & Lệnh thực thi (Tech Stack & Commands)
- **Stack:** Java 17, Jakarta EE 10 (`jakarta.servlet.*`, `jakarta.persistence.*`, JSTL 3.0 `jakarta.tags.core`), Hibernate ORM `6.4.4.Final`, SQL Server (`QLBHDTnew`, collation `Vietnamese_100_CI_AS`), Apache Tomcat `10.1.62`, JUnit `5.10.2`, HTML5 + CSS thuần (`admin.css`).
- **Build & Test:** `.\mvn.cmd test` | `.\mvn.cmd clean package`
- **Chạy ứng dụng tạm (offset port 18080):** `.\mvn.cmd cargo:run "-Dcargo.port.offset=10000"`

## 3. Lược đồ CSDL thật (`database/QLBHDTnew.sql`)
Giữ nguyên 100% tên bảng/cột snake_case và `hibernate.hbm2ddl.auto = none`:

- **Bảng `Products` (7 cột thật, 12 bản ghi mẫu):**
  - `product_id INT IDENTITY(1,1) PRIMARY KEY`
  - `category_id INT NOT NULL` (`FK_Products_Categories` → `Categories(category_id)`)
  - `product_name NVARCHAR(200) NOT NULL`
  - `specs NVARCHAR(500) NULL`
  - `price DECIMAL(12,0) NOT NULL CHECK (price >= 0)` (VNĐ, ánh xạ `BigDecimal`)
  - `stock_quantity INT NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0)`
  - `is_available BIT NOT NULL DEFAULT 1` (`1`: đang bán, `0`: ngừng bán/ẩn)
- **3 bảng có khóa ngoại tham chiếu tới `Products(product_id)`:**
  - `OrderDetails(product_id)` (`FK_OrderDetails_Products`)
  - `Reviews(product_id)` (`FK_Reviews_Products`)
  - `StockReceiptDetails(product_id)` (`FK_ReceiptDetails_Products`)

## 4. Quyết định nghiệp vụ đã chốt (V1)
1. **Ảnh sản phẩm:** Giữ nguyên 7 cột thật của bảng `Products` trong `QLBHDTnew.sql`; chưa thêm cột ảnh ở V1.
2. **Xóa & trạng thái bán:** Áp dụng phương án **(A)** — chặn xóa cứng khi sản phẩm có dữ liệu liên quan ở bất kỳ bảng nào trong `OrderDetails`, `Reviews`, `StockReceiptDetails` kèm thông báo rõ số lượng bản ghi liên quan từng bảng; đồng thời cung cấp thao tác `POST` riêng để **Ngừng bán / Mở bán lại** (`toggle` cập nhật `is_available`). Sản phẩm chưa phát sinh tham chiếu FK vẫn cho xóa cứng.
3. **Tìm kiếm, lọc & phân trang:** Hỗ trợ lọc qua `GET` query params theo từ khóa tên sản phẩm (`keyword`), danh mục (`category_id`), trạng thái (`status`: `all` / `available` / `unavailable` / `out_of_stock`), kèm phân trang **10 sản phẩm/trang** (`page`).
4. **Danh mục & trùng tên:** Cho phép gắn sản phẩm vào mọi danh mục đang tồn tại trong `Categories` (cả gốc và con); chặn trùng `product_name` không phân biệt hoa thường (trim chuỗi, loại trừ chính `product_id` khi cập nhật).

## 5. Lộ trình triển khai 2 bước

### Bước 1: Tầng Entity, DAO & Kiểm thử CSDL thật
- Tạo `src/main/java/com/coretech/entity/Product.java`: ánh xạ 7 cột snake_case, `@ManyToOne(fetch = FetchType.LAZY)` sang `Category` (chỉ đọc), `@Transient` cho `categoryName`, `orderDetailCount`, `reviewCount`, `stockReceiptDetailCount`.
- Chỉnh sửa `src/main/resources/META-INF/persistence.xml`: đăng ký `<class>com.coretech.entity.Product</class>`.
- Tạo `src/main/java/com/coretech/dao/ProductDAO.java`: dùng `JPAUtil.getEntityManager()` đóng trong `finally`, bọc `EntityTransaction` có `rollback` khi lỗi, 100% JPQL/Native Query có tham số (`:param`), hỗ trợ `findFiltered`, `countFiltered`, `findById`, `existsByName`, `countOrderDetails`, `countReviews`, `countStockReceiptDetails`, `insert`, `update`, `updateAvailability`, `delete`.
- Tạo `src/test/java/com/coretech/dao/ProductDAOTest.java`: kiểm thử thật trên `QLBHDTnew`, tự dọn dữ liệu tạm trong `finally` và giữ nguyên đúng 12 dòng.

### Bước 2: Controller, Giao diện Admin, Unit Test & E2E Tomcat 10.1
- Tạo `src/main/java/com/coretech/controller/admin/AdminProductServlet.java` (`@WebServlet("/admin/products")`): PRG, validate server (tên 2–200 ký tự, `specs` ≤ 500 ký tự, `category_id` tồn tại, `price` nguyên ≥ 0 tối đa 12 chữ số, `stock_quantity` nguyên ≥ 0, trùng tên, ràng buộc FK khi xóa), bắt `RuntimeException` và mã SQL Server `547`/`2627`, ghi log qua `java.util.logging.Logger`.
- Tạo `src/main/webapp/WEB-INF/views/admin/products.jsp` (tái sử dụng `admin.css` + `_sidebar.jsp`, 100% `<c:out>` chống XSS, validate JS khớp server) và kích hoạt link **Quản lý sản phẩm** trên `_sidebar.jsp` và `dashboard.jsp`.
- Tạo `src/test/java/com/coretech/controller/admin/AdminProductServletTest.java` và kiểm thử hồi quy E2E trên Tomcat 10.1.

## 6. Ranh giới (Boundaries)
- **Always:** Phân quyền `/admin/products` qua `AuthFilter` (chỉ `ADMIN`), dùng `${pageContext.request.contextPath}`, UTF-8 chuẩn, chạy `.\mvn.cmd test` xanh 100% sau mỗi bước.
- **Ask first:** Mọi thay đổi schema `QLBHDTnew.sql` hoặc thêm dependency mới vào `pom.xml`.
- **Never:** Ghi/in mật khẩu SQL Server vào code/log/tài liệu, đổi `jakarta.*` sang `javax.*`, thêm chức năng kế toán (`ACCOUNTANT`), làm gộp module Người dùng trong phạm vi này.

## 7. Tiêu chí nghiệm thu (Success Criteria)
- Bước 1: Toàn bộ test cũ + `ProductDAOTest` PASS (`BUILD SUCCESS`), bảng `Products` giữ nguyên 12 dòng mẫu sau test.
- Bước 2: Toàn bộ unit test + E2E trên Tomcat 10.1 đạt (phân quyền 302/403, danh sách + lọc + phân trang 10/trang, thêm/sửa/toggle trạng thái, chặn xóa khi dính FK ở 3 bảng, xóa thành công sản phẩm tạm và giữ nguyên 12 dòng).

## 8. Ngoài phạm vi — Deferred (V2)
- Cột ảnh sản phẩm (`image_url` / upload file ảnh) sẽ thực hiện ở V2 khi nhóm thống nhất cập nhật ERD và `QLBHDTnew.sql`.
- Lọc sâu theo từng thông số kỹ thuật (`RAM`, `CPU`, `Socket`) vì cột `specs` hiện là một chuỗi văn bản.
