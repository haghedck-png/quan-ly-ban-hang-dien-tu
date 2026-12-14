/* ============================================================
   CORETECH - XÂY DỰNG WEBSITE QUẢN LÝ BÁN HÀNG ĐIỆN TỬ (SQL Server)
   Lược đồ đồng bộ thực tế QLBHDTnew (14 bảng):
   Roles, Users, Categories, Products, Promotions, Orders, OrderDetails,
   Reviews, WarrantyRequests, Suppliers, StockReceipts, StockReceiptDetails,
   StockAudits, ConsultationRequests
   ============================================================ */

USE master;
GO

/* ---------- 1. Tạo database (kiểm tra tồn tại trước khi tạo) ---------- */
IF DB_ID(N'QLBHDTnew') IS NOT NULL
BEGIN
    ALTER DATABASE QLBHDTnew SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE QLBHDTnew;
END
GO

CREATE DATABASE QLBHDTnew COLLATE Vietnamese_100_CI_AS;
GO

USE QLBHDTnew;
GO

/* ---------- 2. Tạo bảng (bảng cha trước, bảng con sau) ---------- */

-- Vai trò: 1 ADMIN, 2 SALES, 3 WAREHOUSE, 4 TECHNICAL, 5 CUSTOMER
CREATE TABLE Roles (
    role_id   INT IDENTITY(1,1) PRIMARY KEY,
    role_name VARCHAR(30) NOT NULL UNIQUE
);

-- Người dùng (nhân viên và khách hàng dùng chung, phân biệt bằng role_id)
CREATE TABLE Users (
    user_id   INT IDENTITY(1,1) PRIMARY KEY,
    role_id   INT NOT NULL,
    username  VARCHAR(50)   NOT NULL UNIQUE,
    [password] VARCHAR(100) NOT NULL,          -- nên lưu mật khẩu đã băm khi viết code
    fullname  NVARCHAR(100) NOT NULL,
    email     VARCHAR(100)  NULL,
    phone     VARCHAR(15)   NULL,
    is_active BIT NOT NULL DEFAULT 1,           -- 1: hoạt động, 0: bị khóa
    CONSTRAINT FK_Users_Roles FOREIGN KEY (role_id) REFERENCES Roles(role_id)
);
-- Email không trùng (cho phép nhiều tài khoản không có email)
CREATE UNIQUE INDEX UX_Users_Email ON Users(email) WHERE email IS NOT NULL;

-- Danh mục (parent_id để tạo danh mục cha - con)
CREATE TABLE Categories (
    category_id   INT IDENTITY(1,1) PRIMARY KEY,
    parent_id     INT NULL,
    category_name NVARCHAR(100) NOT NULL,
    CONSTRAINT FK_Categories_Parent FOREIGN KEY (parent_id) REFERENCES Categories(category_id)
);

-- Sản phẩm
CREATE TABLE Products (
    product_id     INT IDENTITY(1,1) PRIMARY KEY,
    category_id    INT NOT NULL,
    product_name   NVARCHAR(200) NOT NULL,
    specs          NVARCHAR(500) NULL,          -- thông số kỹ thuật
    price          DECIMAL(12,0) NOT NULL CHECK (price >= 0),
    stock_quantity INT NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    is_available   BIT NOT NULL DEFAULT 1,      -- 1: đang bán, 0: ngừng bán/ẩn
    image_url      NVARCHAR(500) NULL,          -- đường dẫn hình ảnh sản phẩm
    CONSTRAINT FK_Products_Categories FOREIGN KEY (category_id) REFERENCES Categories(category_id)
);

-- Khuyến mãi / mã giảm giá
CREATE TABLE Promotions (
    promo_id       INT IDENTITY(1,1) PRIMARY KEY,
    code           VARCHAR(30) NOT NULL UNIQUE,
    discount_type  VARCHAR(10) NOT NULL CHECK (discount_type IN ('PERCENT', 'AMOUNT')),
    discount_value DECIMAL(12,0) NOT NULL CHECK (discount_value > 0),
    start_date     DATE NOT NULL,
    end_date       DATE NOT NULL,
    CONSTRAINT CK_Promotions_Date CHECK (end_date >= start_date)
);

