# Spec: Module Client Storefront (`/home`, `/products`, `/product-detail`) — V1

## 1. Mục tiêu (Objective)
Xây dựng trải nghiệm duyệt, tìm kiếm, lọc và xem chi tiết sản phẩm công khai cho khách hàng (khách vãng lai và mọi tài khoản đã đăng nhập) trên hệ thống CoreTech, đồng bộ với kiến trúc JPA/Hibernate 6 và tông màu Dark Navy `#0F172A` / Emerald `#10B981`.

## 2. Công nghệ & Lệnh thực thi (Tech Stack & Commands)
- **Stack:** Java 17, Jakarta EE 10 (`jakarta.servlet.*`, `jakarta.persistence.*`, JSTL 3.0 `jakarta.tags.core` & `jakarta.tags.fmt`), Hibernate ORM `6.4.4.Final`, SQL Server (`QLBHDTnew`, collation `Vietnamese_100_CI_AS`), Apache Tomcat `10.1.62`, JUnit `5.10.2`, HTML5 + CSS thuần (`client.css`).
- **Build & Test:** `.\mvn.cmd test` | `.\mvn.cmd clean package`
- **Chạy ứng dụng tạm (offset port 18080):** `.\mvn.cmd cargo:run "-Dcargo.port.offset=10000"`

## 3. Lược đồ CSDL liên quan (`database/QLBHDTnew.sql`)
Giữ nguyên 100% tên bảng/cột snake_case và `hibernate.hbm2ddl.auto = none`:
- **`Products`:** 7 cột thật (`product_id`, `category_id`, `product_name`, `specs`, `price`, `stock_quantity`, `is_available`). Dữ liệu mẫu có **11/12** sản phẩm `is_available = 1` (ID `5` hết hàng `stock_quantity = 0`) và **1** sản phẩm ngừng bán (`is_available = 0`, ID `12`) phải bị ẩn hoàn toàn ở mọi trang công khai.
- **`Categories`:** 12 danh mục 2 cấp (`category_id`, `parent_id`, `category_name`).
- **`Reviews`:** 6 cột thật (`review_id`, `user_id`, `product_id`, `rating` 1–5, `[comment]` `NVARCHAR(500)`, `created_date` `DATETIME`), có sẵn 3 đánh giá mẫu cho sản phẩm ID `1`, `4`, `10`.

## 4. Quyết định nghiệp vụ đã chốt (V1)
1. **Bố cục trang:** Tách riêng `/home` (trang chủ: ô tìm kiếm nhanh trỏ sang `/products`, danh mục nổi bật, sản phẩm mới/nổi bật) và `/products` (danh mục sản phẩm đầy đủ: tìm kiếm trên `product_name` & `specs`, lọc danh mục, sắp xếp giá `newest`/`price_asc`/`price_desc`, phân trang).
2. **Lọc danh mục 2 cấp:** Khi khách chọn danh mục cha (ví dụ *Laptop* id=2, *Linh kiện máy tính* id=3), tự động gộp cả sản phẩm thuộc các danh mục con của nó (`c.category_id = :catId OR c.parent_id = :catId`).
3. **Đánh giá sản phẩm (`Reviews`):** Hiển thị chỉ đọc trên `/product-detail` (điểm trung bình, tổng số lượt đánh giá, danh sách đánh giá mới nhất trước kèm tên người đánh giá từ bảng `Users`); chưa làm form gửi đánh giá ở V1.
4. **Nút "Thêm vào giỏ hàng" & ẩn sản phẩm ngừng bán:** Hiển thị nút trạng thái chờ (`disabled` / "Sắp ra mắt") khi còn hàng và trạng thái "Hết hàng" khi `stock_quantity = 0`. Sản phẩm `is_available = 0` (như ID `12`) bị ẩn hoàn toàn trên `/home`, `/products` và trả không tìm thấy (`404`) trên `/product-detail`.

## 5. Lộ trình triển khai 2 bước

