package com.coretech.controller.admin;

import com.coretech.dao.CategoryDAO;
import com.coretech.entity.Category;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.RollbackException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho AdminCategoryServlet (list, edit, create, update, delete, ràng buộc và xử lý lỗi JPA)
class AdminCategoryServletTest {

    @Test
    void doGet_macDinh_napDanhSachVaForwardVeTrangCategories() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        ServletHarness h = new ServletHarness("/QLBHDT", Map.of());

        new AdminCategoryServlet(dao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/categories.jsp", h.forwardedTo.get());
        assertEquals("create", h.reqAttrs.get("formMode"));
        assertNotNull(h.reqAttrs.get("categories"));
        assertNotNull(h.reqAttrs.get("rootCategories"));
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doGet_actionEdit_hopLeVaKhongTonTai() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(2, new Category(2, null, "Laptop", null, 2, 0));

        // Hợp lệ (có danh mục con)
        ServletHarness hValid = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "2"));
        new AdminCategoryServlet(dao).doGet(hValid.request, hValid.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hValid.forwardedTo.get());
        assertEquals("edit", hValid.reqAttrs.get("formMode"));
        assertEquals(2, hValid.reqAttrs.get("formCategoryId"));
        assertEquals("Laptop", hValid.reqAttrs.get("formCategoryName"));
        assertEquals("", hValid.reqAttrs.get("formParentId"));
        assertEquals(true, hValid.reqAttrs.get("formHasChildren"));
        assertNull(hValid.reqAttrs.get("error"));

        // Không tồn tại
        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "999"));
        new AdminCategoryServlet(dao).doGet(hMissing.request, hMissing.response);
        assertEquals("create", hMissing.reqAttrs.get("formMode"));
        assertEquals("Không tìm thấy danh mục cần sửa.", hMissing.reqAttrs.get("error"));

        // Sai định dạng ID
        ServletHarness hBadId = new ServletHarness("/QLBHDT", Map.of("action", "edit", "id", "abc"));
        new AdminCategoryServlet(dao).doGet(hBadId.request, hBadId.response);
        assertEquals("Không tìm thấy danh mục cần sửa.", hBadId.reqAttrs.get("error"));
    }

    @Test
    void doPost_create_validateDoDaiTrungTenVaDanhMucCha() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();

        // Tên quá ngắn
        ServletHarness hShort = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", "A", "parent_id", "2"));
        new AdminCategoryServlet(dao).doPost(hShort.request, hShort.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hShort.forwardedTo.get());
        assertEquals("Tên danh mục phải từ 2 đến 100 ký tự.", hShort.reqAttrs.get("error"));
        assertEquals("create", hShort.reqAttrs.get("formMode"));
        assertEquals("A", hShort.reqAttrs.get("formCategoryName"));
        assertEquals("2", hShort.reqAttrs.get("formParentId"));
        assertNull(dao.insertedCategory);

        // Trùng tên
        dao.duplicateName = true;
        ServletHarness hDup = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", "laptop", "parent_id", ""));
        new AdminCategoryServlet(dao).doPost(hDup.request, hDup.response);
        assertEquals("Tên danh mục đã tồn tại, vui lòng chọn tên khác.", hDup.reqAttrs.get("error"));
        assertEquals("laptop", hDup.reqAttrs.get("formCategoryName"));
        assertNull(dao.insertedCategory);

        // Danh mục cha không phải danh mục gốc
        dao.duplicateName = false;
        dao.rootIds.clear();
        ServletHarness hBadParent = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", "Tai nghe mới", "parent_id", "8"));
        new AdminCategoryServlet(dao).doPost(hBadParent.request, hBadParent.response);
        assertEquals("Danh mục cha không hợp lệ (chỉ được chọn danh mục gốc).", hBadParent.reqAttrs.get("error"));
        assertEquals("8", hBadParent.reqAttrs.get("formParentId"));
        assertNull(dao.insertedCategory);
    }

    @Test
    void doPost_create_hopLe_themMoiVaRedirectPRG() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.rootIds.add(2);

        ServletHarness h = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", "  Laptop AI  ", "parent_id", "2"));
        new AdminCategoryServlet(dao).doPost(h.request, h.response);

        assertEquals("/QLBHDT/admin/categories?message=created", h.redirectedTo.get());
        assertNotNull(dao.insertedCategory);
        assertEquals("Laptop AI", dao.insertedCategory.getCategoryName());
        assertEquals(2, dao.insertedCategory.getParentId());
    }

    @Test
    void doPost_update_chanTuLamChaVaChanKhiDangCoDanhMucCon() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(2, new Category(2, null, "Laptop", null, 2, 0));
        dao.rootIds.add(1);
        dao.rootIds.add(2);
        dao.childrenCounts.put(2, 2);

        // Chọn chính mình làm cha
        ServletHarness hSelf = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "2", "category_name", "Laptop", "parent_id", "2"));
        new AdminCategoryServlet(dao).doPost(hSelf.request, hSelf.response);
        assertEquals("Không thể chọn chính danh mục này làm danh mục cha.", hSelf.reqAttrs.get("error"));
        assertEquals("edit", hSelf.reqAttrs.get("formMode"));
        assertEquals(2, hSelf.reqAttrs.get("formCategoryId"));
        assertEquals(true, hSelf.reqAttrs.get("formHasChildren"));
        assertNull(dao.updatedCategory);

        // Đang có danh mục con mà chọn cha khác (id=1 là gốc)
        ServletHarness hHasChildren = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "2", "category_name", "Laptop", "parent_id", "1"));
        new AdminCategoryServlet(dao).doPost(hHasChildren.request, hHasChildren.response);
        assertEquals("Danh mục này đang có danh mục con, không thể chuyển thành danh mục con của mục khác.",
                hHasChildren.reqAttrs.get("error"));
        assertEquals("edit", hHasChildren.reqAttrs.get("formMode"));
        assertNull(dao.updatedCategory);

        // Trùng tên với danh mục khác
        dao.duplicateName = true;
        ServletHarness hDup = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "2", "category_name", "Điện thoại", "parent_id", ""));
        new AdminCategoryServlet(dao).doPost(hDup.request, hDup.response);
        assertEquals("Tên danh mục đã tồn tại, vui lòng chọn tên khác.", hDup.reqAttrs.get("error"));
        assertEquals(Integer.valueOf(2), dao.lastExcludeId);
    }

    @Test
    void doPost_update_hopLe_capNhatVaRedirectPRG() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(15, new Category(15, null, "Danh mục tạm", null, 0, 0));
        dao.rootIds.add(2);

        ServletHarness h = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "15", "category_name", "Laptop Ultrabook", "parent_id", "2"));
        new AdminCategoryServlet(dao).doPost(h.request, h.response);

        assertEquals("/QLBHDT/admin/categories?message=updated", h.redirectedTo.get());
        assertNotNull(dao.updatedCategory);
        assertEquals(15, dao.updatedCategory.getCategoryId());
        assertEquals("Laptop Ultrabook", dao.updatedCategory.getCategoryName());
        assertEquals(2, dao.updatedCategory.getParentId());
    }

    @Test
    void doPost_delete_chanKhiConDanhMucConHoacSanPham() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(2, new Category(2, null, "Laptop", null, 2, 0));
        dao.childrenCounts.put(2, 2);
        dao.productCounts.put(2, 0);

        ServletHarness hChild = new ServletHarness("/QLBHDT", Map.of("action", "delete", "category_id", "2"));
        new AdminCategoryServlet(dao).doPost(hChild.request, hChild.response);
        assertEquals("Không thể xóa danh mục đang có 2 danh mục con.", hChild.reqAttrs.get("error"));
        assertNull(dao.deletedId);

        dao.byId.put(1, new Category(1, null, "Điện thoại", null, 0, 2));
        dao.childrenCounts.put(1, 0);
        dao.productCounts.put(1, 2);

        ServletHarness hProd = new ServletHarness("/QLBHDT", Map.of("action", "delete", "category_id", "1"));
        new AdminCategoryServlet(dao).doPost(hProd.request, hProd.response);
        assertEquals("Không thể xóa danh mục đang có 2 sản phẩm.", hProd.reqAttrs.get("error"));
        assertNull(dao.deletedId);

        dao.byId.put(3, new Category(3, null, "Linh kiện", null, 3, 4));
        dao.childrenCounts.put(3, 3);
        dao.productCounts.put(3, 4);

        ServletHarness hBoth = new ServletHarness("/QLBHDT", Map.of("action", "delete", "category_id", "3"));
        new AdminCategoryServlet(dao).doPost(hBoth.request, hBoth.response);
        assertEquals("Không thể xóa danh mục đang có 3 danh mục con và 4 sản phẩm.", hBoth.reqAttrs.get("error"));
        assertNull(dao.deletedId);
    }

    @Test
    void doPost_delete_hopLe_xoaVaRedirectPRG() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(20, new Category(20, 2, "Danh mục rỗng", "Laptop", 0, 0));

        ServletHarness h = new ServletHarness("/QLBHDT", Map.of("action", "delete", "category_id", "20"));
        new AdminCategoryServlet(dao).doPost(h.request, h.response);

        assertEquals("/QLBHDT/admin/categories?message=deleted", h.redirectedTo.get());
        assertEquals(20, dao.deletedId);
    }

    @Test
    void doPost_actionKhongHopLe_baoLoiThanThien() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        ServletHarness h = new ServletHarness("/QLBHDT", Map.of("action", "unknown"));

        new AdminCategoryServlet(dao).doPost(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/categories.jsp", h.forwardedTo.get());
        assertEquals("Thao tác không hợp lệ.", h.reqAttrs.get("error"));
    }

    @Test
    void doPost_vaDoGet_loiJPAKhongVang500_baoLoiThanThien() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.throwOnWrite = new PersistenceException("Simulated JPA failure");

        ServletHarness hCreate = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", "Danh mục lỗi", "parent_id", ""));
        assertDoesNotThrow(() -> new AdminCategoryServlet(dao).doPost(hCreate.request, hCreate.response));
        assertEquals("/WEB-INF/views/admin/categories.jsp", hCreate.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hCreate.reqAttrs.get("error"));
        assertEquals("Danh mục lỗi", hCreate.reqAttrs.get("formCategoryName"));

        dao.throwOnRead = new PersistenceException("Simulated DB down");
        ServletHarness hGet = new ServletHarness("/QLBHDT", Map.of());
        assertDoesNotThrow(() -> new AdminCategoryServlet(dao).doGet(hGet.request, hGet.response));
        assertEquals("/WEB-INF/views/admin/categories.jsp", hGet.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hGet.reqAttrs.get("error"));
    }

    @Test
    void doPost_createVaUpdate_tenDaiHon100KyTu_baoLoiDoDai() throws Exception {
        String longName = "A".repeat(101);
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(15, new Category(15, null, "Danh mục gốc", null, 0, 0));

        // Create tên > 100 ký tự
        ServletHarness hCreate = new ServletHarness("/QLBHDT", Map.of(
                "action", "create", "category_name", longName, "parent_id", ""));
        new AdminCategoryServlet(dao).doPost(hCreate.request, hCreate.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hCreate.forwardedTo.get());
        assertEquals("Tên danh mục phải từ 2 đến 100 ký tự.", hCreate.reqAttrs.get("error"));
        assertEquals("create", hCreate.reqAttrs.get("formMode"));
        assertEquals(longName, hCreate.reqAttrs.get("formCategoryName"));
        assertNull(dao.insertedCategory);

        // Update tên > 100 ký tự
        ServletHarness hUpdate = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "15", "category_name", longName, "parent_id", ""));
        new AdminCategoryServlet(dao).doPost(hUpdate.request, hUpdate.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hUpdate.forwardedTo.get());
        assertEquals("Tên danh mục phải từ 2 đến 100 ký tự.", hUpdate.reqAttrs.get("error"));
        assertEquals("edit", hUpdate.reqAttrs.get("formMode"));
        assertEquals(15, hUpdate.reqAttrs.get("formCategoryId"));
        assertEquals(longName, hUpdate.reqAttrs.get("formCategoryName"));
        assertNull(dao.updatedCategory);
    }

    @Test
    void doPost_update_khongTonTaiHoacParentKhongPhaiGoc_baoLoi() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(15, new Category(15, null, "Danh mục tạm", null, 0, 0));
        // id=8 không nằm trong rootIds (giả lập danh mục con)

        // category_id không tồn tại
        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "999", "category_name", "Tên mới", "parent_id", ""));
        new AdminCategoryServlet(dao).doPost(hMissing.request, hMissing.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hMissing.forwardedTo.get());
        assertEquals("Danh mục không tồn tại.", hMissing.reqAttrs.get("error"));
        assertEquals("create", hMissing.reqAttrs.get("formMode"));
        assertNull(dao.updatedCategory);

        // parent_id không phải danh mục gốc
        ServletHarness hNonRootParent = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "15", "category_name", "Tên mới", "parent_id", "8"));
        new AdminCategoryServlet(dao).doPost(hNonRootParent.request, hNonRootParent.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hNonRootParent.forwardedTo.get());
        assertEquals("Danh mục cha không hợp lệ (chỉ được chọn danh mục gốc).", hNonRootParent.reqAttrs.get("error"));
        assertEquals("edit", hNonRootParent.reqAttrs.get("formMode"));
        assertEquals("8", hNonRootParent.reqAttrs.get("formParentId"));
        assertNull(dao.updatedCategory);
    }

    @Test
    void doPost_delete_khongTonTai_baoLoiKhongTimThay() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();

        ServletHarness hMissing = new ServletHarness("/QLBHDT", Map.of(
                "action", "delete", "category_id", "999"));
        new AdminCategoryServlet(dao).doPost(hMissing.request, hMissing.response);
        assertEquals("/WEB-INF/views/admin/categories.jsp", hMissing.forwardedTo.get());
        assertEquals("Không tìm thấy danh mục cần xóa.", hMissing.reqAttrs.get("error"));
        assertNull(dao.deletedId);

        ServletHarness hInvalidId = new ServletHarness("/QLBHDT", Map.of(
                "action", "delete", "category_id", "abc"));
        new AdminCategoryServlet(dao).doPost(hInvalidId.request, hInvalidId.response);
        assertEquals("Không tìm thấy danh mục cần xóa.", hInvalidId.reqAttrs.get("error"));
        assertNull(dao.deletedId);
    }

    @Test
    void doPost_updateVaDelete_loiJPAVaKhoaNgoai547_traThongBaoThanThien() throws Exception {
        StubCategoryDAO dao = new StubCategoryDAO();
        dao.byId.put(20, new Category(20, null, "Danh mục rỗng", null, 0, 0));

        // Update ném PersistenceException chung
        dao.throwOnWrite = new PersistenceException("Simulated update failure");
        ServletHarness hUpdateErr = new ServletHarness("/QLBHDT", Map.of(
                "action", "update", "category_id", "20", "category_name", "Tên hợp lệ", "parent_id", ""));
        assertDoesNotThrow(() -> new AdminCategoryServlet(dao).doPost(hUpdateErr.request, hUpdateErr.response));
        assertEquals("/WEB-INF/views/admin/categories.jsp", hUpdateErr.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hUpdateErr.reqAttrs.get("error"));
        assertEquals("edit", hUpdateErr.reqAttrs.get("formMode"));
        assertEquals(20, hUpdateErr.reqAttrs.get("formCategoryId"));

        // Delete ném PersistenceException chung
        dao.throwOnWrite = new PersistenceException("Simulated delete failure");
        ServletHarness hDeleteErr = new ServletHarness("/QLBHDT", Map.of(
                "action", "delete", "category_id", "20"));
        assertDoesNotThrow(() -> new AdminCategoryServlet(dao).doPost(hDeleteErr.request, hDeleteErr.response));
        assertEquals("/WEB-INF/views/admin/categories.jsp", hDeleteErr.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", hDeleteErr.reqAttrs.get("error"));

        // Delete ném lỗi khóa ngoại SQL Server mã 547 do race condition (bọc qua RollbackException -> PersistenceException -> SQLException)
        SQLException fkSqlEx = new SQLException("The DELETE statement conflicted with the REFERENCE constraint", "23000", 547);
        dao.throwOnWrite = new RollbackException("Error while committing the transaction",
                new PersistenceException("Constraint violation", fkSqlEx));
        ServletHarness hDeleteFk = new ServletHarness("/QLBHDT", Map.of(
                "action", "delete", "category_id", "20"));
        assertDoesNotThrow(() -> new AdminCategoryServlet(dao).doPost(hDeleteFk.request, hDeleteFk.response));
        assertEquals("/WEB-INF/views/admin/categories.jsp", hDeleteFk.forwardedTo.get());
        assertEquals("Không thể xóa danh mục vì đang có danh mục con hoặc sản phẩm liên quan.",
                hDeleteFk.reqAttrs.get("error"));
    }

    // Stub DAO phục vụ kiểm thử độc lập không chạm CSDL thật
    private static class StubCategoryDAO extends CategoryDAO {
        final Map<Integer, Category> byId = new HashMap<>();
        final List<Integer> rootIds = new ArrayList<>();
        final Map<Integer, Integer> childrenCounts = new HashMap<>();
        final Map<Integer, Integer> productCounts = new HashMap<>();
        boolean duplicateName;
        Integer lastExcludeId;
        Category insertedCategory;
        Category updatedCategory;
        Integer deletedId;
        RuntimeException throwOnWrite;
        RuntimeException throwOnRead;

        @Override
        public List<Category> findAll() {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return new ArrayList<>(byId.values());
        }

        @Override
        public List<Category> findRootCategories() {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            List<Category> roots = new ArrayList<>();
            for (Category c : byId.values()) {
                if (c.getParentId() == null) {
                    roots.add(c);
                }
            }
            return roots;
        }

        @Override
        public Category findById(int categoryId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(categoryId);
        }

        @Override
        public boolean existsByName(String categoryName, Integer excludeCategoryId) {
            this.lastExcludeId = excludeCategoryId;
            return duplicateName;
        }

        @Override
        public boolean isRootCategory(int categoryId) {
            return rootIds.contains(categoryId);
        }

        @Override
        public int countChildren(int categoryId) {
            return childrenCounts.getOrDefault(categoryId, 0);
        }

        @Override
        public int countProducts(int categoryId) {
            return productCounts.getOrDefault(categoryId, 0);
        }

        @Override
        public int insert(Category category) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.insertedCategory = category;
            return 100;
        }

        @Override
        public boolean update(Category category) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.updatedCategory = category;
            return true;
        }

        @Override
        public boolean delete(int categoryId) {
            if (throwOnWrite != null) {
                throw throwOnWrite;
            }
            this.deletedId = categoryId;
            return true;
        }
    }

    // Harness giả lập HttpServletRequest / HttpServletResponse bằng Java Dynamic Proxy
    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(String contextPath, Map<String, String> params) {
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
