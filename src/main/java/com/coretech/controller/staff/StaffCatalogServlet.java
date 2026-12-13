package com.coretech.controller.staff;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.dao.PromotionDAO;
import com.coretech.dao.SupplierDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import com.coretech.entity.Promotion;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/staff/catalog")
public class StaffCatalogServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(StaffCatalogServlet.class.getName());
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static final String TAB_PRODUCTS = "products";
    public static final String TAB_PROMOTIONS = "promotions";
    public static final String TAB_SUPPLIERS = "suppliers";

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "SALES", "WAREHOUSE", "TECHNICAL");

    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;
    private final PromotionDAO promotionDAO;
    private final SupplierDAO supplierDAO;

    public StaffCatalogServlet() {
        this(new ProductDAO(), new CategoryDAO(), new PromotionDAO(), new SupplierDAO());
    }

    StaffCatalogServlet(ProductDAO productDAO, CategoryDAO categoryDAO,
                        PromotionDAO promotionDAO, SupplierDAO supplierDAO) {
        this.productDAO = productDAO;
        this.categoryDAO = categoryDAO;
        this.promotionDAO = promotionDAO;
        this.supplierDAO = supplierDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return;
        }
        String role = currentUser.getRoleName();
        if (role == null || !ALLOWED_ROLES.contains(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
            return;
        }

        boolean canViewPromotions = "ADMIN".equals(role) || "SALES".equals(role);
        boolean canViewSuppliers = "ADMIN".equals(role) || "WAREHOUSE".equals(role);

        String requestedTab = normalizeTab(request.getParameter("tab"));
        if (TAB_PROMOTIONS.equals(requestedTab) && !canViewPromotions) {
            response.sendRedirect(request.getContextPath() + "/staff/catalog?tab=" + TAB_PRODUCTS);
            return;
        }
        if (TAB_SUPPLIERS.equals(requestedTab) && !canViewSuppliers) {
            response.sendRedirect(request.getContextPath() + "/staff/catalog?tab=" + TAB_PRODUCTS);
            return;
        }

        String keyword = normalizeKeyword(request.getParameter("keyword"));
        request.setAttribute("activeTab", requestedTab);
        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("canViewPromotions", canViewPromotions);
        request.setAttribute("canViewSuppliers", canViewSuppliers);

        try {
            if (TAB_PROMOTIONS.equals(requestedTab)) {
                List<Promotion> promotions = promotionDAO.findFiltered(keyword, "active");
                Map<Integer, String> startDates = new HashMap<>();
                Map<Integer, String> endDates = new HashMap<>();
                for (Promotion p : promotions) {
                    startDates.put(p.getPromoId(), p.getStartDate() != null ? p.getStartDate().format(DATE_FMT) : "—");
                    endDates.put(p.getPromoId(), p.getEndDate() != null ? p.getEndDate().format(DATE_FMT) : "—");
                }
                request.setAttribute("promotions", promotions);
                request.setAttribute("promoStartDates", startDates);
                request.setAttribute("promoEndDates", endDates);
                request.setAttribute("totalItems", (long) promotions.size());
            } else if (TAB_SUPPLIERS.equals(requestedTab)) {
                List<Supplier> suppliers = supplierDAO.findAll(keyword);
                request.setAttribute("suppliers", suppliers);
                request.setAttribute("totalItems", (long) suppliers.size());
            } else {
                Integer categoryId = parsePositiveInt(request.getParameter("categoryId"));
                int currentPage = parsePage(request.getParameter("page"));
                List<Category> categories = categoryDAO.findAll();
                long totalItems = productDAO.countFiltered(keyword, categoryId, "all");
                int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                List<Product> products = (totalItems > 0)
                        ? productDAO.findFiltered(keyword, categoryId, "all", currentPage, PAGE_SIZE)
                        : Collections.emptyList();

                request.setAttribute("categories", categories);
                request.setAttribute("products", products);
                request.setAttribute("filterCategoryId", categoryId);
                request.setAttribute("currentPage", currentPage);
                request.setAttribute("totalPages", totalPages);
                request.setAttribute("totalItems", totalItems);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Lỗi tải dữ liệu tra cứu nội bộ tab=" + requestedTab, e);
            request.setAttribute("catalogError", "Không thể tải dữ liệu tra cứu lúc này. Vui lòng thử lại sau.");
            request.setAttribute("products", Collections.emptyList());
            request.setAttribute("promotions", Collections.emptyList());
            request.setAttribute("suppliers", Collections.emptyList());
            request.setAttribute("totalItems", 0L);
            request.setAttribute("currentPage", 1);
            request.setAttribute("totalPages", 1);
        }

        request.getRequestDispatcher("/WEB-INF/views/staff/catalog.jsp").forward(request, response);
    }

    static String normalizeTab(String raw) {
        if (raw == null) {
            return TAB_PRODUCTS;
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if (TAB_PROMOTIONS.equals(lower)) {
            return TAB_PROMOTIONS;
        }
        if (TAB_SUPPLIERS.equals(lower)) {
            return TAB_SUPPLIERS;
        }
        return TAB_PRODUCTS;
    }

    private String normalizeKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > MAX_KEYWORD_LENGTH ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int parsePage(String raw) {
        Integer parsed = parsePositiveInt(raw);
        return parsed != null ? parsed : 1;
    }
}