-- Đơn hàng (customer_id: khách đặt, staff_id: nhân viên xử lý, có thể chưa có)
CREATE TABLE Orders (
    order_id         INT IDENTITY(1,1) PRIMARY KEY,
    customer_id      INT NOT NULL,
    staff_id         INT NULL,
    promo_id         INT NULL,
    order_channel    VARCHAR(10) NOT NULL CHECK (order_channel IN ('ONLINE', 'POS')),
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'PENDING_APPROVAL', 'CONFIRMED', 'SHIPPING', 'COMPLETED', 'CANCELLED')),
    shipping_address NVARCHAR(255) NOT NULL,
    created_date     DATETIME NOT NULL DEFAULT GETDATE(),
    payment_method   VARCHAR(20) NOT NULL
        CONSTRAINT DF_Orders_PaymentMethod DEFAULT 'COD'
        CONSTRAINT CK_Orders_PaymentMethod CHECK (payment_method IN ('COD', 'BANK_TRANSFER')),
    payment_status   VARCHAR(20) NOT NULL
        CONSTRAINT DF_Orders_PaymentStatus DEFAULT 'UNPAID'
        CONSTRAINT CK_Orders_PaymentStatus CHECK (payment_status IN ('UNPAID', 'PAID')),
    CONSTRAINT FK_Orders_Customer FOREIGN KEY (customer_id) REFERENCES Users(user_id),
    CONSTRAINT FK_Orders_Staff    FOREIGN KEY (staff_id)    REFERENCES Users(user_id),
    CONSTRAINT FK_Orders_Promo    FOREIGN KEY (promo_id)    REFERENCES Promotions(promo_id)
);

-- Chi tiết đơn hàng (tách quan hệ N-N giữa Orders và Products)
CREATE TABLE OrderDetails (
    order_detail_id INT IDENTITY(1,1) PRIMARY KEY,
    order_id        INT NOT NULL,
    product_id      INT NOT NULL,
    quantity        INT NOT NULL CHECK (quantity > 0),
    unit_price      DECIMAL(12,0) NOT NULL CHECK (unit_price >= 0),   -- đơn giá tại thời điểm bán
    CONSTRAINT FK_OrderDetails_Orders   FOREIGN KEY (order_id)   REFERENCES Orders(order_id),
    CONSTRAINT FK_OrderDetails_Products FOREIGN KEY (product_id) REFERENCES Products(product_id)
);

-- Đánh giá sản phẩm
CREATE TABLE Reviews (
    review_id    INT IDENTITY(1,1) PRIMARY KEY,
    user_id      INT NOT NULL,
    product_id   INT NOT NULL,
    rating       INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    [comment]    NVARCHAR(500) NULL,
    created_date DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_Reviews_Users    FOREIGN KEY (user_id)    REFERENCES Users(user_id),
    CONSTRAINT FK_Reviews_Products FOREIGN KEY (product_id) REFERENCES Products(product_id)
);

-- Yêu cầu đổi trả / bảo hành (user_id: khách gửi, tech_staff_id: nhân viên phụ trách xử lý)
CREATE TABLE WarrantyRequests (
    request_id        INT IDENTITY(1,1) PRIMARY KEY,
    order_detail_id   INT NOT NULL,
    user_id           INT NOT NULL,
    tech_staff_id     INT NULL,
    request_type      VARCHAR(20) NOT NULL
        CONSTRAINT DF_Warranty_RequestType DEFAULT 'WARRANTY'
        CONSTRAINT CK_Warranty_RequestType CHECK (request_type IN ('WARRANTY', 'RETURN_BASIC', 'RETURN_COMPLEX')),
    issue_description NVARCHAR(500) NOT NULL,
    resolution_note   NVARCHAR(500) NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'RECEIVED'
        CHECK (status IN ('RECEIVED', 'PROCESSING', 'DONE', 'RETURNED', 'REJECTED')),
    created_date      DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_Warranty_OrderDetails FOREIGN KEY (order_detail_id) REFERENCES OrderDetails(order_detail_id),
    CONSTRAINT FK_Warranty_User         FOREIGN KEY (user_id)         REFERENCES Users(user_id),
    CONSTRAINT FK_Warranty_Tech         FOREIGN KEY (tech_staff_id)   REFERENCES Users(user_id)
);