### Bước 1: Tầng Entity `Review`, `ReviewDAO`, truy vấn công khai `ProductDAO` & Kiểm thử thật
- Tạo `src/main/java/com/coretech/entity/Review.java` (ánh xạ 6 cột bảng `Reviews`, `@ManyToOne(fetch = FetchType.LAZY)` sang `User`, `@Transient reviewerName`).
- Đăng ký `<class>com.coretech.entity.Review</class>` trong `src/main/resources/META-INF/persistence.xml`.
- Tạo `src/main/java/com/coretech/dao/ReviewDAO.java`: `findByProductId(int)` (JOIN FETCH `r.user`, điền `reviewerName`, đóng `EntityManager` trong `finally`) và `getAverageRatingByProductId(int)` (trả `0.0` nếu chưa có đánh giá).
- Bổ sung vào `src/main/java/com/coretech/dao/ProductDAO.java` (không thay đổi phương thức Admin cũ): `findFeaturedPublicProducts(int)`, `findPublicById(int)`, `findPublicProducts(keyword, categoryId, sortBy, page, pageSize)`, `countPublicProducts(keyword, categoryId)`, `findRelatedPublicProducts(categoryId, excludeProductId, limit)`.
- Tạo `src/test/java/com/coretech/dao/ReviewDAOTest.java` và mở rộng `src/test/java/com/coretech/dao/ProductDAOTest.java` kiểm thử trực tiếp trên `QLBHDTnew`.

### Bước 2: Controller, Khung giao diện Client, Unit Test & E2E Tomcat 10.1
- Tạo `src/main/webapp/assets/css/client.css`, `WEB-INF/views/client/_header.jsp`, `WEB-INF/views/client/_footer.jsp` (thuần HTML5 + CSS, WCAG 2.1 AA, giữ nguyên logic phân quyền nút Khu vực Admin / Khu vực Nhân viên trên header).
- Cập nhật `HomeServlet` (`""`, `"/home"`), tạo `ProductCatalogServlet` (`"/products"`) và `ProductDetailServlet` (`"/product-detail"`) dùng `java.util.logging.Logger`, xử lý lỗi an toàn không văng 500.
- Cập nhật `home.jsp`, tạo `products.jsp` và `product-detail.jsp` (100% `<c:out>` / `<c:url>`, định dạng giá VNĐ).
- Viết unit test cho các Servlet mới + kiểm thử E2E trên Tomcat 10.1.

## 6. Ranh giới (Boundaries)
- **Always:** Không đụng `AuthFilter` (URL công khai vốn đã mở), giữ nguyên 66 test cũ PASS, dùng `${pageContext.request.contextPath}`, UTF-8 chuẩn.
- **Ask first:** Mọi thay đổi schema `QLBHDTnew.sql` hoặc thêm dependency mới.
- **Never:** Ghi/in mật khẩu SQL Server, đổi `jakarta.*` sang `javax.*`, lộ sản phẩm `is_available = 0` ra phía khách hàng, gộp luôn Giỏ hàng / Đặt hàng ở bước này.

## 7. Tiêu chí nghiệm thu (Success Criteria)
- Bước 1: Toàn bộ 66 test cũ + test công khai `ProductDAOTest` + `ReviewDAOTest` PASS (`BUILD SUCCESS`).
- Bước 2: Khách vãng lai truy cập `/home`, `/products`, `/product-detail` đạt đầy đủ tìm kiếm, lọc danh mục 2 cấp, sắp xếp giá, phân trang, ẩn hoàn toàn sản phẩm ID `12`, hiển thị đánh giá ID `1`/`4`/`10`, giữ đúng nút phân quyền trên header; toàn bộ unit test & E2E trên Tomcat 10.1 PASS.

## 8. Ngoài phạm vi — Deferred (V2)
- Form gửi đánh giá mới (yêu cầu đăng nhập + kiểm tra đã mua hàng).
- Giỏ hàng lưu Session (`/cart`) và đặt hàng (`/checkout`) sẽ làm ở module kế tiếp.
- Ảnh sản phẩm (`image_url`) khi nhóm thống nhất bổ sung vào `QLBHDTnew.sql`.
