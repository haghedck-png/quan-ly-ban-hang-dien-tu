package com.coretech.controller.staff;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.WarehouseDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import com.coretech.entity.StockAudit;
import com.coretech.entity.StockReceipt;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/staff/warehouse")
public class WarehouseServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR_KEY = "warehouseFlashError";
    public static final String SESSION_FLASH_SUCCESS_KEY = "warehouseFlashSuccess";

    private static final String WAREHOUSE_VIEW = "/WEB-INF/views/staff/warehouse.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final int RECENT_HISTORY_LIMIT = 12;
    private static final DateTimeFormatter RECEIPT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(WarehouseServlet.class.getName());

    private final WarehouseDAO warehouseDAO;
    private final CategoryDAO categoryDAO;

    public WarehouseServlet() {
        this(new WarehouseDAO(), new CategoryDAO());
    }

    WarehouseServlet(WarehouseDAO warehouseDAO, CategoryDAO categoryDAO) {
        this.warehouseDAO = warehouseDAO;
        this.categoryDAO = categoryDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireWarehouseOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlashMessages(session, request);

        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        Integer filterCategoryId = parsePositiveInt(request.getParameter("categoryId"));
        String stockFilter = normalizeStockFilter(request.getParameter("stockFilter"));
        int currentPage = parsePage(request.getParameter("page"));

        boolean isAdmin = AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName());
        request.setAttribute("isAdmin", isAdmin);
        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterCategoryId", filterCategoryId != null ? String.valueOf(filterCategoryId) : "");
        request.setAttribute("filterStock", stockFilter);
        request.setAttribute("pageSize", PAGE_SIZE);

        Map<Integer, String> receiptDates = new HashMap<>();
        Map<Integer, String> shipmentDates = new HashMap<>();
        Map<Integer, String> auditDates = new HashMap<>();

        try {
            Map<String, Long> stats = warehouseDAO.getInventoryStats();
            long totalItems = warehouseDAO.countInventoryFiltered(keyword, filterCategoryId, stockFilter);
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
                products = warehouseDAO.findInventoryFiltered(
                        keyword, filterCategoryId, stockFilter, currentPage, PAGE_SIZE);
            }

            List<Category> categories = categoryDAO.findAll();
            List<Supplier> suppliers = warehouseDAO.findAllSuppliers();
            List<StockReceipt> recentReceipts = warehouseDAO.findRecentReceipts(RECENT_HISTORY_LIMIT);
            if (recentReceipts != null) {
                for (StockReceipt sr : recentReceipts) {
                    receiptDates.put(sr.getReceiptId(),
                            sr.getReceiptDate() != null ? sr.getReceiptDate().format(RECEIPT_DATE_FORMAT) : "");
                }
            }

            List<WarehouseDAO.ShipmentRecord> recentShipments = warehouseDAO.findRecentShipments(RECENT_HISTORY_LIMIT);
            if (recentShipments != null) {
                for (WarehouseDAO.ShipmentRecord sh : recentShipments) {
                    shipmentDates.put(sh.getOrderId(),
                            sh.getCreatedDate() != null ? sh.getCreatedDate().format(DATETIME_FORMAT) : "");
                }
            }

            List<StockAudit> recentAudits = warehouseDAO.findRecentAudits(RECENT_HISTORY_LIMIT);
            if (recentAudits != null) {
                for (StockAudit a : recentAudits) {
                    auditDates.put(a.getAuditId(),
                            a.getCreatedDate() != null ? a.getCreatedDate().format(DATETIME_FORMAT) : "");
                }
            }

            request.setAttribute("stats", stats != null ? stats : Collections.emptyMap());
            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("products", products != null ? products : Collections.emptyList());
            request.setAttribute("categories", categories != null ? categories : Collections.emptyList());
            request.setAttribute("suppliers", suppliers != null ? suppliers : Collections.emptyList());
            request.setAttribute("recentReceipts", recentReceipts != null ? recentReceipts : Collections.emptyList());
            request.setAttribute("recentShipments", recentShipments != null ? recentShipments : Collections.emptyList());
            request.setAttribute("recentAudits", recentAudits != null ? recentAudits : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai WarehouseServlet (doGet)", e);
            request.setAttribute("stats", Collections.emptyMap());
            request.setAttribute("totalItems", 0L);
            request.setAttribute("totalPages", 0);
            request.setAttribute("currentPage", 1);
            request.setAttribute("products", Collections.emptyList());
            request.setAttribute("categories", Collections.emptyList());
            request.setAttribute("suppliers", Collections.emptyList());
            request.setAttribute("recentReceipts", Collections.emptyList());
            request.setAttribute("recentShipments", Collections.emptyList());
            request.setAttribute("recentAudits", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải thông tin kho.");
            }
        }

        request.setAttribute("receiptDates", receiptDates);
        request.setAttribute("shipmentDates", shipmentDates);
        request.setAttribute("auditDates", auditDates);
        request.getRequestDispatcher(WAREHOUSE_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireWarehouseOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        String ctx = request.getContextPath();
        HttpSession session = request.getSession(true);
        String action = trimParam(request.getParameter("action")).toLowerCase(Locale.ROOT);
        Integer productId = parsePositiveInt(request.getParameter("productId"));

        if (productId == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Mã sản phẩm không hợp lệ.");
            response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
            return;
        }

        try {
            if ("audit_stock".equals(action)) {
                Integer actualQty = parseNonNegativeInt(request.getParameter("actualQuantity"), WarehouseDAO.MAX_AUDIT_QUANTITY);
                if (actualQty == null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Số lượng tồn thực tế phải là số nguyên không âm (0 đến " + WarehouseDAO.MAX_AUDIT_QUANTITY + ").");
                    response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
                    return;
                }
                String note = trimParam(request.getParameter("note"));
                if (note.length() > WarehouseDAO.MAX_AUDIT_NOTE_LENGTH) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Ghi chú kiểm kê không được vượt quá " + WarehouseDAO.MAX_AUDIT_NOTE_LENGTH + " ký tự.");
                    response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
                    return;
                }

                int auditId = warehouseDAO.auditStock(productId, actualQty, currentUser.getUserId(), note);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã ghi nhận kiểm kê #" + auditId + " cho sản phẩm #" + productId + " (tồn thực tế: " + actualQty + ").");
                response.sendRedirect(ctx + "/staff/warehouse?message=audited");
                return;
            }

            Integer quantity = parseQuantity(request.getParameter("quantity"));
            if (quantity == null) {
                session.setAttribute(SESSION_FLASH_ERROR_KEY,
                        "Số lượng phải là số nguyên từ 1 đến " + WarehouseDAO.MAX_ADJUST_QUANTITY + ".");
                response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
                return;
            }

            if ("restock".equals(action) || "import".equals(action)) {
                String supplierRaw = trimParam(request.getParameter("supplierId"));
                Integer supplierId = null;
                if (!supplierRaw.isEmpty()) {
                    supplierId = parsePositiveInt(supplierRaw);
                    if (supplierId == null) {
                        session.setAttribute(SESSION_FLASH_ERROR_KEY, "Nhà cung cấp không hợp lệ.");
                        response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
                        return;
                    }
                }

                String importPriceRaw = trimParam(request.getParameter("importPrice"));
                BigDecimal importPrice = null;
                if (!importPriceRaw.isEmpty()) {
                    importPrice = parseValidPrice(importPriceRaw);
                    if (importPrice == null) {
                        session.setAttribute(SESSION_FLASH_ERROR_KEY,
                                "Giá nhập phải là số nguyên không âm (tối đa 12 chữ số).");
                        response.sendRedirect(ctx + "/staff/warehouse?error=invalid_input");
                        return;
                    }
                }

                int receiptId = warehouseDAO.restockProduct(
                        productId, quantity, currentUser.getUserId(), supplierId, importPrice);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã nhập thêm +" + quantity + " đơn vị vào kho (Phiếu nhập #" + receiptId + ").");
                response.sendRedirect(ctx + "/staff/warehouse?message=restocked");
            } else if ("adjust_down".equals(action) || "export".equals(action)) {
                warehouseDAO.adjustStockDown(productId, quantity);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã giảm -" + quantity + " đơn vị tồn kho thành công.");
                response.sendRedirect(ctx + "/staff/warehouse?message=adjusted");
            } else {
                session.setAttribute(SESSION_FLASH_ERROR_KEY, "Thao tác kho không hợp lệ.");
                response.sendRedirect(ctx + "/staff/warehouse?error=invalid_action");
            }
        } catch (WarehouseDAO.WarehouseBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
            response.sendRedirect(ctx + "/staff/warehouse?error=business");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai WarehouseServlet (doPost: " + action + ")", e);
            response.sendRedirect(ctx + "/staff/warehouse?error=system_error");
        }
    }

    private User requireWarehouseOrAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return null;
        }
        String role = currentUser.getRoleName();
        if (!AuthFilter.ROLE_ADMIN.equals(role) && !AuthFilter.ROLE_WAREHOUSE.equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
            return null;
        }
        return currentUser;
    }

    private void consumeFlashMessages(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object flashError = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (flashError != null) {
            request.setAttribute("error", flashError.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
        Object flashSuccess = session.getAttribute(SESSION_FLASH_SUCCESS_KEY);
        if (flashSuccess != null) {
            request.setAttribute("successNotice", flashSuccess.toString());
            session.removeAttribute(SESSION_FLASH_SUCCESS_KEY);
        }
    }

    private String normalizeStockFilter(String raw) {
        String normalized = trimParam(raw).toLowerCase(Locale.ROOT);
        if ("out".equals(normalized) || "low".equals(normalized) || "in".equals(normalized)
                || "out_of_stock".equals(normalized) || "low_stock".equals(normalized) || "in_stock".equals(normalized)) {
            return normalized;
        }
        return "all";
    }

    private Integer parseQuantity(String raw) {
        Integer parsed = parsePositiveInt(raw);
        if (parsed == null || parsed > WarehouseDAO.MAX_ADJUST_QUANTITY) {
            return null;
        }
        return parsed;
    }

    private Integer parseNonNegativeInt(String raw, int max) {
        String trimmed = trimParam(raw);
        if (trimmed.isEmpty() || !trimmed.matches("^\\d{1,9}$")) {
            return null;
        }
        try {
            int val = Integer.parseInt(trimmed);
            return (val >= 0 && val <= max) ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal parseValidPrice(String raw) {
        if (raw == null || !raw.matches("^\\d{1,12}$")) {
            return null;
        }
        try {
            return new BigDecimal(raw);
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

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }
}