-- Nhà cung cấp (debt_amount: công nợ hiện tại)
CREATE TABLE Suppliers (
    supplier_id   INT IDENTITY(1,1) PRIMARY KEY,
    supplier_name NVARCHAR(150) NOT NULL,
    contact_info  NVARCHAR(255) NULL,
    debt_amount   DECIMAL(14,0) NOT NULL DEFAULT 0 CHECK (debt_amount >= 0)
);

-- Phiếu nhập kho
CREATE TABLE StockReceipts (
    receipt_id         INT IDENTITY(1,1) PRIMARY KEY,
    supplier_id        INT NOT NULL,
    warehouse_staff_id INT NOT NULL,
    receipt_date       DATE NOT NULL DEFAULT GETDATE(),
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT FK_Receipts_Suppliers FOREIGN KEY (supplier_id)        REFERENCES Suppliers(supplier_id),
    CONSTRAINT FK_Receipts_Staff     FOREIGN KEY (warehouse_staff_id) REFERENCES Users(user_id)
);

-- Chi tiết phiếu nhập kho
CREATE TABLE StockReceiptDetails (
    receipt_detail_id INT IDENTITY(1,1) PRIMARY KEY,
    receipt_id        INT NOT NULL,
    product_id        INT NOT NULL,
    quantity          INT NOT NULL CHECK (quantity > 0),
    import_price      DECIMAL(12,0) NOT NULL CHECK (import_price >= 0),
    CONSTRAINT FK_ReceiptDetails_Receipts FOREIGN KEY (receipt_id) REFERENCES StockReceipts(receipt_id),
    CONSTRAINT FK_ReceiptDetails_Products FOREIGN KEY (product_id) REFERENCES Products(product_id)
);
GO

-- Lịch sử kiểm kê & điều chỉnh tồn kho thực tế
IF OBJECT_ID('dbo.StockAudits', 'U') IS NULL
CREATE TABLE dbo.StockAudits (
    audit_id        INT IDENTITY(1,1) PRIMARY KEY,
    product_id      INT NOT NULL,
    staff_id        INT NOT NULL,
    system_quantity INT NOT NULL,
    actual_quantity INT NOT NULL CONSTRAINT CK_StockAudits_Actual CHECK (actual_quantity >= 0),
    difference      INT NOT NULL,
    note            NVARCHAR(500) NULL,
    created_date    DATETIME NOT NULL CONSTRAINT DF_StockAudits_CreatedDate DEFAULT GETDATE(),
    CONSTRAINT FK_StockAudits_Products FOREIGN KEY (product_id) REFERENCES dbo.Products(product_id),
    CONSTRAINT FK_StockAudits_Staff    FOREIGN KEY (staff_id)   REFERENCES dbo.Users(user_id)
);
GO

-- Yêu cầu tư vấn cấu hình PC giữa Khách hàng và Nhân viên bán hàng / Quản trị viên
IF OBJECT_ID('dbo.ConsultationRequests', 'U') IS NULL
CREATE TABLE dbo.ConsultationRequests (
    request_id     INT IDENTITY(1,1) PRIMARY KEY,
    customer_id    INT NOT NULL,
    staff_id       INT NULL,
    purpose        NVARCHAR(100) NOT NULL,
    budget         DECIMAL(18,2) NOT NULL CONSTRAINT CK_Consultation_Budget CHECK (budget > 0),
    note           NVARCHAR(1000) NOT NULL,
    status         VARCHAR(20) NOT NULL
        CONSTRAINT DF_Consultation_Status DEFAULT 'PENDING'
        CONSTRAINT CK_Consultation_Status CHECK (status IN ('PENDING', 'ANSWERED', 'CLOSED')),
    recommendation NVARCHAR(2000) NULL,
    created_date   DATETIME NOT NULL CONSTRAINT DF_Consultation_CreatedDate DEFAULT GETDATE(),
    updated_date   DATETIME NULL,
    CONSTRAINT FK_Consultation_Customer FOREIGN KEY (customer_id) REFERENCES dbo.Users(user_id),
    CONSTRAINT FK_Consultation_Staff    FOREIGN KEY (staff_id)    REFERENCES dbo.Users(user_id)
);
GO

