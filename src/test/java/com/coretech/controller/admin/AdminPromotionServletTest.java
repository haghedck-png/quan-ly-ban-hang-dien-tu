package com.coretech.controller.admin;

import com.coretech.dao.PromotionDAO;
import com.coretech.entity.Promotion;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho AdminPromotionServlet (/admin/promotions)
class AdminPromotionServletTest {

    @Test
    void doGet_taiDanhSachVaCheDoSua() throws Exception {
        StubPromotionDAO dao = new StubPromotionDAO();
        LocalDate today = LocalDate.now();
        Promotion p1 = new Promotion(1, "WELCOME10", Promotion.TYPE_PERCENT, new BigDecimal("10"),
                today.minusDays(5), today.plusDays(10));
        Promotion p2 = new Promotion(2, "OLD2025", Promotion.TYPE_AMOUNT, new BigDecimal("100000"),
                today.minusDays(30), today.minusDays(1));
        dao.all.add(p1);
        dao.all.add(p2);

        ServletHarness h = new ServletHarness(Map.of("action", "edit", "id", "1"));
        new AdminPromotionServlet(dao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/promotions.jsp", h.forwardedTo.get());
        assertEquals("edit", h.reqAttrs.get("formMode"));
        assertEquals("WELCOME10", h.reqAttrs.get("formCode"));
        assertEquals(2L, h.reqAttrs.get("totalCount"));
        assertEquals(1L, h.reqAttrs.get("activeCount"));
        assertEquals(1L, h.reqAttrs.get("expiredCount"));
    }

    @Test
    void doPost_taoSuaXoaThanhCongPRG() throws Exception {
        StubPromotionDAO dao = new StubPromotionDAO();
        LocalDate today = LocalDate.now();

        // 1. Tạo mới thành công
        ServletHarness hCreate = new ServletHarness(Map.of(
                "action", "create",
                "code", "sale25",
                "discount_type", "PERCENT",
                "discount_value", "25",
                "start_date", today.toString(),
                "end_date", today.plusDays(7).toString()
        ));
        new AdminPromotionServlet(dao).doPost(hCreate.request, hCreate.response);
        assertEquals("/QLBHDT/admin/promotions?message=created", hCreate.redirectedTo.get());
        assertEquals("SALE25", dao.lastInserted.getCode());

        // 2. Cập nhật thành công
        ServletHarness hUpdate = new ServletHarness(Map.of(
                "action", "update",
                "promo_id", "10",
                "code", "GIAM300K",
                "discount_type", "AMOUNT",
                "discount_value", "300000",
                "start_date", today.toString(),
                "end_date", today.plusDays(15).toString()
        ));
        new AdminPromotionServlet(dao).doPost(hUpdate.request, hUpdate.response);
        assertEquals("/QLBHDT/admin/promotions?message=updated", hUpdate.redirectedTo.get());

        // 3. Xóa thành công
        ServletHarness hDel = new ServletHarness(Map.of("action", "delete", "promo_id", "10"));
        new AdminPromotionServlet(dao).doPost(hDel.request, hDel.response);
        assertEquals("/QLBHDT/admin/promotions?message=deleted", hDel.redirectedTo.get());
    }

    @Test
    void doPost_validateLoiVaChanXoaGanDonVaLoiDBKhongVang500() throws Exception {
        StubPromotionDAO dao = new StubPromotionDAO();
        LocalDate today = LocalDate.now();

        // 1. Phần trăm > 100 -> báo lỗi ngay, không gọi DAO
        ServletHarness hBadPct = new ServletHarness(Map.of(
                "action", "create",
                "code", "OVER150",
                "discount_type", "PERCENT",
                "discount_value", "150",
                "start_date", today.toString(),
                "end_date", today.plusDays(3).toString()
        ));
        new AdminPromotionServlet(dao).doPost(hBadPct.request, hBadPct.response);
        assertEquals("/WEB-INF/views/admin/promotions.jsp", hBadPct.forwardedTo.get());
        assertTrue(hBadPct.reqAttrs.get("error").toString().contains("100%"));
        assertNull(dao.lastInserted);

        // 2. Xóa mã đã gắn đơn -> báo lỗi nghiệp vụ rõ ràng
        dao.throwOnDelete = new PromotionDAO.PromotionBusinessException("Không thể xóa mã vì đã áp dụng cho 1 đơn hàng.");
        ServletHarness hDelRef = new ServletHarness(Map.of("action", "delete", "promo_id", "1"));
        new AdminPromotionServlet(dao).doPost(hDelRef.request, hDelRef.response);
        assertEquals("/WEB-INF/views/admin/promotions.jsp", hDelRef.forwardedTo.get());
        assertTrue(hDelRef.reqAttrs.get("error").toString().contains("Không thể xóa"));

        // 3. PersistenceException -> không văng HTTP 500
        dao.throwOnDelete = new PersistenceException("Simulated DB failure");
        ServletHarness hDbErr = new ServletHarness(Map.of("action", "delete", "promo_id", "2"));
        assertDoesNotThrow(() -> new AdminPromotionServlet(dao).doPost(hDbErr.request, hDbErr.response));
        assertEquals("/WEB-INF/views/admin/promotions.jsp", hDbErr.forwardedTo.get());
        assertNotNull(hDbErr.reqAttrs.get("error"));
    }

    private static class StubPromotionDAO extends PromotionDAO {
        final List<Promotion> all = new ArrayList<>();
        Promotion lastInserted;
        RuntimeException throwOnDelete;

        @Override
        public List<Promotion> findFiltered(String keyword, String statusFilter) {
            return all;
        }

        @Override
        public Promotion findById(int promoId) {
            return all.stream().filter(p -> p.getPromoId() == promoId).findFirst().orElse(null);
        }

        @Override
        public int insert(Promotion promo) {
            this.lastInserted = promo;
            return 10;
        }

        @Override
        public boolean update(Promotion promo) {
            return true;
        }

        @Override
        public boolean delete(int promoId) {
            if (throwOnDelete != null) {
                throw throwOnDelete;
            }
            return true;
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, String> params) {
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getContextPath" -> "/QLBHDT";
                        case "getParameter" -> params.get(args[0]);
                        case "setAttribute" -> {
                            reqAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "getAttribute" -> reqAttrs.get(args[0]);
                        case "getRequestDispatcher" -> {
                            String target = (String) args[0];
                            yield Proxy.newProxyInstance(
                                    RequestDispatcher.class.getClassLoader(),
                                    new Class<?>[]{RequestDispatcher.class},
                                    (dp, dm, da) -> {
                                        if ("forward".equals(dm.getName())) {
                                            forwardedTo.set(target);
                                        }
                                        return null;
                                    });
                        }
                        default -> null;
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
