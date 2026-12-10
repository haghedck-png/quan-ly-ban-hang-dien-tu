<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CoreTech - Bảng điều khiển Quản trị</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css">
</head>
<body>
<div class="admin-layout">
    <jsp:include page="_sidebar.jsp">
        <jsp:param name="activeMenu" value="dashboard" />
    </jsp:include>

    <main id="main-content" class="admin-main" tabindex="-1">
        <header class="page-header">
            <div>
                <h1 class="page-title">Bảng điều khiển Quản trị</h1>
                <p class="page-subtitle">
                    Xin chào <strong><c:out value="${sessionScope.currentUser.fullname}" /></strong>
                    (<c:out value="${sessionScope.currentUser.roleName}" />). Chọn phân hệ quản trị hệ thống CoreTech bên dưới.
                </p>
            </div>
        </header>

        <section class="dashboard-grid" aria-label="Danh sách phân hệ quản trị">
            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7z"></path>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Quản lý danh mục</h2>
                    <p>Thêm, sửa, xóa và sắp xếp danh mục sản phẩm 2 cấp (danh mục gốc và danh mục con).</p>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/admin/categories" class="btn btn-primary">
                        Mở quản lý danh mục
                    </a>
                </div>
            </article>

            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M12 3l8 4.5v9L12 21l-8-4.5v-9L12 3z"></path>
                                <polyline points="12 12 20 7.5"></polyline>
                                <polyline points="12 12 12 21"></polyline>
                                <polyline points="12 12 4 7.5"></polyline>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Quản lý sản phẩm</h2>
                    <p>Thêm, sửa, lọc, phân trang, bật/tắt trạng thái bán và quản lý tồn kho sản phẩm điện tử.</p>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-primary">
                        Mở quản lý sản phẩm
                    </a>
                </div>
            </article>

            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path>
                                <circle cx="9" cy="7" r="4"></circle>
                                <path d="M22 21v-2a4 4 0 0 0-3-3.87"></path>
                                <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Quản lý người dùng</h2>
                    <p>Quản lý tài khoản nhân viên, khách hàng, phân quyền 5 vai trò và trạng thái hoạt động.</p>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-primary">
                        Mở quản lý người dùng
                    </a>
                </div>
            </article>

            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z"></path>
                                <line x1="7" y1="7" x2="7.01" y2="7"></line>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Mã giảm giá &amp; Voucher</h2>
                    <p>Tạo, chỉnh sửa, lọc hiệu lực mã khuyến mãi (% hoặc VNĐ) áp dụng trực tiếp lúc khách đặt hàng.</p>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/admin/promotions" class="btn btn-primary">
                        Mở quản lý voucher
                    </a>
                </div>
            </article>

            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                <polyline points="14 2 14 8 20 8"></polyline>
                                <line x1="16" y1="13" x2="8" y2="13"></line>
                                <line x1="16" y1="17" x2="8" y2="17"></line>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Quản lý đơn hàng</h2>
                    <p>Xử lý đơn hàng toàn hệ thống, phê duyệt đơn hàng lớn (&ge; 50 triệu) và hủy đơn hoàn kho.</p>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/staff/sales/orders" class="btn btn-primary">
                        Mở quản lý đơn hàng
                    </a>
                </div>
            </article>

            <article class="module-card">
                <div>
                    <div class="module-card-head">
                        <span class="module-icon" aria-hidden="true">
                            <svg class="ui-icon" viewBox="0 0 24 24">
                                <path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"></path>
                                <path d="m3.3 7 8.7 5 8.7-5"></path>
                                <path d="M12 22V12"></path>
                            </svg>
                        </span>
                        <span class="mode-badge">Sẵn sàng</span>
                    </div>
                    <h2>Quản lý kho</h2>
                    <p>Cảnh báo hết/sắp hết hàng, nhập kho ghi phiếu (StockReceipts) và điều chỉnh tồn kho an toàn.</p>
                </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/warehouse" class="btn btn-primary">
                            Mở quản lý kho
                        </a>
                    </div>
                </article>

                <article class="module-card">
                    <div>
                        <div class="module-card-head">
                            <span class="module-icon" aria-hidden="true">
                                <svg class="ui-icon" viewBox="0 0 24 24">
                                    <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"></path>
                                </svg>
                            </span>
                            <span class="mode-badge">Sẵn sàng</span>
                        </div>
                        <h2>Bảo hành &amp; Đổi trả</h2>
                        <p>Tiếp nhận, kiểm tra kỹ thuật và cập nhật tiến độ xử lý yêu cầu bảo hành, đổi trả từ khách hàng.</p>
                    </div>
                    <div>
                        <a href="${pageContext.request.contextPath}/staff/technical" class="btn btn-primary">
                            Mở bảo hành &amp; đổi trả
                        </a>
                    </div>
                </article>
            </section>
    </main>
</div>
</body>
</html>
