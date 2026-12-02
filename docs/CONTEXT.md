Dự án: CoreTech - website quản lý bán hàng điện tử (Dự án Java 1, FPT Polytechnic).
Công nghệ: Java Servlet/JSP/JSTL, JDBC, SQL Server, Maven, Tomcat 10 (jakarta.servlet), mô hình MVC.
CSDL: database/QLBHDTnew.sql, database tên QLBHDTnew, 12 bảng: Roles, Users, Categories, Products, Promotions, Orders, OrderDetails, Reviews, WarrantyRequests, Suppliers, StockReceipts, StockReceiptDetails. Không đổi tên bảng/cột nếu chưa hỏi mình.
Vai trò (5): ADMIN, SALES, WAREHOUSE, TECHNICAL, CUSTOMER. Đã BỎ vai trò kế toán (ACCOUNTANT) theo yêu cầu của thầy, KHÔNG viết code, trang hay chức năng cho kế toán (đối soát thanh toán, quản lý hóa đơn, báo cáo của kế toán). Báo cáo doanh thu do Admin xem.
Nhân viên: Sales (đơn online, POS, đổi trả cơ bản), Warehouse (nhập kho, tồn kho), Technical (bảo hành/sửa chữa).
Chấm điểm: Y1 đăng nhập/đăng xuất; Y2 phân quyền >= 2 role; Y3 CRUD >= 3 thực thể; Y4 validate client + server. Nộp: mã nguồn, script CSDL, zip Publish, tài liệu cài đặt.
Ưu tiên làm trước: Y1 đến Y4 với Admin và Khách hàng, sau đó mới đến Sales, Warehouse, Technical.
Giao diện: nền navy #0F172A, xanh ngọc #10B981, font hệ thống. HTML mẫu nằm ở thư mục khachhang và Nhanvien.
Quy ước: package com.coretech.{entity,dao,controller,filter,util}; dùng PreparedStatement; mật khẩu băm; comment tiếng Việt ngắn.