/* ---------- 3. Dữ liệu mẫu ---------- */

-- Vai trò (id 1 đến 5)
INSERT INTO Roles (role_name) VALUES
('ADMIN'), ('SALES'), ('WAREHOUSE'), ('TECHNICAL'), ('CUSTOMER');

-- Người dùng (id 1 đến 7). Mật khẩu gốc để thử: 123456 (chỉ dùng cho dữ liệu mẫu)
-- Cột password lưu mã băm BCrypt ($2a$, cost 12) sinh bằng com.coretech.util.PasswordUtil
INSERT INTO Users (role_id, username, [password], fullname, email, phone, is_active) VALUES
(1, 'admin',     '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Quản trị viên',     'admin@coretech.vn',     '0900000001', 1),  -- 1
(2, 'sales01',   '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Nguyễn Minh Sales', 'sales01@coretech.vn',   '0900000002', 1),  -- 2
(3, 'kho01',     '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Trần Văn Kho',      'kho01@coretech.vn',     '0900000003', 1),  -- 3
(4, 'kythuat01', '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Lê Kỹ Thuật',       'kythuat01@coretech.vn', '0900000004', 1),  -- 4
(5, 'khach01',   '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Nguyễn Văn An',     'an@gmail.com',          '0911000001', 1),  -- 5
(5, 'khach02',   '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Trần Thị Bình',     'binh@gmail.com',        '0911000002', 1),  -- 6
(5, 'khach03',   '$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Lê Văn Cường',      'cuong@gmail.com',       '0911000003', 0);  -- 7 (bị khóa)

-- Danh mục cấp 1 (id 1 đến 7)
INSERT INTO Categories (parent_id, category_name) VALUES
(NULL, N'Điện thoại'),          -- 1
(NULL, N'Laptop'),              -- 2
(NULL, N'Linh kiện máy tính'),  -- 3
(NULL, N'Chuột'),               -- 4
(NULL, N'Bàn phím'),            -- 5
(NULL, N'Camera'),              -- 6
(NULL, N'Đồng hồ');             -- 7

-- Danh mục cấp 2 (id 8 đến 12)
INSERT INTO Categories (parent_id, category_name) VALUES
(2, N'Laptop văn phòng'),       -- 8
(2, N'Laptop gaming'),          -- 9
(3, N'CPU'),                    -- 10
(3, N'RAM'),                    -- 11
(3, N'Ổ cứng SSD');             -- 12

-- Sản phẩm (id 1 đến 12). Có 1 sản phẩm ngừng bán, 1 sản phẩm hết hàng
INSERT INTO Products (category_id, product_name, specs, price, stock_quantity, is_available) VALUES
(1,  N'iPhone 15 128GB',               N'Chip A16 | RAM 6GB | 128GB | 6.1 inch',               22000000, 20, 1),  -- 1
(1,  N'Samsung Galaxy S24',            N'Snapdragon 8 Gen 3 | RAM 8GB | 256GB',               19000000, 15, 1),  -- 2
(8,  N'Dell Inspiron 15',              N'Core i5-1235U | RAM 16GB | SSD 512GB',                17500000,  8, 1),  -- 3
(9,  N'Lenovo LOQ 15IRH8',             N'Core i5 | RAM 16GB | SSD 512GB | RTX 3050',           25890000,  5, 1),  -- 4
(9,  N'MSI Katana 15',                 N'Core i7 | RAM 16GB | SSD 1TB | RTX 4060',             34900000,  0, 1),  -- 5 (hết hàng)
(10, N'CPU Intel Core i5-12400F',      N'Socket LGA1700 | 6 nhân 12 luồng',                     3500000, 30, 1),  -- 6
(11, N'RAM Kingston Fury 16GB DDR4',   N'DDR4 | 16GB | Bus 3200MHz',                             950000, 40, 1),  -- 7
(12, N'SSD Samsung 980 500GB',         N'NVMe M.2 | 500GB | PCIe 3.0',                          1200000, 25, 1),  -- 8
(4,  N'Chuột Logitech G102',           N'Optical | 8000 DPI | USB',                              400000, 50, 1),  -- 9
(5,  N'Bàn phím cơ Akko 3068',         N'Hot-swap | 68 phím | Bluetooth',                       1500000, 25, 1),  -- 10
(6,  N'Camera Imou Ranger 2MP',        N'1080P | Wifi | Xoay 360',                               650000, 18, 1),  -- 11
(7,  N'Đồng hồ thông minh Xiaomi Band 8', N'AMOLED 1.62 inch | Pin 16 ngày',                    1200000,  0, 0);  -- 12 (ngừng bán)

