package com.coretech.controller.admin;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.RollbackException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho AdminProductServlet (list/filter/pagination, edit, create, update, toggle, delete, ràng buộc FK và lỗi JPA)
class AdminProductServletTest {

    @Test
    void doGet_macDinhVaKepTrangKhiVuotTotalPages() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.totalCount = 12L;

        // Yêu cầu page=99 khi chỉ có 2 trang (12/10) -> kẹp về page=2
        ServletHarness h = new ServletHarness("/QLBHDT", Map.of(
                "keyword", "  iphone ", "categoryId", "1", "status", "available", "page", "99"));
        new AdminProductServlet(pDao, cDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/products.jsp", h.forwardedTo.get());
        assertEquals("create", h.reqAttrs.get("formMode"));
        assertEquals(true, h.reqAttrs.get("formIsAvailable"));
        assertEquals("iphone", h.reqAttrs.get("filterKeyword"));
        assertEquals("1", h.reqAttrs.get("filterCategoryId"));
        assertEquals("available", h.reqAttrs.get("filterStatus"));
        assertEquals(12L, h.reqAttrs.get("totalItems"));
        assertEquals(2, h.reqAttrs.get("totalPages"));
        assertEquals(2, h.reqAttrs.get("currentPage"));
        assertEquals(2, pDao.lastRequestedPage);
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doGet_actionEdit_hopLeVaKhongTonTai() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.byId.put(1, new Product(1, 1, "iPhone 15 128GB", "Chip A16", new BigDecimal("22000000"), 20, true));

        ServletHarness hValid = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "1"));
        new AdminProductServlet(pDao, cDao).doGet(hValid.request, hValid.response);
        assertEquals("edit", hValid.reqAttrs.get("formMode"));
        assertEquals(1, hValid.reqAttrs.get("formProductId"));
        assertEquals("1", hValid.reqAttrs.get("formCategoryId"));
        assertEquals("iPhone 15 128GB", hValid.reqAttrs.get("formProductName"));
        assertEquals("Chip A16", hValid.reqAttrs.get("formSpecs"));
        assertEquals("22000000", hValid.reqAttrs.get("formPrice"));
        assertEquals("20", hValid.reqAttrs.get("formStockQuantity"));
        assertEquals(true, hValid.reqAttrs.get("formIsAvailable"));
        assertNull(hValid.reqAttrs.get("error"));

        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "999"));
        new AdminProductServlet(pDao, cDao).doGet(hMissing.request, hMissing.response);
        assertEquals("create", hMissing.reqAttrs.get("formMode"));
        assertEquals("Không tìm thấy sản phẩm cần sửa.", hMissing.reqAttrs.get("error"));

        ServletHarness hBadId = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "abc"));
        new AdminProductServlet(pDao, cDao).doGet(hBadId.request, hBadId.response);
        assertEquals("Không tìm thấy sản phẩm cần sửa.", hBadId.reqAttrs.get("error"));
    }

    @Test
    void doPost_create_validateCacNhanhBienVaGiuLaiDuLieuForm() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(1, new Category(1, null, "Điện thoại"));

        // Tên quá ngắn
        Map<String, String> pShort = validCreateParams();
        pShort.put("product_name", "A");
        ServletHarness hShort = new ServletHarness("/QLBHDT", pShort);
        new AdminProductServlet(pDao, cDao).doPost(hShort.request, hShort.response);
        assertEquals("Tên sản phẩm phải từ 2 đến 200 ký tự.", hShort.reqAttrs.get("error"));
        assertEquals("A", hShort.reqAttrs.get("formProductName"));
        assertNull(pDao.insertedProduct);

        // Tên quá dài (> 200 ký tự)
        Map<String, String> pLong = validCreateParams();
        pLong.put("product_name", "P".repeat(201));
        ServletHarness hLong = new ServletHarness("/QLBHDT", pLong);
        new AdminProductServlet(pDao, cDao).doPost(hLong.request, hLong.response);
        assertEquals("Tên sản phẩm phải từ 2 đến 200 ký tự.", hLong.reqAttrs.get("error"));

        // Danh mục không tồn tại
        Map<String, String> pBadCat = validCreateParams();
        pBadCat.put("category_id", "999");
        ServletHarness hBadCat = new ServletHarness("/QLBHDT", pBadCat);
        new AdminProductServlet(pDao, cDao).doPost(hBadCat.request, hBadCat.response);
        assertEquals("Danh mục sản phẩm không tồn tại.", hBadCat.reqAttrs.get("error"));

        // Trùng tên sản phẩm
        pDao.duplicateName = true;
        ServletHarness hDup = new ServletHarness("/QLBHDT", validCreateParams());
        new AdminProductServlet(pDao, cDao).doPost(hDup.request, hDup.response);
        assertEquals("Tên sản phẩm đã tồn tại, vui lòng chọn tên khác.", hDup.reqAttrs.get("error"));
        pDao.duplicateName = false;

        // Specs > 500 ký tự
        Map<String, String> pSpecs = validCreateParams();
        pSpecs.put("specs", "S".repeat(501));
        ServletHarness hSpecs = new ServletHarness("/QLBHDT", pSpecs);
        new AdminProductServlet(pDao, cDao).doPost(hSpecs.request, hSpecs.response);
        assertEquals("Thông số kỹ thuật tối đa 500 ký tự.", hSpecs.reqAttrs.get("error"));

        // Giá âm, thập phân, quá 12 chữ số
        for (String badPrice : List.of("-1000", "15000.5", "1000000000000", "abc")) {
            Map<String, String> pPrice = validCreateParams();
            pPrice.put("price", badPrice);
            ServletHarness hPrice = new ServletHarness("/QLBHDT", pPrice);
            new AdminProductServlet(pDao, cDao).doPost(hPrice.request, hPrice.response);
            assertEquals("Giá bán phải là số hợp lệ lớn hơn hoặc bằng 0.", hPrice.reqAttrs.get("error"));
            assertEquals(badPrice, hPrice.reqAttrs.get("formPrice"));
        }

        // Tồn kho âm hoặc sai định dạng
        for (String badStock : List.of("-1", "abc", "5.5")) {
            Map<String, String> pStock = validCreateParams();
            pStock.put("stock_quantity", badStock);
            ServletHarness hStock = new ServletHarness("/QLBHDT", pStock);
            new AdminProductServlet(pDao, cDao).doPost(hStock.request, hStock.response);
            assertEquals("Số lượng tồn kho phải là số nguyên lớn hơn hoặc bằng 0.", hStock.reqAttrs.get("error"));
            assertEquals(badStock, hStock.reqAttrs.get("formStockQuantity"));
        }

        assertNull(pDao.insertedProduct);
    }

    @Test
    void doPost_create_hopLe_themMoiVaRedirectPRG() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(1, new Category(1, null, "Điện thoại"));

        Map<String, String> params = validCreateParams();
        params.put("product_name", "  iPhone 16 Pro  ");
        params.put("specs", "  ");
        ServletHarness h = new ServletHarness("/QLBHDT", params);

        new AdminProductServlet(pDao, cDao).doPost(h.request, h.response);

        assertEquals("/QLBHDT/admin/products?message=created", h.redirectedTo.get());
        assertNotNull(pDao.insertedProduct);
        assertEquals("iPhone 16 Pro", pDao.insertedProduct.getProductName());
        assertNull(pDao.insertedProduct.getSpecs());
        assertEquals(0, new BigDecimal("25000000").compareTo(pDao.insertedProduct.getPrice()));
        assertEquals(15, pDao.insertedProduct.getStockQuantity());
        assertTrue(pDao.insertedProduct.isAvailable());
    }

    @Test
    void doPost_update_khongTonTaiTrungTenVaHopLe() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(9, new Category(9, 2, "Laptop gaming"));
        pDao.byId.put(20, new Product(20, 1, "SP cũ", "Cũ", new BigDecimal("1000000"), 5, true));

        // ID không tồn tại
        Map<String, String> pMissing = validCreateParams();
        pMissing.put("action", "update");
        pMissing.put("product_id", "999");
        ServletHarness hMissing = new ServletHarness("/QLBHDT", pMissing);
        new AdminProductServlet(pDao, cDao).doPost(hMissing.request, hMissing.response);
        assertEquals("Sản phẩm không tồn tại.", hMissing.reqAttrs.get("error"));
        assertNull(pDao.updatedProduct);

        // Trùng tên loại trừ chính nó
        pDao.duplicateName = true;
        Map<String, String> pDup = validCreateParams();
        pDup.put("action", "update");
        pDup.put("product_id", "20");
        pDup.put("category_id", "9");
        ServletHarness hDup = new ServletHarness("/QLBHDT", pDup);
        new AdminProductServlet(pDao, cDao).doPost(hDup.request, hDup.response);
        assertEquals("Tên sản phẩm đã tồn tại, vui lòng chọn tên khác.", hDup.reqAttrs.get("error"));
        assertEquals("edit", hDup.reqAttrs.get("formMode"));
        assertEquals(Integer.valueOf(20), pDao.lastExcludeId);
        pDao.duplicateName = false;

        // Hợp lệ
        Map<String, String> pOk = validCreateParams();
        pOk.put("action", "update");
        pOk.put("product_id", "20");
        pOk.put("category_id", "9");
        pOk.put("product_name", "Laptop Gaming Mới");
        pOk.put("price", "31500000");
        pOk.put("stock_quantity", "7");
        pOk.remove("is_available");
        ServletHarness hOk = new ServletHarness("/QLBHDT", pOk);
        new AdminProductServlet(pDao, cDao).doPost(hOk.request, hOk.response);

        assertEquals("/QLBHDT/admin/products?message=updated", hOk.redirectedTo.get());
        assertNotNull(pDao.updatedProduct);
        assertEquals(20, pDao.updatedProduct.getProductId());
        assertEquals(9, pDao.updatedProduct.getCategoryId());
        assertEquals("Laptop Gaming Mới", pDao.updatedProduct.getProductName());
        assertFalse(pDao.updatedProduct.isAvailable());
    }

    @Test
    void doPost_toggle_daoTrangThaiVaKhongTonTai() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.byId.put(11, new Product(11, 6, "Camera", null, new BigDecimal("650000"), 18, true));

        ServletHarness hOk = new ServletHarness("/QLBHDT", Map.of("action", "toggle", "product_id", "11"));
        new AdminProductServlet(pDao, cDao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/admin/products?message=toggled", hOk.redirectedTo.get());
        assertEquals(11, pDao.toggledId);
        assertEquals(false, pDao.toggledAvailability);

        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of("action", "toggle", "product_id", "999"));
        new AdminProductServlet(pDao, cDao).doPost(hMissing.request, hMissing.response);
        assertEquals("Không tìm thấy sản phẩm cần cập nhật trạng thái.", hMissing.reqAttrs.get("error"));
    }

    @Test
    void doPost_delete_chanKhiDinhFK3BangVaXoaThanhCongKhiKhongRangBuoc() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.byId.put(1, new Product(1, 1, "iPhone 15 128GB", null, new BigDecimal("22000000"), 20, true));
        pDao.orderDetailCounts.put(1, 1);
        pDao.reviewCounts.put(1, 2);
        pDao.stockReceiptDetailCounts.put(1, 3);

        // Chặn xóa khi có tham chiếu ở cả 3 bảng FK
        ServletHarness hBlocked = new ServletHarness("/QLBHDT", Map.of("action", "delete", "product_id", "1"));
        new AdminProductServlet(pDao, cDao).doPost(hBlocked.request, hBlocked.response);
        String msg = String.valueOf(hBlocked.reqAttrs.get("error"));
        assertTrue(msg.contains("1 chi tiết đơn hàng"));
        assertTrue(msg.contains("2 đánh giá"));
        assertTrue(msg.contains("3 chi tiết phiếu nhập kho"));
        assertTrue(msg.contains("Ngừng bán"));
        assertNull(pDao.deletedId);

        // Không tồn tại
        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of("action", "delete", "product_id", "999"));
        new AdminProductServlet(pDao, cDao).doPost(hMissing.request, hMissing.response);
        assertEquals("Không tìm thấy sản phẩm cần xóa.", hMissing.reqAttrs.get("error"));

        // Không có ràng buộc FK -> xóa cứng thành công
        pDao.byId.put(30, new Product(30, 1, "SP tạm", null, new BigDecimal("500000"), 1, true));
        ServletHarness hOk = new ServletHarness("/QLBHDT", Map.of("action", "delete", "product_id", "30"));
        new AdminProductServlet(pDao, cDao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/admin/products?message=deleted", hOk.redirectedTo.get());
        assertEquals(30, pDao.deletedId);
    }

    @Test
    void doPost_actionKhongHopLe_vaLoiJPASql547Sql2627_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(1, new Category(1, null, "Điện thoại"));
        pDao.byId.put(30, new Product(30, 1, "SP tạm", null, new BigDecimal("500000"), 1, true));

        // Action không hợp lệ
        ServletHarness hBad = new ServletHarness("/QLBHDT", Map.of("action", "unknown"));
        new AdminProductServlet(pDao, cDao).doPost(hBad.request, hBad.response);
        assertEquals("Thao tác không hợp lệ.", hBad.reqAttrs.get("error"));

        // Create ném lỗi SQL Server 2627 (trùng khóa)
        SQLException dupSql = new SQLException("Violation of UNIQUE KEY", "23000", 2627);
        pDao.throwOnWrite = new RollbackException("Commit failed", new PersistenceException("Unique", dupSql));
        ServletHarness hDupSql = new ServletHarness("/QLBHDT", validCreateParams());
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doPost(hDupSql.request, hDupSql.response));
        assertEquals("Tên sản phẩm đã tồn tại, vui lòng chọn tên khác.", hDupSql.reqAttrs.get("error"));

        // Delete ném lỗi SQL Server 547 (khóa ngoại race condition)
        SQLException fkSql = new SQLException("The DELETE statement conflicted with the REFERENCE constraint", "23000", 547);
        pDao.throwOnWrite = new RollbackException("Commit failed", new PersistenceException("FK", fkSql));
        ServletHarness hFkSql = new ServletHarness("/QLBHDT", Map.of("action", "delete", "product_id", "30"));
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doPost(hFkSql.request, hFkSql.response));
        String fkMsg = String.valueOf(hFkSql.reqAttrs.get("error"));
        assertTrue(fkMsg.contains("Không thể xóa sản phẩm"));
        assertTrue(fkMsg.contains("Ngừng bán"));

        // Update ném PersistenceException chung
        pDao.throwOnWrite = new PersistenceException("Simulated DB failure");
        Map<String, String> pUpd = validCreateParams();
        pUpd.put("action", "update");
        pUpd.put("product_id", "30");
        ServletHarness hUpdErr = new ServletHarness("/QLBHDT", pUpd);
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doPost(hUpdErr.request, hUpdErr.response));
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hUpdErr.reqAttrs.get("error"));

        // doGet ném PersistenceException khi đọc DB
        pDao.throwOnRead = new PersistenceException("Simulated DB down");
        ServletHarness hGetErr = new ServletHarness("/QLBHDT", Map.of());
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doGet(hGetErr.request, hGetErr.response));
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hGetErr.reqAttrs.get("error"));
    }

    @Test
    void doGet_totalItemsBang0VaPageLon_khongGoiFindFilteredVaDatTrang1() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        // byId rỗng, totalCount == 0 -> countFiltered trả về 0
        ServletHarness h = new ServletHarness("/QLBHDT", Map.of(
                "keyword", "khong_ton_tai", "page", "2147483647"));

        new AdminProductServlet(pDao, cDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/products.jsp", h.forwardedTo.get());
        assertFalse(pDao.findFilteredCalled, "Khi totalItems == 0 không được gọi findFiltered");
        assertEquals(0L, h.reqAttrs.get("totalItems"));
        assertEquals(0, h.reqAttrs.get("totalPages"));
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertEquals(List.of(), h.reqAttrs.get("products"));
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doPost_create_giaKyHieuKhoaHocHoacDauCong_biTuChoi() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(1, new Category(1, null, "Điện thoại"));

        for (String invalidPrice : List.of("1e5", "+1000", "0e1000000")) {
            Map<String, String> params = validCreateParams();
            params.put("price", invalidPrice);
            ServletHarness h = new ServletHarness("/QLBHDT", params);

            new AdminProductServlet(pDao, cDao).doPost(h.request, h.response);

            assertEquals("/WEB-INF/views/admin/products.jsp", h.forwardedTo.get());
            assertEquals("Giá bán phải là số hợp lệ lớn hơn hoặc bằng 0.", h.reqAttrs.get("error"));
            assertEquals(invalidPrice, h.reqAttrs.get("formPrice"));
        }
        assertNull(pDao.insertedProduct);
    }

    @Test
    void doPost_toggleVaDelete_nemPersistenceExceptionChung_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.byId.put(30, new Product(30, 1, "SP tạm", null, new BigDecimal("500000"), 1, true));
        pDao.throwOnWrite = new PersistenceException("Simulated DB timeout");

        // Toggle gặp PersistenceException chung
        ServletHarness hToggle = new ServletHarness("/QLBHDT", Map.of("action", "toggle", "product_id", "30"));
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doPost(hToggle.request, hToggle.response));
        assertEquals("/WEB-INF/views/admin/products.jsp", hToggle.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hToggle.reqAttrs.get("error"));

        // Delete gặp PersistenceException chung (không phải mã 547)
        ServletHarness hDelete = new ServletHarness("/QLBHDT", Map.of("action", "delete", "product_id", "30"));
        assertDoesNotThrow(() -> new AdminProductServlet(pDao, cDao).doPost(hDelete.request, hDelete.response));
        assertEquals("/WEB-INF/views/admin/products.jsp", hDelete.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hDelete.reqAttrs.get("error"));
    }

    @Test
    void validateImageUrl_hopLeDeTrongChanSchemeNguyHiemVaChanQua500KyTu() throws Exception {
        // 1. Kiểm tra trực tiếp hàm validateImageUrl & normalizeImageUrl
        assertNull(AdminProductServlet.validateImageUrl(null));
        assertNull(AdminProductServlet.validateImageUrl(""));
        assertNull(AdminProductServlet.validateImageUrl("   "));
        assertNull(AdminProductServlet.normalizeImageUrl("   "));
        assertEquals("https://cdn.coretech.vn/img/iphone15.jpg",
                AdminProductServlet.normalizeImageUrl("  https://cdn.coretech.vn/img/iphone15.jpg  "));

        assertNull(AdminProductServlet.validateImageUrl("https://cdn.coretech.vn/img/p1.png"));
        assertNull(AdminProductServlet.validateImageUrl("http://cdn.coretech.vn/img/p1.jpg"));
        assertNull(AdminProductServlet.validateImageUrl("/assets/images/products/default-product.svg"));

        // Chặn các scheme nguy hiểm & path traversal
        for (String badUrl : List.of(
                "javascript:alert(1)",
                "JAVASCRIPT:alert(1)",
                "data:text/html,<script>alert(1)</script>",
                "data:image/svg+xml;base64,PHN2Zz4=",
                "vbscript:msgbox(1)",
                "//evil.example/xss.png",
                "/assets/images/../secret.png",
                "https://")) {
            assertEquals(AdminProductServlet.IMAGE_URL_INVALID_MESSAGE,
                    AdminProductServlet.validateImageUrl(badUrl),
                    "Phải chặn URL nguy hiểm/không hợp lệ: " + badUrl);
        }

        // Chặn chuỗi dài > 500 ký tự (chấp nhận đúng 500 ký tự)
        String exact500 = "https://cdn.example.com/" + "a".repeat(500 - "https://cdn.example.com/".length());
        assertEquals(500, exact500.length());
        assertNull(AdminProductServlet.validateImageUrl(exact500));

        String over500 = exact500 + "b";
        assertEquals(501, over500.length());
        assertEquals(AdminProductServlet.IMAGE_URL_TOO_LONG_MESSAGE,
                AdminProductServlet.validateImageUrl(over500));

        // 2. Kiểm tra qua doPost (create & update): hợp lệ, để trống thành null, và PRG redirect khi không hợp lệ
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        cDao.byId.put(1, new Category(1, null, "Điện thoại"));
        Product existing = new Product(20, 1, "iPhone 15", "Chip A16", new BigDecimal("22000000"), 10, true);
        existing.setImageUrl("https://cdn.coretech.vn/old.png");
        pDao.byId.put(20, existing);

        // doGet edit nạp sẵn formImageUrl
        ServletHarness hEdit = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "20"));
        new AdminProductServlet(pDao, cDao).doGet(hEdit.request, hEdit.response);
        assertEquals("https://cdn.coretech.vn/old.png", hEdit.reqAttrs.get("formImageUrl"));

        // Create với link https:// hợp lệ (có khoảng trắng hai đầu)
        Map<String, String> pValidHttps = validCreateParams();
        pValidHttps.put("imageUrl", "  https://cdn.coretech.vn/products/p1.webp  ");
        ServletHarness hValid = new ServletHarness("/QLBHDT", pValidHttps);
        new AdminProductServlet(pDao, cDao).doPost(hValid.request, hValid.response);
        assertEquals("/QLBHDT/admin/products?message=created", hValid.redirectedTo.get());
        assertNotNull(pDao.insertedProduct);
        assertEquals("https://cdn.coretech.vn/products/p1.webp", pDao.insertedProduct.getImageUrl());

        // Create để trống imageUrl -> lưu null
        pDao.insertedProduct = null;
        Map<String, String> pEmptyImg = validCreateParams();
        pEmptyImg.put("imageUrl", "    ");
        ServletHarness hEmpty = new ServletHarness("/QLBHDT", pEmptyImg);
        new AdminProductServlet(pDao, cDao).doPost(hEmpty.request, hEmpty.response);
        assertEquals("/QLBHDT/admin/products?message=created", hEmpty.redirectedTo.get());
        assertNotNull(pDao.insertedProduct);
        assertNull(pDao.insertedProduct.getImageUrl());

        // Create với javascript:alert(1) -> bị chặn, PRG redirect + flash error tiếng Việt
        pDao.insertedProduct = null;
        Map<String, String> pJs = validCreateParams();
        pJs.put("imageUrl", "javascript:alert(1)");
        ServletHarness hJs = new ServletHarness("/QLBHDT", pJs);
        new AdminProductServlet(pDao, cDao).doPost(hJs.request, hJs.response);
        assertEquals("/QLBHDT/admin/products?error=invalid_image_url", hJs.redirectedTo.get());
        assertEquals(AdminProductServlet.IMAGE_URL_INVALID_MESSAGE,
                hJs.sessionAttrs.get(AdminProductServlet.SESSION_FLASH_ERROR_KEY));
        assertNull(pDao.insertedProduct);

        // Update với data:text/html,... -> bị chặn, PRG redirect về đúng trang edit + flash error
        Map<String, String> pData = validCreateParams();
        pData.put("action", "update");
        pData.put("product_id", "20");
        pData.put("imageUrl", "data:text/html,<script>alert(1)</script>");
        ServletHarness hData = new ServletHarness("/QLBHDT", pData);
        new AdminProductServlet(pDao, cDao).doPost(hData.request, hData.response);
        assertEquals("/QLBHDT/admin/products?action=edit&id=20&error=invalid_image_url", hData.redirectedTo.get());
        assertEquals(AdminProductServlet.IMAGE_URL_INVALID_MESSAGE,
                hData.sessionAttrs.get(AdminProductServlet.SESSION_FLASH_ERROR_KEY));
        assertNull(pDao.updatedProduct);

        // Update với URL > 500 ký tự -> bị chặn, PRG redirect + thông báo quá dài
        Map<String, String> pOver = validCreateParams();
        pOver.put("action", "update");
        pOver.put("product_id", "20");
        pOver.put("imageUrl", over500);
        ServletHarness hOver = new ServletHarness("/QLBHDT", pOver);
        new AdminProductServlet(pDao, cDao).doPost(hOver.request, hOver.response);
        assertEquals("/QLBHDT/admin/products?action=edit&id=20&error=invalid_image_url", hOver.redirectedTo.get());
        assertEquals(AdminProductServlet.IMAGE_URL_TOO_LONG_MESSAGE,
                hOver.sessionAttrs.get(AdminProductServlet.SESSION_FLASH_ERROR_KEY));
        assertNull(pDao.updatedProduct);

        // doGet sau redirect tiêu thụ flash error từ session và xóa khỏi session
        ServletHarness hAfterPrg = new ServletHarness("/QLBHDT", Map.of("error", "invalid_image_url"));
        hAfterPrg.sessionAttrs.put(AdminProductServlet.SESSION_FLASH_ERROR_KEY,
                AdminProductServlet.IMAGE_URL_TOO_LONG_MESSAGE);
        new AdminProductServlet(pDao, cDao).doGet(hAfterPrg.request, hAfterPrg.response);
        assertEquals(AdminProductServlet.IMAGE_URL_TOO_LONG_MESSAGE, hAfterPrg.reqAttrs.get("error"));
        assertNull(hAfterPrg.sessionAttrs.get(AdminProductServlet.SESSION_FLASH_ERROR_KEY));
    }

    private Map<String, String> validCreateParams() {
        Map<String, String> params = new HashMap<>();
        params.put("action", "create");
        params.put("category_id", "1");
        params.put("product_name", "Sản phẩm test");
        params.put("specs", "RAM 16GB | SSD 512GB");
        params.put("price", "25000000");
        params.put("stock_quantity", "15");
        params.put("is_available", "true");
        return params;
    }

    private static class StubProductDAO extends ProductDAO {
        final Map<Integer, Product> byId = new HashMap<>();
        final Map<Integer, Integer> orderDetailCounts = new HashMap<>();
        final Map<Integer, Integer> reviewCounts = new HashMap<>();
        final Map<Integer, Integer> stockReceiptDetailCounts = new HashMap<>();
        long totalCount;
        int lastRequestedPage;
        boolean findFilteredCalled;
        boolean duplicateName;
        Integer lastExcludeId;
        Product insertedProduct;
        Product updatedProduct;
        Integer toggledId;
        Boolean toggledAvailability;
        Integer deletedId;
        RuntimeException throwOnWrite;
        RuntimeException throwOnRead;

        @Override
        public List<Product> findFiltered(String keyword, Integer categoryId, String status, int page, int pageSize) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            this.findFilteredCalled = true;
            this.lastRequestedPage = page;
            return new ArrayList<>(byId.values());
        }

        @Override
        public long countFiltered(String keyword, Integer categoryId, String status) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return totalCount > 0 ? totalCount : byId.size();
        }

        @Override
        public Product findById(int productId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(productId);
        }

        @Override
        public boolean existsByName(String productName, Integer excludeProductId) {
            this.lastExcludeId = excludeProductId;
            return duplicateName;
        }

        @Override
        public int countOrderDetails(int productId) {
            return orderDetailCounts.getOrDefault(productId, 0);
        }

        @Override
        public int countReviews(int productId) {
            return reviewCounts.getOrDefault(productId, 0);
        }

        @Override
        public int countStockReceiptDetails(int productId) {
            return stockReceiptDetailCounts.getOrDefault(productId, 0);
        }

        @Override
        public int insert(Product product) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.insertedProduct = product;
            return 100;
        }

        @Override
        public boolean update(Product product) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.updatedProduct = product;
            return true;
        }

        @Override
        public boolean updateAvailability(int productId, boolean isAvailable) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.toggledId = productId;
            this.toggledAvailability = isAvailable;
            return true;
        }

        @Override
        public boolean delete(int productId) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.deletedId = productId;
            return true;
        }
    }

    private static class StubCategoryDAO extends CategoryDAO {
        final Map<Integer, Category> byId = new HashMap<>();

        @Override
        public List<Category> findAll() {
            return new ArrayList<>(byId.values());
        }

        @Override
        public Category findById(int categoryId) {
            return byId.get(categoryId);
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final Map<String, Object> sessionAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final HttpSession session;
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(String contextPath, Map<String, String> params) {
            this.session = (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getAttribute":
                                return sessionAttrs.get(args[0]);
                            case "setAttribute":
                                sessionAttrs.put((String) args[0], args[1]);
                                return null;
                            case "removeAttribute":
                                sessionAttrs.remove(args[0]);
                                return null;
                            default:
                                return null;
                        }
                    });

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getContextPath":
                                return contextPath;
                            case "getParameter":
                                return params.get(args[0]);
                            case "setAttribute":
                                reqAttrs.put((String) args[0], args[1]);
                                return null;
                            case "getAttribute":
                                return reqAttrs.get(args[0]);
                            case "getSession":
                                return session;
                            case "getRequestDispatcher":
                                String target = (String) args[0];
                                return Proxy.newProxyInstance(
                                        RequestDispatcher.class.getClassLoader(),
                                        new Class<?>[]{RequestDispatcher.class},
                                        (dp, dm, da) -> {
                                            if ("forward".equals(dm.getName())) {
                                                forwardedTo.set(target);
                                            }
                                            return null;
                                        });
                            default:
                                return null;
                        }
                    });

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        if ("sendRedirect".equals(method.getName())) {
                            redirectedTo.set((String) args[0]);
                        }
                        return null;
                    });
        }
    }
}
