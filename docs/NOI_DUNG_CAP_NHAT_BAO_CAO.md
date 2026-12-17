# Nội dung Cập nhật Báo cáo Đồ án CoreTech (Khớp 100% Mã nguồn & CSDL Thực tế)

> **Hướng dẫn sử dụng:** Tác giả sao chép từng mục dưới đây dán trực tiếp vào các chương tương ứng trong file Word `BaoCao_CoreTech.docx` và chèn 27 ảnh chụp giao diện thực tế từ thư mục `docs/screenshots/`. Toàn bộ số liệu, tên lớp, tên bảng/cột và ảnh chụp đều được đối chiếu trực tiếp từ mã nguồn và database `QLBHDTnew`.

---

## PHẦN 1 — ĐÍNH CHÍNH CHƯƠNG 1 (GIỚI THIỆU ĐỀ TÀI & PHẠM VI HỆ THỐNG)

### 1.1. Các nội dung cần gỡ bỏ / điều chỉnh so với bản nháp cũ
- **Gỡ bỏ Bootstrap 5:** Hệ thống **không** sử dụng Bootstrap 5, Tailwind CSS hay bất kỳ thư viện CSS/JS CDN bên ngoài nào. Toàn bộ giao diện được xây dựng bằng **HTML5 + CSS3 thuần** (`client.css`, `admin.css`, `login.css`, `register.css`) kết hợp **JavaScript thuần** tách file độc lập (`payment.js`, `reviews.js`, `warehouse.js`, `staff-warranty.js`, `consultation.js`) nhằm đảm bảo hiệu năng tải nhanh, tương thích hoàn toàn khi chạy offline và tuân thủ chính sách bảo mật HTTP Headers.
- **Gỡ bỏ PC Builder tự động và bán hàng tại quầy (POS):** Trong phạm vi cài đặt thực tế, hệ thống tập trung vào luồng **bán hàng trực tuyến (`ONLINE`)** kết hợp **nhận tư vấn cấu hình PC theo yêu cầu** giữa khách hàng và nhân viên bán hàng (không xây dựng giao diện ghép linh kiện kéo-thả PC Builder và không triển khai màn hình thu ngân POS tại quầy; cột `order_channel` vẫn giữ `CHECK ('ONLINE','POS')` ở tầng CSDL để sẵn sàng mở rộng).
- **Cập nhật bộ lọc sản phẩm:** Trang danh mục sản phẩm công khai (`/products`) hỗ trợ **tìm kiếm từ khóa theo tên sản phẩm và thông số kỹ thuật (`specs`)**, **lọc theo cây danh mục 2 cấp** (tự động gộp danh mục cha – con) và **sắp xếp theo giá bán / mới nhất**, phân trang phía máy chủ.

### 1.2. Đoạn văn bản chuẩn thay thế cho Chương 1 (Phạm vi & Điểm nổi bật hệ thống)

> Hệ thống **CoreTech — Website Quản lý Bán hàng Thiết bị Điện tử & Linh kiện Công nghệ** được xây dựng trên nền tảng **Java 17, Jakarta EE 10 (Servlet 6.0 / JSP 3.1 / JSTL 3.0), Hibernate ORM 6 (JPA 3.1)** và **Microsoft SQL Server (`QLBHDTnew`)**, triển khai trên **Apache Tomcat 10.1**.
>
> Về mặt trải nghiệm và giao diện, hệ thống áp dụng ngôn ngữ thiết kế **Hybrid UI** bằng **HTML5 & CSS3 thuần**: khu vực Khách hàng sử dụng tông sáng hiện đại (thanh điều hướng tối `#0F172A`, nền `#F8FAFC`, thẻ trắng `#FFFFFF`, điểm nhấn xanh ngọc `#10B981`) tối ưu khả năng đọc thông số kỹ thuật; khu vực Quản trị và Nhân viên sử dụng giao diện **Dark Navy nội bộ** (nền `#0F172A`, thẻ `#1E293B`, viền `#334155`, điểm nhấn `#10B981`) giúp giảm mỏi mắt khi xử lý dữ liệu vận hành liên tục.
>
> Các phân hệ nghiệp vụ trọng tâm đã hoàn thiện và kiểm thử thực tế gồm:
> 1. **Kênh khách hàng (Storefront):** Tìm kiếm sản phẩm theo tên và thông số kỹ thuật (`specs`), lọc danh mục 2 cấp, sắp xếp giá, giỏ hàng phiên làm việc, đặt hàng áp dụng mã giảm giá (`Promotions`), thanh toán **COD** hoặc **Chuyển khoản ngân hàng VietQR (MB Bank)** kèm thanh tiến trình đơn hàng và sao chép nhanh thông tin chuyển khoản, theo dõi/tự hủy đơn chưa thanh toán, gửi đánh giá sản phẩm (chỉ khách đã hoàn tất mua) và gửi yêu cầu bảo hành/đổi trả trực tuyến.
> 2. **Phân quyền vận hành 5 vai trò (RBAC):** Tách biệt rõ thẩm quyền giữa `CUSTOMER`, `SALES` (xử lý đơn hàng, đối soát thanh toán chuyển khoản, xử lý đổi trả cơ bản & chuyển cấp khiếu nại, tư vấn cấu hình PC, tra cứu nội bộ chỉ đọc), `WAREHOUSE` (cảnh báo hết/sắp hết hàng, nhập kho lập phiếu tự động theo nhà cung cấp, kiểm kê & điều chỉnh tồn kho thực tế có lưu lịch sử `StockAudits`), `TECHNICAL` (tiếp nhận, kiểm tra và cập nhật tiến độ phiếu bảo hành kỹ thuật `WARRANTY`) và `ADMIN` (báo cáo doanh thu thực thu sau voucher, biểu đồ SVG cục bộ chạy offline, xuất báo cáo CSV UTF-8, duyệt đơn hàng lớn $\ge 50.000.000$ VNĐ, quản trị toàn bộ danh mục, sản phẩm, nhà cung cấp, khuyến mãi, người dùng, kiểm duyệt đánh giá và xử lý khiếu nại phức tạp).
> 3. **An toàn dữ liệu & Bảo mật:** Mật khẩu băm **BCrypt** (cost 12), bảo vệ chống **CSRF** (Synchronizer Token 256-bit), chống **Stored XSS** (100% đầu ra JSP bọc `<c:out>`), chống **SQL Injection** (100% truy vấn tham số hóa), chống **IDOR** ở mọi thao tác đơn hàng/bảo hành và đảm bảo toàn vẹn tồn kho bằng cập nhật nguyên tử trong `EntityTransaction`.

---

## PHẦN 2 — MỤC 2.3 & 2.4: TỪ ĐIỂN DỮ LIỆU 13 BẢNG THẬT (KHỚP 3 ẢNH ERD)

> **Ghi chú đồng bộ:** Cơ sở dữ liệu `QLBHDTnew` gồm **13 bảng cốt lõi** khớp hoàn toàn với 3 sơ đồ ERD Mức 1 – Mức 2 – Mức 3 (`docs/diagrams/`), tổng cộng **79 cột**, **13 khóa chính `INT IDENTITY(1,1)`**, **19 khóa ngoại**, **4 ràng buộc/chỉ mục duy nhất**, **15 `DEFAULT`** và **19 `CHECK`**. *(Ngoài 13 bảng cốt lõi này, ở giai đoạn mở rộng cuối, hệ thống có thêm bảng thứ 14 là `ConsultationRequests` phục vụ chức năng Tư vấn cấu hình PC trực tuyến — xem ghi chú ở cuối Mục 2.4).*