-- Khuyến mãi (id 1 đến 3). Mã TET2026 đã hết hạn
INSERT INTO Promotions (code, discount_type, discount_value, start_date, end_date) VALUES
('WELCOME10', 'PERCENT', 10,     '2026-01-01', '2026-12-31'),   -- 1
('GIAM500K',  'AMOUNT',  500000, '2026-11-01', '2026-12-31'),   -- 2
('TET2026',   'PERCENT', 15,     '2026-01-15', '2026-02-15');   -- 3

-- Đơn hàng (id 1 đến 6). Khách hàng là user 5 và 6, nhân viên bán hàng là user 2
INSERT INTO Orders (customer_id, staff_id, promo_id, order_channel, status, shipping_address, created_date) VALUES
(5, 2,    NULL, 'ONLINE', 'COMPLETED',        N'12 Nguyễn Huệ, Quận 1, TP.HCM', '20261005'),  -- 1
(5, 2,    1,    'ONLINE', 'COMPLETED',        N'12 Nguyễn Huệ, Quận 1, TP.HCM', '20261102'),  -- 2
(6, 2,    NULL, 'POS',    'COMPLETED',        N'Mua trực tiếp tại quầy',        '20261108'),  -- 3
(6, 2,    2,    'ONLINE', 'SHIPPING',         N'45 Lê Lợi, Quận 3, TP.HCM',     '20261125'),  -- 4
(5, NULL, NULL, 'ONLINE', 'PENDING',          N'12 Nguyễn Huệ, Quận 1, TP.HCM', '20261127'),  -- 5
(6, NULL, NULL, 'ONLINE', 'PENDING_APPROVAL', N'45 Lê Lợi, Quận 3, TP.HCM',     '20261127');  -- 6 (đơn lớn chờ Admin duyệt)

-- Đơn hàng mẫu đã hoàn thành mặc định đã thanh toán
UPDATE Orders SET payment_status = 'PAID' WHERE status = 'COMPLETED' AND payment_status = 'UNPAID';

-- Chi tiết đơn hàng (id 1 đến 10)
INSERT INTO OrderDetails (order_id, product_id, quantity, unit_price) VALUES
(1, 1,  1, 22000000),   -- 1
(1, 9,  2,   400000),   -- 2
(2, 4,  1, 25890000),   -- 3
(2, 8,  1,  1200000),   -- 4
(3, 10, 1,  1500000),   -- 5
(3, 9,  1,   400000),   -- 6
(4, 3,  1, 17500000),   -- 7
(4, 7,  2,   950000),   -- 8
(5, 6,  1,  3500000),   -- 9
(6, 5,  2, 34900000);   -- 10

-- Đánh giá sản phẩm
INSERT INTO Reviews (user_id, product_id, rating, [comment], created_date) VALUES
(5, 1,  5, N'Máy chạy mượt, giao hàng nhanh',            '20261010'),
(5, 4,  4, N'Hiệu năng tốt, hơi nóng khi chơi lâu',      '20261115'),
(6, 10, 5, N'Gõ êm, kết nối ổn định',                    '20261112');

