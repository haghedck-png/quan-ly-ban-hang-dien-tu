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
import java.util.logging.Level;
import java.util.logging.Logger;

// Điều hướng trang chủ khách hàng (dùng "" và "/home" để không chiếm servlet mặc định)
@WebServlet({"", "/home"})
public class HomeServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(HomeServlet.class.getName());
    private static final int FEATURED_LIMIT = 8;
    private static final String HOME_VIEW = "/WEB-INF/views/client/home.jsp";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang tải dữ liệu gặp sự cố, vui lòng thử lại sau.";

    private final CategoryDAO categoryDAO;
    private final ProductDAO productDAO;

    public HomeServlet() {
        this(new CategoryDAO(), new ProductDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị
    HomeServlet(CategoryDAO categoryDAO, ProductDAO productDAO) {
        this.categoryDAO = categoryDAO;
        this.productDAO = productDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            List<Category> rootCategories = categoryDAO.findRootCategories();
            List<Product> featuredProducts = productDAO.findFeaturedPublicProducts(FEATURED_LIMIT);
            request.setAttribute("rootCategories",
                    rootCategories != null ? rootCategories : Collections.emptyList());
            request.setAttribute("featuredProducts",
                    featuredProducts != null ? featuredProducts : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai HomeServlet", e);
            request.setAttribute("rootCategories", Collections.emptyList());
            request.setAttribute("featuredProducts", Collections.emptyList());
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
        }

        request.getRequestDispatcher(HOME_VIEW).forward(request, response);
    }
}