### 2.3. Bảng tổng hợp 19 mối quan hệ khóa ngoại (`FOREIGN KEY`)

| STT | Tên ràng buộc `FK` | Bảng con (`Cột FK`) | Bảng cha (`Cột PK`) | Nullability | Bản số | Ý nghĩa nghiệp vụ |
| :-: | --- | --- | --- | :-: | :-: | --- |
| 1 | `FK_Users_Roles` | `Users(role_id)` | `Roles(role_id)` | `NOT NULL` | `1 – N` | Gán vai trò phân quyền cho tài khoản |
| 2 | `FK_Categories_Parent` | `Categories(parent_id)` | `Categories(category_id)` | `NULL` | `0..1 – N` | Quan hệ đệ quy danh mục cha – con |
| 3 | `FK_Products_Categories` | `Products(category_id)` | `Categories(category_id)` | `NOT NULL` | `1 – N` | Phân loại sản phẩm vào danh mục |
| 4 | `FK_Orders_Customer` | `Orders(customer_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng đặt mua đơn hàng |
| 5 | `FK_Orders_Staff` | `Orders(staff_id)` | `Users(user_id)` | `NULL` | `0..1 – N` | Nhân viên bán hàng / Admin xử lý đơn |
| 6 | `FK_Orders_Promo` | `Orders(promo_id)` | `Promotions(promo_id)` | `NULL` | `0..1 – N` | Mã khuyến mãi áp dụng cho đơn hàng |
| 7 | `FK_OrderDetails_Orders` | `OrderDetails(order_id)` | `Orders(order_id)` | `NOT NULL` | `1 – N` | Chi tiết các dòng sản phẩm thuộc đơn hàng |
| 8 | `FK_OrderDetails_Products` | `OrderDetails(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được đặt mua trong chi tiết đơn |
| 9 | `FK_Reviews_Users` | `Reviews(user_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng gửi đánh giá sản phẩm |
| 10 | `FK_Reviews_Products` | `Reviews(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được đánh giá |
| 11 | `FK_Warranty_OrderDetails` | `WarrantyRequests(order_detail_id)` | `OrderDetails(order_detail_id)` | `NOT NULL` | `1 – N` | Dòng sản phẩm đã mua phát sinh bảo hành/đổi trả |
| 12 | `FK_Warranty_User` | `WarrantyRequests(user_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng tạo yêu cầu bảo hành/đổi trả |
| 13 | `FK_Warranty_Tech` | `WarrantyRequests(tech_staff_id)` | `Users(user_id)` | `NULL` | `0..1 – N` | Nhân viên kỹ thuật / Sales / Admin phụ trách |
| 14 | `FK_Receipts_Suppliers` | `StockReceipts(supplier_id)` | `Suppliers(supplier_id)` | `NOT NULL` | `1 – N` | Nhà cung cấp giao lô hàng nhập kho |
| 15 | `FK_Receipts_Staff` | `StockReceipts(warehouse_staff_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Nhân viên kho lập phiếu nhập hàng |
| 16 | `FK_ReceiptDetails_Receipts` | `StockReceiptDetails(receipt_id)` | `StockReceipts(receipt_id)` | `NOT NULL` | `1 – N` | Các dòng mặt hàng thuộc phiếu nhập kho |
| 17 | `FK_ReceiptDetails_Products` | `StockReceiptDetails(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được nhập vào kho |
| 18 | `FK_StockAudits_Products` | `StockAudits(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được kiểm kê tồn kho thực tế |
| 19 | `FK_StockAudits_Staff` | `StockAudits(staff_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Nhân viên thực hiện kiểm kê tồn kho |

### 2.4. Từ điển dữ liệu chi tiết 13 bảng

#### Bảng 1: `Roles` (Vai trò hệ thống)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `role_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã vai trò |
| `role_name` | `VARCHAR(30)` | `UK` | `NOT NULL` | `UNIQUE` | Tên vai trò (`ADMIN`, `SALES`, `WAREHOUSE`, `TECHNICAL`, `CUSTOMER`) |

#### Bảng 2: `Users` (Người dùng)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `user_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã người dùng |
| `role_id` | `INT` | `FK` | `NOT NULL` | `FK -> Roles(role_id)` | Vai trò phân quyền |
| `username` | `VARCHAR(50)` | `UK` | `NOT NULL` | `UNIQUE` | Tên đăng nhập duy nhất |
| `password` | `VARCHAR(100)` | — | `NOT NULL` | — | Chuỗi băm mật khẩu BCrypt |
| `fullname` | `NVARCHAR(100)` | — | `NOT NULL` | — | Họ và tên hiển thị |
| `email` | `VARCHAR(100)` | `UK` | `NULL` | `UX_Users_Email` (`UNIQUE WHERE email IS NOT NULL`) | Địa chỉ email |
| `phone` | `VARCHAR(15)` | — | `NULL` | — | Số điện thoại liên hệ |
| `is_active` | `BIT` | — | `NOT NULL` | `DEFAULT 1` | `1`: hoạt động, `0`: bị khóa |

#### Bảng 3: `Categories` (Danh mục sản phẩm)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `category_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã danh mục |
| `parent_id` | `INT` | `FK` | `NULL` | `FK -> Categories(category_id)` | Mã danh mục cha (`NULL` nếu cấp 1) |
| `category_name` | `NVARCHAR(100)` | — | `NOT NULL` | — | Tên danh mục |

#### Bảng 4: `Products` (Sản phẩm)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `product_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã sản phẩm |
| `category_id` | `INT` | `FK` | `NOT NULL` | `FK -> Categories(category_id)` | Mã danh mục |
| `product_name` | `NVARCHAR(200)` | — | `NOT NULL` | — | Tên sản phẩm |
| `specs` | `NVARCHAR(500)` | — | `NULL` | — | Thông số kỹ thuật tóm tắt |
| `price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (price >= 0)` | Giá bán niêm yết (VNĐ) |
| `stock_quantity` | `INT` | — | `NOT NULL` | `DEFAULT 0`, `CHECK (stock_quantity >= 0)` | Số lượng tồn kho hiện có |
| `is_available` | `BIT` | — | `NOT NULL` | `DEFAULT 1` | `1`: đang bán, `0`: ngừng bán |
| `image_url` | `NVARCHAR(500)` | — | `NULL` | — | URL hoặc đường dẫn ảnh nội bộ sản phẩm |

#### Bảng 5: `Promotions` (Khuyến mãi / Voucher)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `promo_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã khuyến mãi |
| `code` | `VARCHAR(30)` | `UK` | `NOT NULL` | `UNIQUE` | Mã voucher |
| `discount_type` | `VARCHAR(10)` | — | `NOT NULL` | `CHECK ('PERCENT', 'AMOUNT')` | Loại giảm giá |
| `discount_value` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (discount_value > 0)` | Mức giảm (`%` hoặc VNĐ) |
| `start_date` | `DATE` | — | `NOT NULL` | — | Ngày bắt đầu hiệu lực |
| `end_date` | `DATE` | — | `NOT NULL` | `CK_Promotions_Date: end_date >= start_date` | Ngày hết hạn |

#### Bảng 6: `Orders` (Đơn hàng)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `order_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã đơn hàng |
| `customer_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng đặt đơn |
| `staff_id` | `INT` | `FK` | `NULL` | `FK -> Users(user_id)` | Nhân viên / Admin xử lý |
| `promo_id` | `INT` | `FK` | `NULL` | `FK -> Promotions(promo_id)` | Mã khuyến mãi đã áp dụng |
| `order_channel` | `VARCHAR(10)` | — | `NOT NULL` | `CHECK ('ONLINE', 'POS')` | Kênh đặt hàng |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'PENDING'`, `CHECK ('PENDING','PENDING_APPROVAL','CONFIRMED','SHIPPING','COMPLETED','CANCELLED')` | Trạng thái vòng đời đơn |
| `shipping_address` | `NVARCHAR(255)` | — | `NOT NULL` | — | Địa chỉ giao hàng |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm đặt hàng |
| `payment_method` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'COD'`, `CHECK ('COD', 'BANK_TRANSFER')` | Phương thức thanh toán |
| `payment_status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'UNPAID'`, `CHECK ('UNPAID', 'PAID')` | Trạng thái thanh toán |

#### Bảng 7: `OrderDetails` (Chi tiết đơn hàng)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `order_detail_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã dòng chi tiết đơn |
| `order_id` | `INT` | `FK` | `NOT NULL` | `FK -> Orders(order_id)` | Mã đơn hàng |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Mã sản phẩm |
| `quantity` | `INT` | — | `NOT NULL` | `CHECK (quantity > 0)` | Số lượng đặt mua |
| `unit_price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (unit_price >= 0)` | Đơn giá chốt tại thời điểm mua |

#### Bảng 8: `Reviews` (Đánh giá sản phẩm)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `review_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã đánh giá |
| `user_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng đánh giá |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Sản phẩm được đánh giá |
| `rating` | `INT` | — | `NOT NULL` | `CHECK (rating BETWEEN 1 AND 5)` | Số sao đánh giá (1–5) |
| `comment` | `NVARCHAR(500)` | — | `NULL` | — | Nội dung nhận xét |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm gửi đánh giá |

#### Bảng 9: `WarrantyRequests` (Bảo hành & Đổi trả 3 cấp)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `request_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã phiếu bảo hành / đổi trả |
| `order_detail_id` | `INT` | `FK` | `NOT NULL` | `FK -> OrderDetails(order_detail_id)` | Dòng sản phẩm thuộc đơn đã hoàn tất |
| `user_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng gửi yêu cầu |
| `tech_staff_id` | `INT` | `FK` | `NULL` | `FK -> Users(user_id)` | Nhân viên phụ trách xử lý |
| `request_type` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'WARRANTY'`, `CHECK ('WARRANTY','RETURN_BASIC','RETURN_COMPLEX')` | Phân luồng xử lý 3 cấp (`TECHNICAL` / `SALES` / `ADMIN`) |
| `issue_description` | `NVARCHAR(500)` | — | `NOT NULL` | — | Mô tả lỗi / lý do từ khách hàng |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'RECEIVED'`, `CHECK ('RECEIVED','PROCESSING','DONE','RETURNED','REJECTED')` | Trạng thái xử lý một chiều |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm tạo phiếu |
| `resolution_note` | `NVARCHAR(500)` | — | `NULL` | — | Ghi chú kết quả xử lý của cửa hàng |

#### Bảng 10: `Suppliers` (Nhà cung cấp)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `supplier_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã nhà cung cấp |
| `supplier_name` | `NVARCHAR(150)` | — | `NOT NULL` | — | Tên nhà cung cấp |
| `contact_info` | `NVARCHAR(255)` | — | `NULL` | — | Thông tin liên hệ (SĐT, email, địa chỉ) |
| `debt_amount` | `DECIMAL(14,0)` | — | `NOT NULL` | `DEFAULT 0`, `CHECK (debt_amount >= 0)` | Công nợ hiện tại (VNĐ) |

#### Bảng 11: `StockReceipts` (Phiếu nhập kho)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `receipt_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã phiếu nhập kho |
| `supplier_id` | `INT` | `FK` | `NOT NULL` | `FK -> Suppliers(supplier_id)` | Nhà cung cấp giao hàng |
| `warehouse_staff_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Nhân viên kho lập phiếu |
| `receipt_date` | `DATE` | — | `NOT NULL` | `DEFAULT GETDATE()` | Ngày nhập kho |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'PENDING'`, `CHECK ('PENDING','RECEIVED','CANCELLED')` | Trạng thái phiếu nhập |

#### Bảng 12: `StockReceiptDetails` (Chi tiết phiếu nhập kho)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `receipt_detail_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã chi tiết phiếu nhập |
| `receipt_id` | `INT` | `FK` | `NOT NULL` | `FK -> StockReceipts(receipt_id)` | Mã phiếu nhập kho |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Sản phẩm nhập kho |
| `quantity` | `INT` | — | `NOT NULL` | `CHECK (quantity > 0)` | Số lượng nhập |
| `import_price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (import_price >= 0)` | Đơn giá nhập (VNĐ) |

#### Bảng 13: `StockAudits` (Lịch sử kiểm kê & điều chỉnh tồn kho)
| Tên cột | Kiểu dữ liệu | Khóa | Null | Mặc định & Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `audit_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã phiếu kiểm kê |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Sản phẩm được kiểm kê |
| `staff_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Nhân viên thực hiện kiểm kê |
| `system_quantity` | `INT` | — | `NOT NULL` | — | Tồn kho hệ thống trước kiểm kê |
| `actual_quantity` | `INT` | — | `NOT NULL` | `CHECK (actual_quantity >= 0)` | Tồn thực tế đếm được |
| `difference` | `INT` | — | `NOT NULL` | — | Chênh lệch (`actual_quantity - system_quantity`) |
| `note` | `NVARCHAR(500)` | — | `NULL` | — | Ghi chú / lý do điều chỉnh |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm kiểm kê |

*(Ghi chú mở rộng: Bản cài đặt mới nhất bổ sung thêm bảng thứ 14 `ConsultationRequests` gồm 10 cột `request_id`, `customer_id`, `staff_id`, `purpose`, `budget`, `note`, `status`, `recommendation`, `created_date`, `updated_date` phục vụ mô-đun Tư vấn cấu hình PC.)*

---

## PHẦN 3 — CHƯƠNG 3: KIẾN TRÚC & CÀI ĐẶT THỰC TẾ

### 3.1. Công nghệ & Thư viện thực tế (theo `pom.xml`)
- **Ngôn ngữ & Đóng gói:** Java 17 (`maven-compiler-plugin 3.11.0`), Apache Maven (`war` packaging).
- **Web Container & Web API:** Apache Tomcat 10.1 (Jakarta EE 10), `jakarta.servlet-api 6.0.0`, `jakarta.servlet.jsp-api 3.1.0`, JSTL 3.0 (`jakarta.servlet.jsp.jstl-api 3.0.0` + GlassFish implementation `3.0.1`).
- **ORM & CSDL:** Hibernate Core `6.4.4.Final` (Jakarta Persistence 3.1, cấu hình `hibernate.hbm2ddl.auto = none`), Microsoft SQL Server JDBC Driver `12.4.2.jre11`.
- **Bảo mật & Kiểm thử:** `jbcrypt 0.4` (băm mật khẩu), `junit-jupiter 5.10.2` (178 test case đơn vị & tích hợp).

### 3.2. Cây thư mục mã nguồn thực tế

```text
QLBHDT/
├── database/
│   └── QLBHDTnew.sql                        # Kịch bản tạo CSDL SQL Server & dữ liệu mẫu
├── docs/
│   ├── diagrams/                            # 3 sơ đồ ERD (Level 1 .drawio, Level 2 & 3 .mmd) + schema-summary.md
│   └── screenshots/                         # 27 ảnh chụp giao diện thực tế (1440x900)
├── pom.xml                                  # Khai báo phụ thuộc Maven & Cargo Tomcat 10.1
└── src/
    ├── main/
    │   ├── java/com/coretech/
    │   │   ├── controller/                  # 12 Servlet Khách hàng & Xác thực
    │   │   │   ├── admin/                   # 7 Servlet Quản trị viên (/admin/*)
    │   │   │   └── staff/                   # 7 Servlet Nhân viên (/staff/*)
    │   │   ├── dao/                         # 11 lớp DAO truy xuất dữ liệu JPA/SQL
    │   │   ├── entity/                      # 14 lớp Entity ánh xạ bảng CSDL
    │   │   ├── filter/                      # 4 Filter (Encoding, SecurityHeaders, CSRF, Auth/RBAC)
    │   │   ├── listener/                    # AppContextListener (đóng EntityManagerFactory khi dừng app)
    │   │   ├── model/                       # CartItemView (ViewModel giỏ hàng)
    │   │   └── util/                        # JPAUtil, PasswordUtil (BCrypt)
    │   ├── resources/
    │   │   ├── META-INF/persistence.xml     # Cấu hình Persistence Unit CoreTechPU
    │   │   └── db.properties.example        # File mẫu cấu hình kết nối SQL Server
    │   └── webapp/
    │       ├── assets/
    │       │   ├── css/                     # client.css, admin.css, login.css, register.css
    │       │   ├── images/                  # payment-qr.png, products/default-product.svg
    │       │   └── js/                      # payment.js, reviews.js, warehouse.js, staff-warranty.js, consultation.js
    │       └── WEB-INF/views/
    │           ├── admin/                   # 8 JSP quản trị (kèm _sidebar.jsp)
    │           ├── auth/                    # login.jsp, register.jsp
    │           ├── client/                  # 10 JSP khách hàng (kèm _header.jsp, _footer.jsp)
    │           ├── common/                  # 403.jsp
    │           └── staff/                   # 8 JSP nhân viên (kèm _sidebar.jsp)
    └── test/java/com/coretech/              # 41 lớp kiểm thử JUnit 5 (178 test case)
```

### 3.3. Bảng phân rã Package thực tế (59 lớp Java & 29 file JSP)

| Package | Số lượng | Danh sách thành phần thực tế | Vai trò kiến trúc |
| --- | :-: | --- | --- |
| `com.coretech.entity` | **14** | `Role`, `User`, `Category`, `Product`, `Promotion`, `Order`, `OrderDetail`, `Review`, `WarrantyRequest`, `Supplier`, `StockReceipt`, `StockReceiptDetail`, `StockAudit`, `ConsultationRequest` | Ánh xạ ORM 1–1 với các bảng trong `QLBHDTnew` |
| `com.coretech.dao` | **11** | `UserDAO`, `CategoryDAO`, `ProductDAO`, `PromotionDAO`, `OrderDAO`, `ReviewDAO`, `WarrantyDAO`, `SupplierDAO`, `WarehouseDAO`, `DashboardReportDAO`, `ConsultationDAO` | Xử lý truy vấn tham số hóa, transaction nguyên tử, nghiệp vụ CSDL |
| `com.coretech.controller` | **12** | `HomeServlet`, `ProductCatalogServlet`, `ProductDetailServlet`, `CartServlet`, `CheckoutServlet`, `OrderHistoryServlet`, `LoginServlet`, `RegisterServlet`, `LogoutServlet`, `ReviewServlet`, `CustomerWarrantyServlet`, `ConsultationServlet` | Điều hướng luồng Khách hàng & Xác thực |
| `com.coretech.controller.admin` | **7** | `AdminDashboardServlet`, `AdminCategoryServlet`, `AdminProductServlet`, `AdminUserServlet`, `AdminPromotionServlet`, `AdminSupplierServlet`, `AdminReviewServlet` | Quản trị danh mục, sản phẩm, người dùng, voucher, NCC, đánh giá, thống kê CSV |
| `com.coretech.controller.staff` | **7** | `StaffDashboardServlet`, `SalesOrderServlet`, `StaffReturnServlet`, `StaffConsultationServlet`, `StaffCatalogServlet`, `WarehouseServlet`, `TechnicalWarrantyServlet` | Vận hành nội bộ cho `SALES`, `WAREHOUSE`, `TECHNICAL` và `ADMIN` |
| `com.coretech.filter` | **4** | `EncodingFilter`, `SecurityHeadersFilter`, `CsrfFilter`, `AuthFilter` | Chuỗi phòng thủ UTF-8, Security Headers, chống CSRF và phân quyền RBAC |
| `com.coretech.listener` | **1** | `AppContextListener` | Quản lý vòng đời `JPAUtil` khi khởi động/dừng ứng dụng |
| `com.coretech.model` | **1** | `CartItemView` | DTO hiển thị giỏ hàng & tính thành tiền an toàn |
| `com.coretech.util` | **2** | `JPAUtil`, `PasswordUtil` | Quản lý `EntityManagerFactory` và băm/kiểm tra mật khẩu BCrypt |

### 3.4. Bảng ánh xạ URL & Ma trận phân quyền trong `AuthFilter`

Mọi request chưa đăng nhập đi vào đường dẫn bảo vệ đều bị chuyển hướng `HTTP 302` tới `/login?error=login_required` (lưu `redirectAfterLogin` nội bộ hợp lệ); tài khoản đã đăng nhập nhưng không đúng vai trò bị chặn `HTTP 403` (`/WEB-INF/views/common/403.jsp`).

| Nhóm đường dẫn (`AuthFilter`) | Vai trò được phép | Chức năng bảo vệ |
| --- | --- | --- |
| `/admin`, `/admin/*` | `ADMIN` | Bảng điều khiển doanh thu & xuất CSV, CRUD Danh mục, Sản phẩm, Người dùng, Khuyến mãi, Nhà cung cấp, Kiểm duyệt đánh giá |
| `/staff/sales`, `/staff/sales/*`, `/staff/returns`, `/staff/returns/*`, `/staff/consultations`, `/staff/consultations/*` | `ADMIN`, `SALES` | Xử lý đơn hàng, đối soát thanh toán, đổi trả cơ bản & chuyển cấp khiếu nại, tư vấn cấu hình PC *(riêng duyệt đơn $\ge 50$ triệu và xử lý `RETURN_COMPLEX` khóa chặt cho `ADMIN`)* |
| `/staff/warehouse`, `/staff/warehouse/*` | `ADMIN`, `WAREHOUSE` | Cảnh báo tồn kho, lập phiếu nhập kho, giảm tồn kho, kiểm kê & lịch sử biến động kho |
| `/staff/technical`, `/staff/technical/*` | `ADMIN`, `TECHNICAL` | Tiếp nhận và cập nhật trạng thái phiếu bảo hành kỹ thuật (`WARRANTY`) |
| `/staff`, `/staff/*` (`/staff/dashboard`, `/staff/catalog`) | `ADMIN`, `SALES`, `WAREHOUSE`, `TECHNICAL` | Tổng quan công việc nhân viên theo vai trò và trang tra cứu nội bộ chỉ đọc |
| `/checkout`, `/orders`, `/reviews`, `/warranty-requests`, `/consultations` | Mọi tài khoản đã đăng nhập | Đặt hàng, lịch sử & hủy đơn cá nhân, gửi đánh giá, gửi yêu cầu bảo hành/đổi trả, gửi yêu cầu tư vấn PC |

### 3.5. Trích đoạn mã nguồn thực tế — Giao dịch trừ tồn kho nguyên tử (`OrderDAO.placeOrder`)

Đoạn mã dưới đây trích trực tiếp từ `src/main/java/com/coretech/dao/OrderDAO.java`, đảm bảo chống bán âm kho (overselling), xác thực mã giảm giá bằng `BigDecimal`, tự động phân luồng đơn lớn $\ge 50.000.000$ VNĐ sang `PENDING_APPROVAL` và ép cứng `payment_status = 'UNPAID'` ở phía máy chủ trong cùng một `EntityTransaction`:

```java
tx.begin();

List<OrderDetail> detailsToPersist = new ArrayList<>(sortedProductIds.size());
BigDecimal totalAmount = BigDecimal.ZERO;

for (int productId : sortedProductIds) {
    int quantity = productQuantities.get(productId);
    Product product = em.find(Product.class, productId);
    if (product == null) {
        throw new OrderBusinessException("Sản phẩm #" + productId + " không tồn tại.");
    }

    String productName = product.getProductName();
    boolean available = product.isAvailable();
    int currentStock = product.getStockQuantity();
    BigDecimal unitPrice = product.getPrice();
    em.detach(product);

    if (!available) {
        throw new OrderBusinessException("Sản phẩm \"" + productName + "\" hiện đã ngừng kinh doanh.");
    }

    // Trừ tồn kho có điều kiện nguyên tử trực tiếp tại SQL Server
    int updatedRows = em.createQuery(
                    "UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty "
                  + "WHERE p.productId = :id AND p.isAvailable = true AND p.stockQuantity >= :qty")
            .setParameter("qty", quantity)
            .setParameter("id", productId)
            .executeUpdate();
    if (updatedRows != 1) {
        throw new OrderBusinessException(
                "Sản phẩm \"" + productName + "\" không đủ tồn kho (còn " + currentStock + ") hoặc đã ngừng bán.");
    }

    totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));

    OrderDetail detail = new OrderDetail();
    detail.setProductId(productId);
    detail.setQuantity(quantity);
    detail.setUnitPrice(unitPrice);
    detailsToPersist.add(detail);
}

// Xác thực lại mã giảm giá trực tiếp trong cùng EntityTransaction
// ...
String initialStatus = (finalPayableAmount.compareTo(Order.APPROVAL_THRESHOLD) >= 0)
        ? Order.STATUS_PENDING_APPROVAL
        : Order.STATUS_PENDING;

order.setStatus(initialStatus);
order.setPaymentMethod(normalizedPaymentMethod);
order.setPaymentStatus(Order.PAYMENT_STATUS_UNPAID); // Ép cứng UNPAID phía server
```

### 3.6. Hướng dẫn cài đặt, cấu hình CSDL và danh sách tài khoản kiểm thử

1. **Khởi tạo cơ sở dữ liệu:** Mở SQL Server Management Studio (SSMS), chạy toàn bộ tệp `database/QLBHDTnew.sql` để tạo database `QLBHDTnew` (collation `Vietnamese_100_CI_AS`) cùng đầy đủ bảng, ràng buộc và dữ liệu mẫu.
2. **Cấu hình kết nối an toàn:** Sao chép tệp mẫu `src/main/resources/db.properties.example` thành `src/main/resources/db.properties` và điền thông tin máy chủ SQL Server cục bộ (`db.url`, `db.user`, `db.password`). Tệp `db.properties` đã được loại trừ trong `.gitignore` nhằm tránh rò rỉ thông tin xác thực lên kho mã nguồn.
3. **Biên dịch, kiểm thử và khởi chạy:**
   - Chạy `.\mvn.cmd package` để biên dịch Java 17, chạy toàn bộ bộ kiểm thử JUnit 5 (178 test case) và đóng gói `target/QLBHDT.war`.
   - Triển khai lên Apache Tomcat 10.1 (qua IntelliJ IDEA tại `http://localhost:8080/QLBHDT_war_exploded` hoặc lệnh `.\mvn.cmd cargo:run`).

**Bảng 5 tài khoản kiểm thử đại diện cho 5 vai trò trong `QLBHDTnew`** *(mật khẩu được quản trị viên cấp riêng trong môi trường thử nghiệm và lưu trữ dưới dạng mã băm BCrypt)*:

| STT | Tên đăng nhập (`username`) | Họ và tên | Vai trò (`role_name`) | Phạm vi kiểm thử chính |
| :-: | --- | --- | --- | --- |
| 1 | `admin` | Quản trị viên | `ADMIN` | Toàn bộ phân hệ `/admin/*`, duyệt đơn lớn $\ge 50$ triệu, xử lý khiếu nại phức tạp |
| 2 | `sales01` | Nguyễn Minh Sales | `SALES` | Xử lý đơn hàng, đối soát thanh toán QR, đổi trả cơ bản, tư vấn PC, tra cứu nội bộ |
| 3 | `kho01` | Trần Văn Kho | `WAREHOUSE` | Theo dõi tồn kho, lập phiếu nhập hàng, kiểm kê điều chỉnh tồn, xem danh bạ NCC |
| 4 | `kythuat01` | Lê Kỹ Thuật | `TECHNICAL` | Tiếp nhận và cập nhật tiến độ phiếu bảo hành kỹ thuật (`WARRANTY`) |
| 5 | `khach01` | Nguyễn Văn An | `CUSTOMER` | Mua sắm, áp voucher, thanh toán COD/VietQR, theo dõi/hủy đơn, đánh giá & bảo hành |

---

## PHẦN 4 — CHƯƠNG 4: HÌNH ẢNH GIAO DIỆN THỰC TẾ & CHÚ THÍCH BÁO CÁO

> Bộ ảnh gồm **27 ảnh chụp thật** ở độ phân giải desktop `1440 x 900` lưu tại thư mục `docs/screenshots/`. *(Mục `11_ho-so-ca-nhan.png` không xuất hiện vì phiên bản hiện tại chưa triển khai `/profile`.)*

### 4.1. Phân hệ Khách vãng lai & Xác thực

- **Hình 4.1 — Giao diện Trang chủ CoreTech** (`docs/screenshots/01_trang-chu.png`)
  - **Giải thích:** Trang chủ storefront áp dụng phong cách Hybrid sáng kết hợp Hero Dark Navy nổi bật, giúp khách hàng tìm nhanh sản phẩm theo tên hoặc thông số kỹ thuật ngay từ màn hình đầu tiên.
  - **Gồm có:** Thanh điều hướng cố định (Trang chủ, Sản phẩm, Tư vấn PC, ô tìm kiếm nhanh, Giỏ hàng, Đăng nhập/Đăng ký), khối Hero kèm thẻ gợi ý cấu hình (`iPhone`, `RTX`, `Core i5`, `RAM`, `SSD`), dải danh mục sản phẩm và lưới sản phẩm nổi bật có ảnh chuẩn tỷ lệ `4:3`.

- **Hình 4.2 — Trang danh sách & lọc sản phẩm** (`docs/screenshots/02_danh-sach-san-pham.png`)
  - **Giải thích:** Cho phép khách hàng duyệt toàn bộ sản phẩm đang kinh doanh, kết hợp lọc theo cây danh mục 2 cấp, tìm kiếm theo thông số kỹ thuật (`specs`) và sắp xếp theo giá bán.
  - **Gồm có:** Cột bộ lọc bên trái theo danh mục cha – con, thanh sắp xếp (mới nhất, giá tăng/giảm dần), lưới thẻ sản phẩm 3 cột thẳng hàng hiển thị badge trạng thái tồn kho, thông số tóm tắt, giá bán và thanh phân trang.

- **Hình 4.3 — Trang chi tiết sản phẩm & khối đánh giá** (`docs/screenshots/03_chi-tiet-san-pham.png`)
  - **Giải thích:** Trình bày đầy đủ hình ảnh, giá bán niêm yết, thông số kỹ thuật chi tiết và hệ thống đánh giá sao xác thực từ các khách hàng đã mua hoàn tất sản phẩm.
  - **Gồm có:** Đường dẫn breadcrumb phân cấp, khung ảnh sản phẩm `object-fit: contain`, badge điểm đánh giá trung bình, khung thông số kỹ thuật, bộ chọn số lượng và nút **Thêm vào giỏ hàng**, khối **Đánh giá từ khách hàng** và danh sách sản phẩm liên quan cùng danh mục.

- **Hình 4.4 — Giao diện Đăng nhập hệ thống** (`docs/screenshots/04_dang-nhap.png`)
  - **Giải thích:** Cung cấp cổng xác thực tập trung cho cả 5 vai trò người dùng, tự động điều hướng về đúng trang chức năng tương ứng sau khi xác thực mật khẩu BCrypt thành công.
  - **Gồm có:** Biểu mẫu nhập tên đăng nhập và mật khẩu kèm bảo vệ `csrfToken`, nút đăng nhập, liên kết chuyển sang trang đăng ký và liên kết quay về trang chủ.

- **Hình 4.5 — Giao diện Đăng ký tài khoản khách hàng** (`docs/screenshots/05_dang-ky.png`)
  - **Giải thích:** Cho phép khách vãng lai tự tạo tài khoản mới với vai trò mặc định `CUSTOMER`, kiểm tra trùng `username`/`email` và băm mật khẩu BCrypt ngay trên máy chủ.
  - **Gồm có:** Các trường nhập họ tên, tên đăng nhập, email, số điện thoại, mật khẩu và xác nhận mật khẩu, nút tạo tài khoản cùng thông báo kiểm lệ dữ liệu đầu vào.

### 4.2. Phân hệ Khách hàng (`CUSTOMER`)

- **Hình 4.6 — Giao diện Giỏ hàng** (`docs/screenshots/06_gio-hang.png`)
  - **Giải thích:** Hiển thị chi tiết các sản phẩm khách hàng đã chọn trong phiên làm việc, đồng bộ đơn giá và tồn kho thực tế từ CSDL trước khi chuyển sang bước đặt hàng.
  - **Gồm có:** Bảng sản phẩm có ảnh thu nhỏ cố định kích thước, tên sản phẩm, đơn giá, ô cập nhật số lượng và nút xóa từng dòng, khung tóm tắt tạm tính cùng nút **Tiến hành đặt hàng**.

- **Hình 4.7 — Giao diện Xác nhận đặt hàng & Chọn phương thức thanh toán** (`docs/screenshots/07_thanh-toan-checkout.png`)
  - **Giải thích:** Cho phép khách hàng nhập địa chỉ giao hàng, áp mã voucher khuyến mãi và lựa chọn linh hoạt giữa thanh toán khi nhận hàng (COD) hoặc chuyển khoản ngân hàng quét mã VietQR.
  - **Gồm có:** Thông tin người nhận nạp sẵn từ tài khoản, ô địa chỉ giao hàng, khung áp dụng voucher gợi ý mã đang hoạt động (`GIAM500K`, `WELCOME10`), 2 thẻ chọn phương thức thanh toán kèm khung xem trước mã QR **MB Bank** (`0865368918` — `HA HUY HOANG`) và cột tóm tắt đơn hàng cố định bên phải.

- **Hình 4.8 — Giao diện Chi tiết đơn hàng chuyển khoản kèm mã VietQR** (`docs/screenshots/08_chi-tiet-don-hang-qr.png`)
  - **Giải thích:** Hiển thị trạng thái xử lý trực quan của đơn hàng chuyển khoản chưa thanh toán (`#109`), cung cấp đầy đủ thông tin để khách hàng quét mã QR và sao chép chính xác nội dung đối soát.
  - **Gồm có:** Thanh tiêu đề đơn hàng kèm badge trạng thái, thanh tiến trình 4 bước (`Chờ xác nhận` $\to$ `Đã xác nhận` $\to$ `Đang giao` $\to$ `Hoàn tất`), lưới thông tin đơn, khối **Hướng dẫn chuyển khoản ngân hàng** 2 cột (ảnh VietQR MB Bank + nút sao chép STK, số tiền và mã nội dung `CORETECH-109`), bảng sản phẩm trong đơn và nút **Hủy đơn hàng**.

- **Hình 4.9 — Giao diện Danh sách lịch sử đơn hàng cá nhân** (`docs/screenshots/09_danh-sach-don-hang.png`)
  - **Giải thích:** Tổng hợp toàn bộ các đơn hàng của khách hàng đang đăng nhập (bảo vệ chống IDOR theo `customer_id` trong session), giúp tra cứu nhanh trạng thái giao hàng và trạng thái thanh toán.
  - **Gồm có:** Nút chuyển nhanh sang **Bảo hành & Đổi trả**, bảng danh sách đơn gồm mã đơn, ngày đặt, phương thức & trạng thái thanh toán, tổng tiền sau giảm giá, badge trạng thái đơn và nút **Xem chi tiết**.

- **Hình 4.10 — Giao diện Yêu cầu Bảo hành & Đổi trả của khách hàng** (`docs/screenshots/10_yeu-cau-bao-hanh-doi-tra.png`)
  - **Giải thích:** Giúp khách hàng theo dõi toàn bộ các phiếu bảo hành và đổi trả đã gửi từ những đơn hàng ở trạng thái hoàn tất (`COMPLETED`), bao gồm phản hồi chính thức từ cửa hàng.
  - **Gồm có:** Danh sách phiếu bảo hành/đổi trả của cá nhân khách hàng hiển thị mã phiếu, mã đơn gốc, sản phẩm, badge phân loại (`Bảo hành kỹ thuật` / `Đổi trả cơ bản` / `Khiếu nại phức tạp`), tiến độ xử lý, mô tả lỗi đã gửi và ghi chú phản hồi từ nhân viên.

### 4.3. Phân hệ Nhân viên Bán hàng (`SALES`)

- **Hình 4.11 — Bảng điều khiển Tổng quan Nhân viên Bán hàng** (`docs/screenshots/12_sales_dashboard.png`)
  - **Giải thích:** Cung cấp cái nhìn tức thời về khối lượng công việc tồn đọng trong ca trực của nhân viên bán hàng thay cho màn hình menu tĩnh.
  - **Gồm có:** Thanh sidebar phân quyền riêng cho vai trò `SALES`, 4 thẻ KPI số liệu thực (`Đơn chờ xác nhận`, `Chờ đối soát thanh toán`, `Đổi trả cơ bản đang mở`, `Phiếu tư vấn PC chờ`), lưới lối tắt nghiệp vụ có badge đếm số việc cần xử lý và bảng **Việc cần xử lý ngay**.

- **Hình 4.12 — Giao diện Quản lý, Xử lý đơn hàng & Đối soát thanh toán (`SALES`)** (`docs/screenshots/13_sales_quan-ly-don-hang.png`)
  - **Giải thích:** Cho phép nhân viên bán hàng lọc đơn theo từ khóa, trạng thái đơn, phương thức và trạng thái thanh toán, xác nhận đã nhận chuyển khoản và cập nhật vòng đời đơn hàng một chiều.
  - **Gồm có:** Dải thẻ thống kê nhanh theo trạng thái, khối chi tiết đơn hàng đang chọn kèm nút **Xác nhận đã thanh toán** và các nút chuyển trạng thái hợp lệ (riêng đơn $\ge 50$ triệu hiển thị cảnh báo chờ `ADMIN` phê duyệt), bộ lọc đa tiêu chí và bảng danh sách đơn phân trang.

- **Hình 4.13 — Giao diện Tiếp nhận & Chuyển cấp Đổi trả (`SALES`)** (`docs/screenshots/14_sales_doi-tra-khieu-nai.png`)
  - **Giải thích:** Thực thi quy trình hậu mãi 3 cấp, giới hạn nhân viên bán hàng xử lý các phiếu đổi trả cơ bản (`RETURN_BASIC`) và hỗ trợ chuyển cấp lên Quản trị viên khi phát sinh khiếu nại phức tạp.
  - **Gồm có:** Chi tiết phiếu đổi trả (`#2`), ô nhập ghi chú phản hồi cho khách, các nút cập nhật trạng thái xử lý, nút **Chuyển Admin xử lý** (`escalate` sang `RETURN_COMPLEX`) và danh sách phiếu đổi trả được phân quyền.

- **Hình 4.14 — Giao diện Tra cứu nội bộ chỉ đọc (`SALES`)** (`docs/screenshots/15_sales_tra-cuu-noi-bo.png`)
  - **Giải thích:** Cung cấp công cụ tra cứu nhanh thông số kỹ thuật, tồn kho và mã voucher đang có hiệu lực cho nhân viên bán hàng tư vấn khách mà không nới lỏng quyền sửa dữ liệu sản phẩm.
  - **Gồm có:** Nhãn chế độ chỉ đọc (`Read-only`), thanh chuyển tab theo vai trò (`Sản phẩm & Thông số`, `Voucher đang hiệu lực`), bộ lọc tìm kiếm theo từ khóa/danh mục và bảng sản phẩm hiển thị ảnh thu nhỏ, thông số kỹ thuật đầy đủ, giá bán và trạng thái kho.

### 4.4. Phân hệ Nhân viên Kho (`WAREHOUSE`)

- **Hình 4.15 — Bảng điều khiển Tổng quan Nhân viên Kho** (`docs/screenshots/16_warehouse_dashboard.png`)
  - **Giải thích:** Tập trung cảnh báo ngay các mặt hàng hết hàng hoặc sắp hết hàng để bộ phận kho ưu tiên lập kế hoạch nhập bổ sung kịp thời.
  - **Gồm có:** Sidebar nghiệp vụ kho, 4 thẻ KPI tồn kho (`Sản phẩm hết hàng`, `Sắp hết hàng 1–5`, `Đơn chờ xuất kho`, `Tổng SP đang quản lý`), lưới lối tắt nghiệp vụ và bảng ưu tiên các sản phẩm cần nhập hoặc kiểm kê ngay.

- **Hình 4.16 — Giao diện Quản lý Tồn kho & Nhập kho theo Nhà cung cấp** (`docs/screenshots/17_warehouse_ton-kho-nhap-kho.png`)
  - **Giải thích:** Hỗ trợ nhân viên kho lọc nhanh mức tồn kho (`Hết hàng`, `Sắp hết`, `Ổn định`), thực hiện nhập kho nguyên tử tự động sinh `StockReceipts` + `StockReceiptDetails` hoặc giảm kho an toàn chống âm kho.
  - **Gồm có:** 4 thẻ đếm tồn kho bấm lọc nhanh, bộ lọc từ khóa/danh mục/mức tồn và bảng tồn kho tích hợp sẵn dropdown chọn nhà cung cấp, ô số lượng, nút **+ Nhập**, **- Giảm** và nút **Kiểm kê** trên từng dòng sản phẩm.

- **Hình 4.17 — Giao diện Kiểm kê điều chỉnh tồn kho thực tế & Lịch sử kho** (`docs/screenshots/18_warehouse_kiem-ke-lich-su.png`)
  - **Giải thích:** Cho phép nhân viên kho đối chiếu số lượng tồn thực tế đếm được với số liệu hệ thống, bắt buộc ghi lý do khi có chênh lệch và lưu vết đầy đủ vào bảng `StockAudits`.
  - **Gồm có:** Khung **Kiểm kê & Điều chỉnh tồn kho thực tế** hiển thị sản phẩm đang kiểm, tồn hệ thống hiện tại, ô nhập tồn thực tế, ô lý do điều chỉnh và khu vực **Lịch sử biến động kho** 3 tab (`Nhập kho`, `Xuất kho`, `Kiểm kê`).

### 4.5. Phân hệ Nhân viên Kỹ thuật (`TECHNICAL`)

- **Hình 4.18 — Bảng điều khiển Tổng quan Nhân viên Kỹ thuật** (`docs/screenshots/19_technical_dashboard.png`)
  - **Giải thích:** Hiển thị tổng hợp các phiếu bảo hành kỹ thuật (`WARRANTY`) theo tiến độ xử lý, giúp kỹ thuật viên theo dõi nhanh các phiếu chờ tiếp nhận và đang sửa chữa.
  - **Gồm có:** Sidebar kỹ thuật với các bộ lọc trạng thái nhanh, 4 thẻ KPI (`Phiếu chờ tiếp nhận`, `Đang kiểm tra / Sửa`, `Hoàn tất trong tháng`, `Tổng phiếu bảo hành`), lưới lối tắt và bảng các phiếu bảo hành đang mở cần kiểm tra.

- **Hình 4.19 — Giao diện Xử lý phiếu Bảo hành kỹ thuật** (`docs/screenshots/20_technical_bao-hanh.png`)
  - **Giải thích:** Quản lý chi tiết từng phiếu bảo hành (`#1`) theo máy trạng thái một chiều (`RECEIVED` $\to$ `PROCESSING` $\to$ `DONE` $\to$ `RETURNED` hoặc `REJECTED`) và khóa chặt phạm vi xử lý của vai trò `TECHNICAL` ở loại `WARRANTY`.
  - **Gồm có:** Dải thống kê 6 trạng thái, thanh tiến trình 4 bước của phiếu đang chọn, thông tin khách hàng – đơn gốc – sản phẩm, mô tả lỗi, ô ghi chú kết quả kiểm tra kỹ thuật và cụm nút chuyển trạng thái có hộp thoại xác nhận.

### 4.6. Phân hệ Quản trị viên (`ADMIN`)

- **Hình 4.20 — Bảng điều khiển Báo cáo Doanh thu & Thống kê (`ADMIN`)** (`docs/screenshots/21_admin_dashboard-doanh-thu.png`)
  - **Giải thích:** Cung cấp hệ thống báo cáo kinh doanh trực quan hoàn toàn không phụ thuộc thư viện biểu đồ ngoài (dựng bằng `<svg>` cục bộ), phân tách rõ doanh thu thực thu (`PAID`) và giá trị chờ đối soát (`UNPAID`) đã trừ voucher và loại trừ đơn hủy.
  - **Gồm có:** Bộ lọc khoảng thời gian (`7 ngày`, `30 ngày`, `Toàn bộ`, tùy chọn `Từ ngày – Đến ngày`), nút **Xuất báo cáo CSV** (UTF-8 BOM chống CSV injection), 4 thẻ KPI tài chính & tồn kho, biểu đồ cột doanh thu theo tháng, biểu đồ phân bổ 6 trạng thái đơn + tỷ lệ `COD`/`QR`, bảng **Top 5 sản phẩm bán chạy** và danh sách **Đơn hàng gần đây**.

- **Hình 4.21 — Giao diện Quản lý Sản phẩm (`ADMIN`)** (`docs/screenshots/22_admin_quan-ly-san-pham.png`)
  - **Giải thích:** Cho phép Quản trị viên thêm mới, cập nhật thông tin, gắn đường dẫn hình ảnh sản phẩm (có kiểm duyệt scheme URL an toàn và xem trước trực tiếp) hoặc bật/tắt trạng thái kinh doanh.
  - **Gồm có:** Form thêm/sửa sản phẩm kèm ô nhập `imageUrl` và khung live preview ảnh, bộ lọc tìm kiếm theo danh mục/trạng thái và bảng danh sách sản phẩm hiển thị ảnh thu nhỏ `48x36px`, giá bán, tồn kho và nút thao tác.

- **Hình 4.22 — Giao diện Quản lý Danh mục 2 cấp (`ADMIN`)** (`docs/screenshots/23_admin_quan-ly-danh-muc.png`)
  - **Giải thích:** Quản trị cây danh mục sản phẩm cha – con (quan hệ đệ quy `parent_id`), tự động chặn vòng lặp danh mục và chặn xóa danh mục đang chứa sản phẩm hoặc danh mục con.
  - **Gồm có:** Biểu mẫu thêm/sửa danh mục kèm dropdown chọn danh mục cha và bảng danh mục hiển thị rõ phân cấp, số danh mục con, số sản phẩm trực thuộc và các nút sửa/xóa an toàn.

- **Hình 4.23 — Giao diện Quản lý Nhà cung cấp (`ADMIN`)** (`docs/screenshots/24_admin_quan-ly-nha-cung-cap.png`)
  - **Giải thích:** Quản lý tập trung danh sách đối tác cung ứng và công nợ, đồng bộ trực tiếp với dropdown chọn nhà cung cấp ở phân hệ nhập kho và danh bạ chỉ đọc của nhân viên kho.
  - **Gồm có:** Form thêm/sửa nhà cung cấp (tên, thông tin liên hệ, công nợ), ô tìm kiếm nhanh và bảng danh sách kèm số lượng phiếu nhập đã phát sinh (tự động chặn xóa nhà cung cấp đã có phiếu nhập).

- **Hình 4.24 — Giao diện Quản lý Mã giảm giá / Voucher (`ADMIN`)** (`docs/screenshots/25_admin_quan-ly-khuyen-mai.png`)
  - **Giải thích:** Thiết lập và kiểm soát toàn bộ chương trình khuyến mãi theo tỷ lệ phần trăm (`PERCENT`) hoặc số tiền cố định (`AMOUNT`) kèm ràng buộc khoảng ngày hiệu lực (`end_date >= start_date`).
  - **Gồm có:** Form tạo/cập nhật mã voucher, bộ lọc theo trạng thái hiệu lực (`Đang hoạt động`, `Sắp diễn ra`, `Đã hết hạn`) và bảng quản lý hiển thị mức giảm, thời hạn áp dụng và số đơn hàng đã sử dụng mã.

- **Hình 4.25 — Giao diện Quản lý Người dùng & Phân quyền (`ADMIN`)** (`docs/screenshots/26_admin_quan-ly-nguoi-dung.png`)
  - **Giải thích:** Quản trị toàn bộ tài khoản nhân viên và khách hàng, cho phép tạo tài khoản nội bộ theo vai trò, cập nhật vai trò và khóa/mở khóa tài khoản (`is_active`) với cơ chế tự bảo vệ không cho Admin tự khóa chính mình.
  - **Gồm có:** Form tạo/sửa người dùng theo 5 vai trò, bộ lọc tìm kiếm theo vai trò/trạng thái và bảng tài khoản kèm nút chuyển trạng thái khóa/mở khóa tức thì.

- **Hình 4.26 — Giao diện Kiểm duyệt Đánh giá sản phẩm (`ADMIN`)** (`docs/screenshots/27_admin_kiem-duyet-danh-gia.png`)
  - **Giải thích:** Hỗ trợ Quản trị viên giám sát nội dung đánh giá từ khách hàng trên toàn hệ thống và xóa kịp thời các bình luận vi phạm quy định.
  - **Gồm có:** Bộ lọc đánh giá theo số sao (1–5 sao) và từ khóa tìm kiếm, bảng tổng hợp thông tin sản phẩm, khách hàng, xếp hạng sao, nội dung bình luận (bọc `<c:out>` chống XSS) và nút xóa kèm xác nhận.

- **Hình 4.27 — Giao diện Phê duyệt Đơn hàng lớn ($\ge 50$ triệu VNĐ) dành riêng cho `ADMIN`** (`docs/screenshots/28_admin_don-lon-va-khieu-nai.png`)
  - **Giải thích:** Minh họa cơ chế kiểm soát phân quyền cấp cao: các đơn hàng có tổng giá trị thanh toán cuối từ `50.000.000 ₫` trở lên (như đơn `#6` trị giá `69.800.000 ₫`) tự động vào trạng thái `PENDING_APPROVAL` và chỉ tài khoản `ADMIN` mới được phép phê duyệt hoặc từ chối.
  - **Gồm có:** Bộ lọc trạng thái `Chờ duyệt đơn lớn`, khung chi tiết đơn `#6` hiển thị đầy đủ sản phẩm và tổng thanh toán, thanh thông báo thẩm quyền `ADMIN` kèm 2 nút nổi bật **Phê duyệt đơn lớn (Xác nhận)** và **Từ chối & Hủy đơn**.