-- Yêu cầu bảo hành / đổi trả (order_detail_id lấy từ bảng OrderDetails)
INSERT INTO WarrantyRequests (order_detail_id, user_id, tech_staff_id, request_type, issue_description, status, created_date) VALUES
(3, 5, 4,    'WARRANTY',     N'Máy tự tắt nguồn khi chơi game', 'PROCESSING', '20261120'),
(2, 5, NULL, 'RETURN_BASIC', N'Chuột bị double click',          'RECEIVED',   '20261126');

-- Nhà cung cấp (id 1 đến 3)
INSERT INTO Suppliers (supplier_name, contact_info, debt_amount) VALUES
(N'Công ty TNHH Phân phối ABC',        N'0281234567 - abc@supplier.vn',   15000000),   -- 1
(N'Công ty CP Linh kiện Hòa Phát',     N'0287654321 - hoaphat@supplier.vn',        0),   -- 2
(N'Nhà phân phối Điện thoại Minh Tâm', N'0289999888 - minhtam@supplier.vn', 42000000);  -- 3

-- Phiếu nhập kho (id 1 đến 3), nhân viên kho là user 3
INSERT INTO StockReceipts (supplier_id, warehouse_staff_id, receipt_date, status) VALUES
(1, 3, '2026-10-01', 'RECEIVED'),   -- 1
(2, 3, '2026-10-15', 'RECEIVED'),   -- 2
(3, 3, '2026-11-20', 'PENDING');    -- 3

-- Chi tiết phiếu nhập kho
INSERT INTO StockReceiptDetails (receipt_id, product_id, quantity, import_price) VALUES
(1, 6,  30,  3000000),
(1, 7,  40,   800000),
(2, 9,  50,   300000),
(2, 10, 25,  1200000),
(3, 1,  20, 19500000),
(3, 2,  15, 16500000);
GO

/* ---------- 4. Các câu truy vấn kiểm tra ---------- */

-- 4.1. Kiểm tra đăng nhập: tài khoản kèm vai trò (chỉ tài khoản đang hoạt động)
SELECT u.user_id, u.username, u.fullname, r.role_name
FROM Users u
JOIN Roles r ON u.role_id = r.role_id
WHERE u.is_active = 1
ORDER BY u.user_id;
GO

-- 4.2. Sản phẩm đang bán kèm tên danh mục
SELECT p.product_id, p.product_name, c.category_name, p.price, p.stock_quantity
FROM Products p
JOIN Categories c ON p.category_id = c.category_id
WHERE p.is_available = 1
ORDER BY p.price DESC;
GO

-- 4.3. Cây danh mục cha - con
SELECT c.category_name, ISNULL(p.category_name, N'(gốc)') AS parent_name
FROM Categories c
LEFT JOIN Categories p ON c.parent_id = p.category_id
ORDER BY c.category_id;
GO

-- 4.4. Tổng tiền từng đơn hàng kèm tên khách
SELECT o.order_id, u.fullname AS customer, o.order_channel, o.status, o.created_date,
       SUM(od.quantity * od.unit_price) AS total_amount
FROM Orders o
JOIN Users u ON o.customer_id = u.user_id
JOIN OrderDetails od ON od.order_id = o.order_id
GROUP BY o.order_id, u.fullname, o.order_channel, o.status, o.created_date
ORDER BY o.created_date DESC, o.order_id DESC;
GO

-- 4.5. Doanh thu theo danh mục (chỉ tính đơn đã hoàn tất)
SELECT c.category_name, SUM(od.quantity) AS total_quantity,
       SUM(od.quantity * od.unit_price) AS total_revenue
FROM Orders o
JOIN OrderDetails od ON od.order_id = o.order_id
JOIN Products p      ON p.product_id = od.product_id
JOIN Categories c    ON c.category_id = p.category_id
WHERE o.status = 'COMPLETED'
GROUP BY c.category_name
ORDER BY total_revenue DESC;
GO

-- 4.6. Công nợ nhà cung cấp
SELECT supplier_name, debt_amount
FROM Suppliers
ORDER BY debt_amount DESC;
GO