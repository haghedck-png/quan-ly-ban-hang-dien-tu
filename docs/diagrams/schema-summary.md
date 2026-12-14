# Tóm tắt Lược đồ Cơ sở dữ liệu `QLBHDTnew` (CoreTech)

Tài liệu được trích xuất trực tiếp từ lược đồ thực tế của SQL Server database `QLBHDTnew` (loại trừ bảng hệ thống `sysdiagrams`), đồng bộ 100% với bộ 3 sơ đồ ERD:
- **Mức 1 (Quan niệm — Chen):** [erd-level-1-conceptual.drawio](erd-level-1-conceptual.drawio)
- **Mức 2 (Logic — Mermaid):** [erd-level-2-logical.mmd](erd-level-2-logical.mmd)
- **Mức 3 (Vật lý — Mermaid):** [erd-level-3-physical.mmd](erd-level-3-physical.mmd)

---

## 1. Thống kê tổng quan

| Chỉ số | Giá trị thực tế |
| --- | ---: |
| Tổng số bảng nghiệp vụ (`dbo`) | **13** |
| Tổng số cột | **79** |
| Tổng số khóa chính (`PK`) | **13** (toàn bộ là `INT IDENTITY(1,1)`) |
| Tổng số khóa ngoại (`FK`) | **19** |
| Tổng số ràng buộc / chỉ mục duy nhất (`UK`) | **4** (3 `UNIQUE constraint` + 1 filtered unique index `UX_Users_Email`) |
| Tổng số ràng buộc mặc định (`DEFAULT`) | **15** |
| Tổng số ràng buộc kiểm tra (`CHECK`) | **19** |

---

## 2. Danh sách 13 bảng nghiệp vụ

| STT | Tên bảng | Tên tiếng Việt | Phân hệ | Số cột | Khóa chính | Khóa ngoại | Vai trò nghiệp vụ |
| :-: | --- | --- | --- | :-: | --- | --- | --- |
| 1 | `Roles` | Vai trò | Phân quyền | 2 | `role_id` | — | Lưu 5 vai trò hệ thống (`ADMIN`, `SALES`, `WAREHOUSE`, `TECHNICAL`, `CUSTOMER`) |
| 2 | `Users` | Người dùng | Phân quyền | 8 | `user_id` | `role_id` | Lưu tài khoản quản trị, nhân viên và khách hàng |
| 3 | `Categories` | Danh mục | Sản phẩm | 3 | `category_id` | `parent_id` | Danh mục sản phẩm phân cấp cha – con (đệ quy) |
| 4 | `Products` | Sản phẩm | Sản phẩm | 8 | `product_id` | `category_id` | Danh mục laptop/linh kiện, thông số kỹ thuật, giá, tồn kho, ảnh |
| 5 | `Promotions` | Khuyến mãi / Voucher | Bán hàng | 6 | `promo_id` | — | Mã giảm giá theo `%` hoặc số tiền cố định theo khoảng ngày |
| 6 | `Orders` | Đơn hàng | Bán hàng | 10 | `order_id` | `customer_id`, `staff_id`, `promo_id` | Đơn đặt hàng ONLINE/POS, vòng đời trạng thái, phương thức & trạng thái thanh toán |
| 7 | `OrderDetails` | Chi tiết đơn hàng | Bán hàng | 5 | `order_detail_id` | `order_id`, `product_id` | Tách quan hệ N–N giữa `Orders` và `Products`, chốt đơn giá tại thời điểm mua |
| 8 | `Reviews` | Đánh giá sản phẩm | Chăm sóc KH | 6 | `review_id` | `user_id`, `product_id` | Đánh giá 1–5 sao và nhận xét của khách đã mua hoàn tất |
| 9 | `WarrantyRequests` | Bảo hành & Đổi trả | Hậu mãi | 9 | `request_id` | `order_detail_id`, `user_id`, `tech_staff_id` | Phiếu bảo hành kỹ thuật (`WARRANTY`), đổi trả cơ bản (`RETURN_BASIC`) và phức tạp (`RETURN_COMPLEX`) |
| 10 | `Suppliers` | Nhà cung cấp | Kho hàng | 4 | `supplier_id` | — | Danh bạ nhà cung cấp hàng hóa và công nợ |
| 11 | `StockReceipts` | Phiếu nhập kho | Kho hàng | 5 | `receipt_id` | `supplier_id`, `warehouse_staff_id` | Phiếu nhập hàng từ nhà cung cấp do nhân viên kho lập |
| 12 | `StockReceiptDetails` | Chi tiết phiếu nhập | Kho hàng | 5 | `receipt_detail_id` | `receipt_id`, `product_id` | Tách quan hệ N–N giữa `StockReceipts` và `Products`, lưu SL và giá nhập |
| 13 | `StockAudits` | Phiếu kiểm kê kho | Kho hàng | 8 | `audit_id` | `product_id`, `staff_id` | Lịch sử đối chiếu tồn hệ thống vs tồn thực tế và chênh lệch |

