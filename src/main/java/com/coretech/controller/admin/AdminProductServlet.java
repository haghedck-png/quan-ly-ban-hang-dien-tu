package com.coretech.controller.admin;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

// Xử lý CRUD sản phẩm, lọc, phân trang và bật/tắt trạng thái bán trong khu vực Quản trị (/admin/products)
@WebServlet("/admin/products")
public class AdminProductServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AdminProductServlet.class.getName());
    private static final int PAGE_SIZE = 10;
    private static final BigDecimal MAX_PRICE = new BigDecimal("999999999999");
    private static final int SQL_SERVER_FK_VIOLATION = 547;
    private static final int SQL_SERVER_UNIQUE_KEY = 2627;
    private static final int SQL_SERVER_UNIQUE_INDEX = 2601;

    public static final int MAX_IMAGE_URL_LENGTH = 500;
    public static final String SESSION_FLASH_ERROR_KEY = "adminProductFlashError";
    public static final String IMAGE_URL_TOO_LONG_MESSAGE =
            "Link hình ảnh tối đa 500 ký tự.";
    public static final String IMAGE_URL_INVALID_MESSAGE =
            "Link hình ảnh không hợp lệ. Chỉ chấp nhận URL bắt đầu bằng https://, http:// hoặc /assets/images/.";

    private static final String PRODUCTS_VIEW = "/WEB-INF/views/admin/products.jsp";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";
    private static final String DUPLICATE_NAME_MESSAGE =
            "Tên sản phẩm đã tồn tại, vui lòng chọn tên khác.";
    private static final String FK_DELETE_FALLBACK_MESSAGE =
            "Không thể xóa sản phẩm vì đang có đơn hàng, đánh giá hoặc phiếu nhập kho liên quan. Hãy dùng nút \"Ngừng bán\" để ẩn sản phẩm.";

    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;

    public AdminProductServlet() {
        this(new ProductDAO(), new CategoryDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub/mock DAO
    AdminProductServlet(ProductDAO productDAO, CategoryDAO categoryDAO) {
        this.productDAO = productDAO;
        this.categoryDAO = categoryDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        consumeFlashError(request);
        String action = trimParam(request.getParameter("action"));
        request.setAttribute("formMode", "create");
        request.setAttribute("formIsAvailable", true);

        if ("edit".equals(action)) {
            Integer id = parsePositiveInt(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("error", "Không tìm thấy sản phẩm cần sửa.");
            } else {
                try {
                    Product product = productDAO.findById(id);
                    if (product == null) {
                        request.setAttribute("error", "Không tìm thấy sản phẩm cần sửa.");
                    } else {
                        populateEditFormAttributes(request, product);
                    }
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (doGet edit)", e);
                    request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
                }
            }
        }

        if (request.getAttribute("error") == null && "invalid_image_url".equals(request.getParameter("error"))) {
            request.setAttribute("error", IMAGE_URL_INVALID_MESSAGE);
        }

        loadListAndForward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = trimParam(request.getParameter("action"));

        if ("create".equals(action)) {
            handleCreate(request, response);
        } else if ("update".equals(action)) {
            handleUpdate(request, response);
        } else if ("toggle".equals(action)) {
            handleToggle(request, response);
        } else if ("delete".equals(action)) {
            handleDelete(request, response);
        } else {
            request.setAttribute("formMode", "create");
            request.setAttribute("formIsAvailable", true);
            request.setAttribute("error", "Thao tác không hợp lệ.");
            loadListAndForward(request, response);
        }
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String categoryIdRaw = trimParam(request.getParameter("category_id"));
        String productName = trimParam(request.getParameter("product_name"));
        String specsRaw = trimParam(request.getParameter("specs"));
        String priceRaw = trimParam(request.getParameter("price"));
        String stockRaw = trimParam(request.getParameter("stock_quantity"));
        String imageUrlRaw = readImageUrlParam(request);
        boolean isAvailable = parseCheckbox(request.getParameter("is_available"));

        try {
            Product validProduct = validateProductFields(
                    request, response, "create", null,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable);
            if (validProduct == null) {
                return;
            }

            int newId = productDAO.insert(validProduct);
            if (newId <= 0) {
                forwardFormError(request, response, "create", null,
                        categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                        SYSTEM_ERROR_MESSAGE);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/products?message=created");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (create)", e);
            String msg = isSqlUniqueViolation(e) ? DUPLICATE_NAME_MESSAGE : SYSTEM_ERROR_MESSAGE;
            forwardFormError(request, response, "create", null,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable, msg);
        }
    }

    private void handleUpdate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String productIdRaw = trimParam(request.getParameter("product_id"));
        String categoryIdRaw = trimParam(request.getParameter("category_id"));
        String productName = trimParam(request.getParameter("product_name"));
        String specsRaw = trimParam(request.getParameter("specs"));
        String priceRaw = trimParam(request.getParameter("price"));
        String stockRaw = trimParam(request.getParameter("stock_quantity"));
        String imageUrlRaw = readImageUrlParam(request);
        boolean isAvailable = parseCheckbox(request.getParameter("is_available"));

        Integer productId = parsePositiveInt(productIdRaw);
        if (productId == null) {
            request.setAttribute("formMode", "create");
            request.setAttribute("formIsAvailable", true);
            request.setAttribute("error", "Sản phẩm không tồn tại.");
            loadListAndForward(request, response);
            return;
        }

        try {
            Product existing = productDAO.findById(productId);
            if (existing == null) {
                request.setAttribute("formMode", "create");
                request.setAttribute("formIsAvailable", true);
                request.setAttribute("error", "Sản phẩm không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            Product validProduct = validateProductFields(
                    request, response, "edit", productId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable);
            if (validProduct == null) {
                return;
            }
            validProduct.setProductId(productId);

            boolean ok = productDAO.update(validProduct);
            if (!ok) {
                request.setAttribute("formMode", "create");
                request.setAttribute("formIsAvailable", true);
                request.setAttribute("error", "Sản phẩm không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/products?message=updated");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (update)", e);
            String msg = isSqlUniqueViolation(e) ? DUPLICATE_NAME_MESSAGE : SYSTEM_ERROR_MESSAGE;
            forwardFormError(request, response, "edit", productId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable, msg);
        }
    }

    private void handleToggle(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        request.setAttribute("formIsAvailable", true);
        Integer productId = parsePositiveInt(request.getParameter("product_id"));
        if (productId == null) {
            request.setAttribute("error", "Không tìm thấy sản phẩm cần cập nhật trạng thái.");
            loadListAndForward(request, response);
            return;
        }

        try {
            Product existing = productDAO.findById(productId);
            if (existing == null) {
                request.setAttribute("error", "Không tìm thấy sản phẩm cần cập nhật trạng thái.");
                loadListAndForward(request, response);
                return;
            }

            boolean updated = productDAO.updateAvailability(productId, !existing.isAvailable());
            if (!updated) {
                request.setAttribute("error", "Không tìm thấy sản phẩm cần cập nhật trạng thái.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/products?message=toggled");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (toggle)", e);
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            loadListAndForward(request, response);
        }
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        request.setAttribute("formIsAvailable", true);
        Integer productId = parsePositiveInt(request.getParameter("product_id"));
        if (productId == null) {
            request.setAttribute("error", "Không tìm thấy sản phẩm cần xóa.");
            loadListAndForward(request, response);
            return;
        }

        try {
            Product existing = productDAO.findById(productId);
            if (existing == null) {
                request.setAttribute("error", "Không tìm thấy sản phẩm cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            int orderDetailCount = productDAO.countOrderDetails(productId);
            int reviewCount = productDAO.countReviews(productId);
            int stockReceiptDetailCount = productDAO.countStockReceiptDetails(productId);
            if (orderDetailCount > 0 || reviewCount > 0 || stockReceiptDetailCount > 0) {
                request.setAttribute("error",
                        buildDeleteConstraintMessage(orderDetailCount, reviewCount, stockReceiptDetailCount));
                loadListAndForward(request, response);
                return;
            }

            boolean deleted = productDAO.delete(productId);
            if (!deleted) {
                request.setAttribute("error", "Không tìm thấy sản phẩm cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/products?message=deleted");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (delete)", e);
            if (hasSqlErrorCode(e, SQL_SERVER_FK_VIOLATION)) {
                request.setAttribute("error", FK_DELETE_FALLBACK_MESSAGE);
            } else {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
            loadListAndForward(request, response);
        }
    }

    // Validate toàn bộ dữ liệu sản phẩm phía server cho cả create và update
    private Product validateProductFields(HttpServletRequest request, HttpServletResponse response,
                                          String formMode, Integer excludeProductId,
                                          String categoryIdRaw, String productName, String specsRaw,
                                          String priceRaw, String stockRaw, String imageUrlRaw,
                                          boolean isAvailable)
            throws ServletException, IOException {
        // 0. Kiểm tra link hình ảnh sớm: chặn scheme nguy hiểm (javascript:, data:, vbscript:) & độ dài > 500 qua PRG redirect
        String imageUrlError = validateImageUrl(imageUrlRaw);
        if (imageUrlError != null) {
            redirectImageUrlError(request, response, formMode, excludeProductId, imageUrlError);
            return null;
        }

        // 1. Validate tên sản phẩm (2–200 ký tự)
        if (productName.length() < 2 || productName.length() > 200) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    "Tên sản phẩm phải từ 2 đến 200 ký tự.");
            return null;
        }

        // 2. Validate danh mục bắt buộc và tồn tại
        Integer categoryId = parsePositiveInt(categoryIdRaw);
        if (categoryId == null || categoryDAO.findById(categoryId) == null) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    "Danh mục sản phẩm không tồn tại.");
            return null;
        }

        // 3. Kiểm tra trùng tên sản phẩm không phân biệt hoa thường
        if (productDAO.existsByName(productName, excludeProductId)) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    DUPLICATE_NAME_MESSAGE);
            return null;
        }

        // 4. Validate thông số kỹ thuật (tùy chọn, tối đa 500 ký tự)
        if (specsRaw.length() > 500) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    "Thông số kỹ thuật tối đa 500 ký tự.");
            return null;
        }

        // 5. Validate giá bán (DECIMAL(12,0) >= 0)
        BigDecimal price = parseValidPrice(priceRaw);
        if (price == null) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    "Giá bán phải là số hợp lệ lớn hơn hoặc bằng 0.");
            return null;
        }

        // 6. Validate số lượng tồn kho (số nguyên >= 0)
        Integer stockQuantity = parseNonNegativeInt(stockRaw);
        if (stockQuantity == null) {
            forwardFormError(request, response, formMode, excludeProductId,
                    categoryIdRaw, productName, specsRaw, priceRaw, stockRaw, imageUrlRaw, isAvailable,
                    "Số lượng tồn kho phải là số nguyên lớn hơn hoặc bằng 0.");
            return null;
        }

        Product product = new Product();
        product.setCategoryId(categoryId);
        product.setProductName(productName);
        product.setSpecs(specsRaw.isEmpty() ? null : specsRaw);
        product.setPrice(price);
        product.setStockQuantity(stockQuantity);
        product.setImageUrl(normalizeImageUrl(imageUrlRaw));
        product.setAvailable(isAvailable);
        return product;
    }

    // Kiểm tra tính hợp lệ của link hình ảnh (chỉ cho phép rỗng, https://, http:// hoặc /assets/images/, tối đa 500 ký tự)
    public static String validateImageUrl(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_IMAGE_URL_LENGTH) {
            return IMAGE_URL_TOO_LONG_MESSAGE;
        }
        // Chặn ký tự điều khiển, khoảng trắng nội bộ và ký tự dễ gây vỡ thuộc tính HTML
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (ch <= 0x20 || ch == 0x7F || ch == '"' || ch == '\'' || ch == '<' || ch == '>') {
                return IMAGE_URL_INVALID_MESSAGE;
            }
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("https://")) {
            return trimmed.length() > "https://".length() ? null : IMAGE_URL_INVALID_MESSAGE;
        }
        if (lower.startsWith("http://")) {
            return trimmed.length() > "http://".length() ? null : IMAGE_URL_INVALID_MESSAGE;
        }
        if (trimmed.startsWith("/assets/images/")) {
            if (trimmed.length() <= "/assets/images/".length()
                    || trimmed.contains("..")
                    || trimmed.contains("\\")) {
                return IMAGE_URL_INVALID_MESSAGE;
            }
            return null;
        }
        return IMAGE_URL_INVALID_MESSAGE;
    }

    // Chuẩn hóa imageUrl: rỗng hoặc toàn khoảng trắng -> null, ngược lại trả chuỗi đã trim
    public static String normalizeImageUrl(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void redirectImageUrlError(HttpServletRequest request, HttpServletResponse response,
                                       String formMode, Integer productId, String errorMessage)
            throws IOException {
        HttpSession session = request.getSession(true);
        if (session != null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, errorMessage);
        }
        if ("edit".equals(formMode) && productId != null) {
            response.sendRedirect(request.getContextPath()
                    + "/admin/products?action=edit&id=" + productId + "&error=invalid_image_url");
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/products?error=invalid_image_url");
        }
    }

    private void consumeFlashError(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object flashError = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (flashError != null) {
            request.setAttribute("error", flashError.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
    }

    private String readImageUrlParam(HttpServletRequest request) {
        String value = request.getParameter("imageUrl");
        if (value == null) {
            value = request.getParameter("image_url");
        }
        return trimParam(value);
    }

    private void populateEditFormAttributes(HttpServletRequest request, Product product) {
        request.setAttribute("formMode", "edit");
        request.setAttribute("formProductId", product.getProductId());
        request.setAttribute("formCategoryId", String.valueOf(product.getCategoryId()));
        request.setAttribute("formProductName", product.getProductName());
        request.setAttribute("formSpecs", product.getSpecs() != null ? product.getSpecs() : "");
        String formattedPrice = product.getPrice() != null
                ? product.getPrice().setScale(0, RoundingMode.DOWN).toPlainString()
                : "0";
        request.setAttribute("formPrice", formattedPrice);
        request.setAttribute("formStockQuantity", String.valueOf(product.getStockQuantity()));
        request.setAttribute("formImageUrl", product.getImageUrl() != null ? product.getImageUrl() : "");
        request.setAttribute("formIsAvailable", product.isAvailable());
    }

    private void forwardFormError(HttpServletRequest request, HttpServletResponse response,
                                  String formMode, Integer productId,
                                  String categoryIdRaw, String productName, String specsRaw,
                                  String priceRaw, String stockRaw, String imageUrlRaw,
                                  boolean isAvailable, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("formMode", formMode);
        if (productId != null) {
            request.setAttribute("formProductId", productId);
        }
        request.setAttribute("formCategoryId", categoryIdRaw);
        request.setAttribute("formProductName", productName);
        request.setAttribute("formSpecs", specsRaw);
        request.setAttribute("formPrice", priceRaw);
        request.setAttribute("formStockQuantity", stockRaw);
        request.setAttribute("formImageUrl", imageUrlRaw);
        request.setAttribute("formIsAvailable", isAvailable);
        request.setAttribute("error", errorMessage);
        loadListAndForward(request, response);
    }

    // Nạp danh sách sản phẩm theo bộ lọc/phân trang và danh mục an toàn, không văng HTTP 500
    private void loadListAndForward(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        Integer filterCategoryId = parsePositiveInt(request.getParameter("categoryId"));
        String status = normalizeStatus(request.getParameter("status"));
        int currentPage = parsePage(request.getParameter("page"));

        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterCategoryId", filterCategoryId != null ? String.valueOf(filterCategoryId) : "");
        request.setAttribute("filterStatus", status);
        request.setAttribute("pageSize", PAGE_SIZE);

        try {
            long totalItems = productDAO.countFiltered(keyword, filterCategoryId, status);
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
                products = productDAO.findFiltered(keyword, filterCategoryId, status, currentPage, PAGE_SIZE);
            }
            List<Category> categories = categoryDAO.findAll();

            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("products", products != null ? products : Collections.emptyList());
            request.setAttribute("categories", categories != null ? categories : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminProductServlet (loadList)", e);
            request.setAttribute("totalItems", 0L);
            request.setAttribute("totalPages", 0);
            request.setAttribute("currentPage", 1);
            request.setAttribute("products", Collections.emptyList());
            request.setAttribute("categories", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
        }

        request.getRequestDispatcher(PRODUCTS_VIEW).forward(request, response);
    }

    private String buildDeleteConstraintMessage(int orderDetailCount, int reviewCount, int stockReceiptDetailCount) {
        List<String> parts = new ArrayList<>(3);
        if (orderDetailCount > 0) {
            parts.add(orderDetailCount + " chi tiết đơn hàng");
        }
        if (reviewCount > 0) {
            parts.add(reviewCount + " đánh giá");
        }
        if (stockReceiptDetailCount > 0) {
            parts.add(stockReceiptDetailCount + " chi tiết phiếu nhập kho");
        }
        return "Không thể xóa sản phẩm vì đang có " + String.join(", ", parts)
                + ". Hãy dùng nút \"Ngừng bán\" để ẩn sản phẩm.";
    }

    private boolean isSqlUniqueViolation(Throwable throwable) {
        return hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_KEY)
                || hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_INDEX);
    }

    // Duyệt chuỗi ngoại lệ để nhận diện mã lỗi SQL Server (547, 2627, 2601)
    private boolean hasSqlErrorCode(Throwable throwable, int targetCode) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 15) {
            if (current instanceof SQLException) {
                SQLException sqlEx = (SQLException) current;
                if (sqlEx.getErrorCode() == targetCode) {
                    return true;
                }
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }

    private BigDecimal parseValidPrice(String raw) {
        if (raw == null || !raw.matches("^\\d{1,12}$")) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(raw);
            if (parsed.compareTo(BigDecimal.ZERO) < 0 || parsed.compareTo(MAX_PRICE) > 0) {
                return null;
            }
            return parsed.setScale(0, RoundingMode.UNNECESSARY);
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    private Integer parseNonNegativeInt(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw);
            return parsed >= 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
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

    private int parsePage(String raw) {
        Integer parsed = parsePositiveInt(raw);
        return parsed != null ? parsed : 1;
    }

    private String normalizeStatus(String raw) {
        String normalized = trimParam(raw).toLowerCase(Locale.ROOT);
        if ("available".equals(normalized) || "unavailable".equals(normalized) || "out_of_stock".equals(normalized)) {
            return normalized;
        }
        return "all";
    }

    private boolean parseCheckbox(String raw) {
        if (raw == null) {
            return false;
        }
        String trimmed = raw.trim();
        return "true".equalsIgnoreCase(trimmed) || "on".equalsIgnoreCase(trimmed) || "1".equals(trimmed);
    }

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }
}
