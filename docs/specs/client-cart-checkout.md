# Spec: Module Giỏ hàng, Đặt hàng & Lịch sử đơn hàng (`/cart`, `/checkout`, `/orders`) — V1

## 1. Mục tiêu (Objective)
Xây dựng trọn vẹn luồng mua hàng trực tuyến phía Khách hàng trên hệ thống CoreTech: quản lý giỏ hàng trong `HttpSession`, đặt hàng nguyên tử trong một `EntityTransaction` (luôn dùng giá thật từ DB, trừ tồn kho tức thì, tự phân loại trạng thái đơn lớn), và xem lịch sử / chi tiết / tự hủy đơn cá nhân an toàn chống IDOR.

## 2. Công nghệ & Lệnh thực thi (Tech Stack & Commands)
- **Stack:** Java 17, Jakarta EE 10 (`jakarta.servlet.*`, `jakarta.persistence.*`, JSTL 3.0 `jakarta.tags.core` / `jakarta.tags.fmt` / `jakarta.tags.functions`), Hibernate ORM `6.4.4.Final`, SQL Server (`QLBHDTnew`, collation `Vietnamese_100_CI_AS`), Apache Tomcat `10.1.62`, JUnit `5.10.2`, HTML5 + CSS thuần (`client.css` hệ màu Hybrid Dark Navy `#0F172A` + nền sáng `#F8FAFC`/`#FFFFFF` + điểm nhấn Emerald `#059669`/`#10B981`).
- **Build & Test:** `.\mvn.cmd test` | `.\mvn.cmd clean package`
- **Chạy ứng dụng tạm (offset port 18080):** `.\mvn.cmd cargo:run "-Dcargo.port.offset=10000"`

## 3. Lược đồ CSDL liên quan (`database/QLBHDTnew.sql`)
Giữ nguyên 100% tên bảng/cột snake_case và `hibernate.hbm2ddl.auto = none`:
- **Không có bảng giỏ hàng** trong `QLBHDTnew` → giỏ hàng lưu trong `HttpSession`.
- **Bảng `Orders` (8 cột):**
  - `order_id` (`INT IDENTITY(1,1) PK`)
  - `customer_id` (`INT NOT NULL`, FK → `Users(user_id)`)
  - `staff_id` (`INT NULL`, FK → `Users(user_id)`)
  - `promo_id` (`INT NULL`, FK → `Promotions(promo_id)`)
  - `order_channel` (`VARCHAR(10) NOT NULL`, `CHECK IN ('ONLINE', 'POS')`)
  - `status` (`VARCHAR(20) NOT NULL DEFAULT 'PENDING'`, `CHECK IN ('PENDING', 'PENDING_APPROVAL', 'CONFIRMED', 'SHIPPING', 'COMPLETED', 'CANCELLED')`)
  - `shipping_address` (`NVARCHAR(255) NOT NULL`)
  - `created_date` (`DATETIME NOT NULL DEFAULT GETDATE()`)
- **Bảng `OrderDetails` (5 cột):**
  - `order_detail_id` (`INT IDENTITY(1,1) PK`)
  - `order_id` (`INT NOT NULL`, FK → `Orders(order_id)`)
  - `product_id` (`INT NOT NULL`, FK → `Products(product_id)`)
  - `quantity` (`INT NOT NULL`, `CHECK (quantity > 0)`)
  - `unit_price` (`DECIMAL(12,0) NOT NULL`, `CHECK (unit_price >= 0)`)