---

## 3. Danh sách đầy đủ 19 khóa ngoại (`FOREIGN KEY`)

| STT | Tên ràng buộc `FK` | Bảng con (`Cột FK`) | Bảng cha (`Cột PK`) | Bắt buộc | Quan hệ | Vai trò ngữ nghĩa |
| :-: | --- | --- | --- | :-: | :-: | --- |
| 1 | `FK_Users_Roles` | `Users(role_id)` | `Roles(role_id)` | `NOT NULL` | `1 – N` | Phân quyền vai trò người dùng |
| 2 | `FK_Categories_Parent` | `Categories(parent_id)` | `Categories(category_id)` | `NULL` | `0..1 – N` | Cây danh mục cha – con (đệ quy) |
| 3 | `FK_Products_Categories` | `Products(category_id)` | `Categories(category_id)` | `NOT NULL` | `1 – N` | Phân loại sản phẩm theo danh mục |
| 4 | `FK_Orders_Customer` | `Orders(customer_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng đặt mua đơn hàng |
| 5 | `FK_Orders_Staff` | `Orders(staff_id)` | `Users(user_id)` | `NULL` | `0..1 – N` | Nhân viên bán hàng / Admin xử lý đơn |
| 6 | `FK_Orders_Promo` | `Orders(promo_id)` | `Promotions(promo_id)` | `NULL` | `0..1 – N` | Voucher giảm giá áp dụng cho đơn |
| 7 | `FK_OrderDetails_Orders` | `OrderDetails(order_id)` | `Orders(order_id)` | `NOT NULL` | `1 – N` | Các dòng sản phẩm thuộc đơn hàng |
| 8 | `FK_OrderDetails_Products` | `OrderDetails(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được mua trong đơn hàng |
| 9 | `FK_Reviews_Users` | `Reviews(user_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng viết đánh giá |
| 10 | `FK_Reviews_Products` | `Reviews(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được đánh giá |
| 11 | `FK_Warranty_OrderDetails` | `WarrantyRequests(order_detail_id)` | `OrderDetails(order_detail_id)` | `NOT NULL` | `1 – N` | Dòng sản phẩm đã mua phát sinh bảo hành/đổi trả |
| 12 | `FK_Warranty_User` | `WarrantyRequests(user_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Khách hàng gửi yêu cầu bảo hành/đổi trả |
| 13 | `FK_Warranty_Tech` | `WarrantyRequests(tech_staff_id)` | `Users(user_id)` | `NULL` | `0..1 – N` | Nhân viên kỹ thuật / Sales / Admin phụ trách xử lý |
| 14 | `FK_Receipts_Suppliers` | `StockReceipts(supplier_id)` | `Suppliers(supplier_id)` | `NOT NULL` | `1 – N` | Nhà cung cấp giao lô hàng nhập kho |
| 15 | `FK_Receipts_Staff` | `StockReceipts(warehouse_staff_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Nhân viên kho lập phiếu nhập |
| 16 | `FK_ReceiptDetails_Receipts` | `StockReceiptDetails(receipt_id)` | `StockReceipts(receipt_id)` | `NOT NULL` | `1 – N` | Các dòng hàng thuộc phiếu nhập kho |
| 17 | `FK_ReceiptDetails_Products` | `StockReceiptDetails(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được nhập kho |
| 18 | `FK_StockAudits_Products` | `StockAudits(product_id)` | `Products(product_id)` | `NOT NULL` | `1 – N` | Sản phẩm được kiểm kê tồn kho |
| 19 | `FK_StockAudits_Staff` | `StockAudits(staff_id)` | `Users(user_id)` | `NOT NULL` | `1 – N` | Nhân viên thực hiện kiểm kê kho |

*(Toàn bộ 19 khóa ngoại đều có hành vi tham chiếu `ON DELETE NO ACTION` và `ON UPDATE NO ACTION`.)*

---

## 4. Từ điển dữ liệu rút gọn (13 bảng)

### 4.1. `Roles` (Vai trò)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `role_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã vai trò |
| `role_name` | `VARCHAR(30)` | `UK` | `NOT NULL` | `UNIQUE` | Tên vai trò (`ADMIN`, `SALES`, `WAREHOUSE`, `TECHNICAL`, `CUSTOMER`) |

### 4.2. `Users` (Người dùng)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `user_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã người dùng |
| `role_id` | `INT` | `FK` | `NOT NULL` | `FK -> Roles(role_id)` | Mã vai trò phân quyền |
| `username` | `VARCHAR(50)` | `UK` | `NOT NULL` | `UNIQUE` | Tên đăng nhập |
| `password` | `VARCHAR(100)` | — | `NOT NULL` | — | Mật khẩu đã băm (BCrypt) |
| `fullname` | `NVARCHAR(100)` | — | `NOT NULL` | — | Họ và tên hiển thị |
| `email` | `VARCHAR(100)` | `UK` | `NULL` | `UNIQUE WHERE email IS NOT NULL` (`UX_Users_Email`) | Địa chỉ email |
| `phone` | `VARCHAR(15)` | — | `NULL` | — | Số điện thoại liên hệ |
| `is_active` | `BIT` | — | `NOT NULL` | `DEFAULT 1` | Trạng thái hoạt động (`1`: mở, `0`: khóa) |

### 4.3. `Categories` (Danh mục)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `category_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã danh mục |
| `parent_id` | `INT` | `FK` | `NULL` | `FK -> Categories(category_id)` | Mã danh mục cha (`NULL` nếu là danh mục gốc) |
| `category_name` | `NVARCHAR(100)` | — | `NOT NULL` | — | Tên danh mục sản phẩm |

### 4.4. `Products` (Sản phẩm)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `product_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã sản phẩm |
| `category_id` | `INT` | `FK` | `NOT NULL` | `FK -> Categories(category_id)` | Mã danh mục chứa sản phẩm |
| `product_name` | `NVARCHAR(200)` | — | `NOT NULL` | — | Tên sản phẩm |
| `specs` | `NVARCHAR(500)` | — | `NULL` | — | Thông số kỹ thuật tóm tắt |
| `price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (price >= 0)` | Giá bán niêm yết (VNĐ) |
| `stock_quantity` | `INT` | — | `NOT NULL` | `DEFAULT 0`, `CHECK (stock_quantity >= 0)` | Số lượng tồn kho hiện tại |
| `is_available` | `BIT` | — | `NOT NULL` | `DEFAULT 1` | Trạng thái kinh doanh (`1`: đang bán, `0`: ngừng bán) |
| `image_url` | `NVARCHAR(500)` | — | `NULL` | — | Đường dẫn URL hoặc đường dẫn nội bộ ảnh sản phẩm |

### 4.5. `Promotions` (Khuyến mãi / Voucher)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `promo_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã chương trình khuyến mãi |
| `code` | `VARCHAR(30)` | `UK` | `NOT NULL` | `UNIQUE` | Mã voucher khách nhập khi thanh toán |
| `discount_type` | `VARCHAR(10)` | — | `NOT NULL` | `CHECK ('PERCENT', 'AMOUNT')` | Hình thức giảm theo phần trăm hoặc tiền mặt |
| `discount_value` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (discount_value > 0)` | Giá trị giảm (`%` hoặc VNĐ) |
| `start_date` | `DATE` | — | `NOT NULL` | — | Ngày bắt đầu hiệu lực |
| `end_date` | `DATE` | — | `NOT NULL` | `CK_Promotions_Date: end_date >= start_date` | Ngày hết hạn hiệu lực |

### 4.6. `Orders` (Đơn hàng)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `order_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã đơn hàng |
| `customer_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng đặt đơn |
| `staff_id` | `INT` | `FK` | `NULL` | `FK -> Users(user_id)` | Nhân viên / Admin xác nhận & xử lý đơn |
| `promo_id` | `INT` | `FK` | `NULL` | `FK -> Promotions(promo_id)` | Mã khuyến mãi áp dụng (nếu có) |
| `order_channel` | `VARCHAR(10)` | — | `NOT NULL` | `CHECK ('ONLINE', 'POS')` | Kênh đặt hàng |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'PENDING'`, `CHECK ('PENDING','PENDING_APPROVAL','CONFIRMED','SHIPPING','COMPLETED','CANCELLED')` | Trạng thái vòng đời đơn hàng |
| `shipping_address` | `NVARCHAR(255)` | — | `NOT NULL` | — | Địa chỉ giao hàng |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm tạo đơn |
| `payment_method` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'COD'`, `CHECK ('COD','BANK_TRANSFER')` | Phương thức thanh toán |
| `payment_status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'UNPAID'`, `CHECK ('UNPAID','PAID')` | Trạng thái thanh toán |

### 4.7. `OrderDetails` (Chi tiết đơn hàng)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `order_detail_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã chi tiết đơn hàng |
| `order_id` | `INT` | `FK` | `NOT NULL` | `FK -> Orders(order_id)` | Mã đơn hàng |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Mã sản phẩm |
| `quantity` | `INT` | — | `NOT NULL` | `CHECK (quantity > 0)` | Số lượng mua |
| `unit_price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (unit_price >= 0)` | Đơn giá chốt tại thời điểm đặt hàng (VNĐ) |

### 4.8. `Reviews` (Đánh giá sản phẩm)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `review_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã đánh giá |
| `user_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng đánh giá |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Sản phẩm được đánh giá |
| `rating` | `INT` | — | `NOT NULL` | `CHECK (rating >= 1 AND rating <= 5)` | Điểm đánh giá (1–5 sao) |
| `comment` | `NVARCHAR(500)` | — | `NULL` | — | Nội dung nhận xét |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm gửi đánh giá |

### 4.9. `WarrantyRequests` (Yêu cầu bảo hành & Đổi trả)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `request_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã phiếu bảo hành / đổi trả |
| `order_detail_id` | `INT` | `FK` | `NOT NULL` | `FK -> OrderDetails(order_detail_id)` | Dòng sản phẩm đã mua thuộc đơn hoàn tất |
| `user_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Khách hàng gửi yêu cầu |
| `tech_staff_id` | `INT` | `FK` | `NULL` | `FK -> Users(user_id)` | Nhân viên kỹ thuật / Sales / Admin phụ trách |
| `request_type` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'WARRANTY'`, `CHECK ('WARRANTY','RETURN_BASIC','RETURN_COMPLEX')` | Phân loại xử lý 3 cấp |
| `issue_description` | `NVARCHAR(500)` | — | `NOT NULL` | — | Mô tả lỗi / lý do yêu cầu từ khách hàng |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'RECEIVED'`, `CHECK ('RECEIVED','PROCESSING','DONE','RETURNED','REJECTED')` | Trạng thái xử lý phiếu |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm tạo phiếu |
| `resolution_note` | `NVARCHAR(500)` | — | `NULL` | — | Ghi chú kết quả xử lý / phản hồi nội bộ |

### 4.10. `Suppliers` (Nhà cung cấp)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `supplier_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã nhà cung cấp |
| `supplier_name` | `NVARCHAR(150)` | — | `NOT NULL` | — | Tên đối tác / nhà cung cấp |
| `contact_info` | `NVARCHAR(255)` | — | `NULL` | — | Thông tin liên hệ (SĐT, email, địa chỉ) |
| `debt_amount` | `DECIMAL(14,0)` | — | `NOT NULL` | `DEFAULT 0`, `CHECK (debt_amount >= 0)` | Công nợ hiện tại (VNĐ) |

### 4.11. `StockReceipts` (Phiếu nhập kho)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `receipt_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã phiếu nhập kho |
| `supplier_id` | `INT` | `FK` | `NOT NULL` | `FK -> Suppliers(supplier_id)` | Nhà cung cấp giao hàng |
| `warehouse_staff_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Nhân viên kho lập phiếu |
| `receipt_date` | `DATE` | — | `NOT NULL` | `DEFAULT GETDATE()` | Ngày nhập kho |
| `status` | `VARCHAR(20)` | — | `NOT NULL` | `DEFAULT 'PENDING'`, `CHECK ('PENDING','RECEIVED','CANCELLED')` | Trạng thái phiếu nhập |

### 4.12. `StockReceiptDetails` (Chi tiết phiếu nhập kho)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `receipt_detail_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã dòng chi tiết phiếu nhập |
| `receipt_id` | `INT` | `FK` | `NOT NULL` | `FK -> StockReceipts(receipt_id)` | Mã phiếu nhập kho |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Mã sản phẩm nhập |
| `quantity` | `INT` | — | `NOT NULL` | `CHECK (quantity > 0)` | Số lượng nhập kho |
| `import_price` | `DECIMAL(12,0)` | — | `NOT NULL` | `CHECK (import_price >= 0)` | Đơn giá nhập (VNĐ) |

### 4.13. `StockAudits` (Phiếu kiểm kê kho)
| Cột | Kiểu SQL Server | Khóa | Null | Mặc định / Ràng buộc | Mô tả |
| --- | --- | :-: | :-: | --- | --- |
| `audit_id` | `INT` | `PK` | `NOT NULL` | `IDENTITY(1,1)` | Mã bản ghi kiểm kê |
| `product_id` | `INT` | `FK` | `NOT NULL` | `FK -> Products(product_id)` | Sản phẩm được kiểm kê |
| `staff_id` | `INT` | `FK` | `NOT NULL` | `FK -> Users(user_id)` | Nhân viên thực hiện kiểm kê |
| `system_quantity` | `INT` | — | `NOT NULL` | — | Số lượng tồn trên hệ thống trước kiểm kê |
| `actual_quantity` | `INT` | — | `NOT NULL` | `CHECK (actual_quantity >= 0)` | Số lượng tồn thực tế đếm được |
| `difference` | `INT` | — | `NOT NULL` | — | Chênh lệch (`actual_quantity - system_quantity`) |
| `note` | `NVARCHAR(500)` | — | `NULL` | — | Lý do chênh lệch / ghi chú kiểm kê |
| `created_date` | `DATETIME` | — | `NOT NULL` | `DEFAULT GETDATE()` | Thời điểm ghi nhận kiểm kê |
