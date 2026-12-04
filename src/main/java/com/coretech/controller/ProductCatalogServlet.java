package com.coretech.controller;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

// Xử lý danh mục sản phẩm công khai: tìm kiếm, lọc danh mục 2 cấp, sắp xếp giá và phân trang (/products)
@WebServlet("/products")
public class ProductCatalogServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ProductCatalogServlet.class.getName());
    private static final int PAGE_SIZE = 8;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final String PRODUCTS_VIEW = "/WEB-INF/views/client/products.jsp";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";

    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;

    public ProductCatalogServlet() {
        this(new ProductDAO(), new CategoryDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị
    ProductCatalogServlet(ProductDAO productDAO, CategoryDAO categoryDAO) {
        this.productDAO = productDAO;
        this.categoryDAO = categoryDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        Integer categoryId = parsePositiveInt(request.getParameter("categoryId"));
        String sort = normalizeSort(request.getParameter("sort"));
        int currentPage = parsePage(request.getParameter("page"));

        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterCategoryId", categoryId != null ? String.valueOf(categoryId) : "");
        request.setAttribute("filterSort", sort);
        request.setAttribute("pageSize", PAGE_SIZE);

        try {
            List<Category> categories = categoryDAO.findAll();
            Category selectedCategory = (categoryId != null) ? categoryDAO.findById(categoryId) : null;
            long totalItems = productDAO.countPublicProducts(keyword, categoryId);

            int totalPages;
            List<Product> products;
            if (totalItems == 0) {
                totalPages = 0;
                currentPage = 1;
                products = Collections.emptyList();
            } else {
                totalPages = (int) Math.ceil((double) totalItems / PAGE_SIZE);
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                products = productDAO.findPublicProducts(keyword, categoryId, sort, currentPage, PAGE_SIZE);
            }

            request.setAttribute("categories", categories != null ? categories : Collections.emptyList());
            request.setAttribute("selectedCategory", selectedCategory);
            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("products", products != null ? products : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai ProductCatalogServlet", e);
            request.setAttribute("categories", Collections.emptyList());
            request.setAttribute("selectedCategory", null);
            request.setAttribute("totalItems", 0L);
            request.setAttribute("totalPages", 0);
            request.setAttribute("currentPage", 1);
            request.setAttribute("products", Collections.emptyList());
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
        }

        request.getRequestDispatcher(PRODUCTS_VIEW).forward(request, response);
    }

    private String normalizeSort(String raw) {
        String normalized = trimParam(raw).toLowerCase(Locale.ROOT);
        if ("price_asc".equals(normalized) || "price_desc".equals(normalized)) {
            return normalized;
        }
        return "newest";
    }

    private int parsePage(String raw) {
        Integer parsed = parsePositiveInt(raw);
        return parsed != null ? parsed : 1;
    }

    private Integer parsePositiveInt(String raw) {
        String trimmed = trimParam(raw);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }
}