- **Dữ liệu mẫu:** 6 đơn hàng (`order_id` 1–6) và 10 chi tiết (`order_detail_id` 1–10) của `khach01` (`user_id = 5`: đơn #1, #2, #5) và `khach02` (`user_id = 6`: đơn #3, #4, #6).

## 4. Quyết định nghiệp vụ đã chốt (V1)
1. **Phân quyền truy cập (Phương án A):** Giữ nguyên `AuthFilter` hiện tại (`/cart` công khai cho khách vãng lai; `/checkout`, `/checkout/*`, `/orders`, `/orders/*` yêu cầu đăng nhập với mọi vai trò trong `AUTHENTICATED_ROLES`). Mọi truy vấn xem/hủy đơn bắt buộc kiểm tra đồng thời `order.customerId == currentUser.userId` ở cả DAO lẫn Servlet để chống IDOR tuyệt đối.
2. **Trừ tồn kho & trạng thái khởi tạo đơn mới:**
   - Khi đặt hàng, trừ trực tiếp `Products.stock_quantity` trong cùng một `EntityTransaction` bằng câu lệnh cập nhật có điều kiện nguyên tử (`WHERE productId = :id AND isAvailable = true AND stockQuantity >= :qty`), sắp xếp `productId` tăng dần để tránh deadlock. Nếu bất kỳ sản phẩm nào không tồn tại, ngừng bán hoặc không đủ tồn kho → ném `OrderBusinessException` và rollback toàn bộ transaction.
   - Không tin giá/tổng tiền gửi từ client: mọi `unit_price` và `totalAmount` phải tính từ cột `Products.price` thật trong DB.
   - Nếu `totalAmount >= 50.000.000` (`50000000`) → gán `status = 'PENDING_APPROVAL'`, ngược lại gán `'PENDING'`; `order_channel = 'ONLINE'`, `staff_id = NULL`.
3. **Khách tự hủy đơn hàng:** Cho phép khách tự hủy đơn qua `POST` khi đúng chủ đơn (`customer_id == currentUser.userId`) VÀ trạng thái hiện tại là `'PENDING'` hoặc `'PENDING_APPROVAL'`. Thực hiện `UPDATE` trạng thái có điều kiện nguyên tử sang `'CANCELLED'` trước; chỉ khi số dòng ảnh hưởng `== 1` mới hoàn lại đúng `stock_quantity` từng sản phẩm trong cùng một `EntityTransaction` (chống IDOR và chống race condition bấm hủy 2 lần hoàn kho đúp).
4. **Mã khuyến mãi & lộ trình triển khai:** V1 đặt hàng mới luôn lưu `promo_id = NULL` (ô nhập mã khuyến mãi đẩy sang V2; đơn mẫu cũ #2/#4 có `promo_id` vẫn đọc/hiển thị bình thường). Triển khai chia thành **3 bước độc lập**.

## 5. Lộ trình triển khai 3 bước

### Bước 1: Entity `Order`, `OrderDetail`, `OrderDAO` nguyên tử & `OrderDAOTest`
- Tạo `src/main/java/com/coretech/entity/Order.java` và `src/main/java/com/coretech/entity/OrderDetail.java` ánh xạ chính xác các cột thật trong `QLBHDTnew.sql`, kèm trường `@Transient` (`items`, `totalAmount`, `totalQuantity`, `promoCode`, `productName`, `categoryName`) để tránh `LazyInitializationException`.
- Đăng ký `Order` và `OrderDetail` trong `src/main/resources/META-INF/persistence.xml`.
- Tạo `src/main/java/com/coretech/dao/OrderDAO.java` gồm:
  - Ngoại lệ nghiệp vụ `OrderBusinessException`.
  - `placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities)`: validate đầu vào, sắp xếp `productId` tăng dần, kiểm tra & trừ kho nguyên tử, tính tổng tiền thật, phân loại `PENDING`/`PENDING_APPROVAL`, lưu `Orders` + `OrderDetails` trong 1 `EntityTransaction`.
  - `findByUserId(int userId)`: trả danh sách đơn mới nhất trước (`order_id DESC`) kèm tổng tiền, tổng số lượng, mã khuyến mãi (nếu có).
  - `findByIdAndUserId(int orderId, int userId)`: chỉ trả đơn kèm đầy đủ `items` (`productName`, `categoryName`) khi khớp chủ đơn; sai chủ hoặc không tồn tại trả `null`.
  - `cancelOrderByCustomer(int orderId, int userId)`: cập nhật điều kiện sang `CANCELLED` trước, hoàn lại `stock_quantity` trong cùng transaction.
- Tạo `src/test/java/com/coretech/dao/OrderDAOTest.java` kiểm thử trực tiếp trên `QLBHDTnew` (dọn sạch mọi bản ghi tạm và khôi phục nguyên trạng `stock_quantity` trong `finally`).

### Bước 2: Giỏ hàng (`/cart`) & Đặt hàng (`/checkout`)
- Model giỏ hàng `CartItem` lưu trong `HttpSession`; `CartServlet` (`/cart`: xem, `add`, `update`, `remove`, `clear`, đồng bộ giá/kho thật từ DB, chặn vượt tồn kho và chặn sản phẩm `is_available = 0`).
- `CheckoutServlet` (`/checkout`: GET hiển thị tóm tắt đơn hàng từ DB + địa chỉ nhận hàng; POST validate client + server `shipping_address`, gọi `OrderDAO.placeOrder(...)`, xóa giỏ khi thành công, PRG sang kết quả/lịch sử).
- Giao diện `cart.jsp`, `checkout.jsp`, cập nhật `_header.jsp` (badge tổng số lượng giỏ hàng), kích hoạt nút `Thêm vào giỏ hàng` trên `product-detail.jsp`, mở rộng `client.css`.
- Unit Test (`CartServletTest`, `CheckoutServletTest`) và E2E thật trên Tomcat 10.1.

### Bước 3: Lịch sử, Chi tiết & Hủy đơn hàng cá nhân (`/orders`)
- `OrderHistoryServlet` (`/orders`: GET danh sách đơn cá nhân & chi tiết đơn kiểm tra quyền sở hữu chống IDOR; POST hủy đơn `PENDING`/`PENDING_APPROVAL` qua `OrderDAO.cancelOrderByCustomer` + PRG).
- Giao diện `orders.jsp` (hoặc kèm `order-detail.jsp`), gắn liên kết `Đơn hàng` trên `_header.jsp`.
- Unit Test (`OrderHistoryServletTest`, có kịch bản IDOR `khach01` thử truy cập/hủy đơn của `khach02`) và E2E thật trên Tomcat 10.1.

## 6. Chiến lược kiểm thử (Testing Strategy)
- **DAO Integration Tests (`JUnit 5` trên `QLBHDTnew`):** `OrderDAOTest` phủ 5 kịch bản: đọc đơn mẫu & chống IDOR; đặt đơn `< 50 triệu` (`PENDING`); đặt đơn `>= 50 triệu` (`PENDING_APPROVAL`); hủy đơn & chống hủy đúp/sai chủ; rollback nguyên tử khi thiếu hàng hoặc sản phẩm ngừng bán (ID `5`, ID `12`).
- **Servlet Unit Tests (`JUnit 5` với stub DAO & proxy HTTP):** phủ validate, PRG, đồng bộ giá thật từ DB, IDOR.
- **E2E trên Tomcat 10.1:** chạy tạm bằng `cargo:run` (offset `10000`, cổng `18080`), kiểm tra luồng thực tế và dọn sạch dữ liệu tạm sau khi chạy.

## 7. Ranh giới (Boundaries)
- **Always:** Dùng `JPAUtil.getEntityManager()` và đóng trong `finally`; mọi truy vấn dùng tham số (`:param`); bọc `EntityTransaction` cho mọi thao tác ghi kèm rollback an toàn; dùng `BigDecimal` cho tiền; giữ toàn bộ test cũ PASS; dùng `${pageContext.request.contextPath}` và `<c:out>` 100%.
- **Ask first:** Thay đổi lược đồ `QLBHDTnew.sql`, chỉnh sửa `AuthFilter` hoặc thêm dependency mới.
- **Never:** Ghi/in mật khẩu SQL Server; đổi `jakarta.*` sang `javax.*`; tin giá/tổng tiền từ client; tạo chức năng cho vai trò Kế toán (`ACCOUNTANT`).

## 8. Tiêu chí nghiệm thu (Success Criteria)
- **Bước 1:** `.\mvn.cmd test` đạt `BUILD SUCCESS` (80 test cũ + toàn bộ `OrderDAOTest` PASS 100%), dữ liệu mẫu `Orders`, `OrderDetails`, `Products.stock_quantity` trong `QLBHDTnew` nguyên vẹn sau khi chạy test.
- **Bước 2:** Khách vãng lai thêm/sửa/xóa giỏ hàng ổn định; bấm thanh toán chuyển sang `/login` và đăng nhập xong giữ nguyên giỏ; đặt hàng thành công trừ kho thật và làm rỗng giỏ; hết hàng/ngừng bán báo lỗi rõ và không trừ kho.
- **Bước 3:** Khách chỉ xem/hủy được đơn của chính mình; hủy đơn `PENDING`/`PENDING_APPROVAL` hoàn đúng tồn kho và chặn hủy đúp; thử xem/hủy đơn người khác bị chặn (404/từ chối).

## 9. Ngoài phạm vi — Deferred (V2)
- Nhập & áp dụng mã khuyến mãi (`Promotions`) khi đặt hàng.
- Cổng thanh toán trực tuyến (VNPay/MoMo), tính phí vận chuyển, chọn nhiều địa chỉ giao hàng.
- Gửi yêu cầu đổi trả/bảo hành (`WarrantyRequests`) và gửi đánh giá (`Reviews`) từ trang chi tiết đơn hàng.
