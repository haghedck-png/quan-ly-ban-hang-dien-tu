package com.coretech.controller.admin;

import com.coretech.dao.SupplierDAO;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/admin/suppliers")
public class AdminSupplierServlet extends HttpServlet {

    public static final String SESSION_FLASH_SUCCESS_KEY = "adminSupplierFlashSuccess";
    public static final String SESSION_FLASH_ERROR_KEY = "adminSupplierFlashError";

    private static final String SUPPLIERS_VIEW = "/WEB-INF/views/admin/suppliers.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final Logger LOGGER = Logger.getLogger(AdminSupplierServlet.class.getName());

    private final SupplierDAO supplierDAO;

    public AdminSupplierServlet() {
        this(new SupplierDAO());
    }

    AdminSupplierServlet(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlashMessages(session, request);

        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        request.setAttribute("filterKeyword", keyword);

        Supplier editingSupplier = null;
        try {
            List<Supplier> suppliers = supplierDAO.findAll(keyword);
            request.setAttribute("suppliers", suppliers != null ? suppliers : Collections.emptyList());

            Integer editId = parsePositiveInt(request.getParameter("editId"));
            if (editId != null) {
                editingSupplier = supplierDAO.findById(editId);
                if (editingSupplier == null && request.getAttribute("error") == null) {
                    request.setAttribute("error", "Không tìm thấy nhà cung cấp #" + editId + " để chỉnh sửa.");
                }
            }
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai AdminSupplierServlet (doGet)", e);
            request.setAttribute("suppliers", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận khi tải danh sách nhà cung cấp.");
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai AdminSupplierServlet (doGet)", e);
            request.setAttribute("suppliers", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận khi tải danh sách nhà cung cấp.");
            }
        }

        request.setAttribute("editingSupplier", editingSupplier);
        request.getRequestDispatcher(SUPPLIERS_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) {
            return;
        }

        String ctx = request.getContextPath();
        HttpSession session = request.getSession(true);
        String action = trimParam(request.getParameter("action")).toLowerCase(Locale.ROOT);

        try {
            if ("create".equals(action)) {
                String name = trimParam(request.getParameter("supplierName"));
                String contact = trimParam(request.getParameter("contactInfo"));
                BigDecimal debt = parseDebtAmount(request.getParameter("debtAmount"));
                if (debt == null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Công nợ phải là số nguyên không âm (tối đa 14 chữ số).");
                    response.sendRedirect(ctx + "/admin/suppliers");
                    return;
                }
                int id = supplierDAO.create(name, contact, debt);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã thêm nhà cung cấp mới #" + id + " (" + name + ").");
            } else if ("update".equals(action)) {
                Integer supplierId = parsePositiveInt(request.getParameter("supplierId"));
                if (supplierId == null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY, "Mã nhà cung cấp không hợp lệ.");
                    response.sendRedirect(ctx + "/admin/suppliers");
                    return;
                }
                String name = trimParam(request.getParameter("supplierName"));
                String contact = trimParam(request.getParameter("contactInfo"));
                BigDecimal debt = parseDebtAmount(request.getParameter("debtAmount"));
                if (debt == null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Công nợ phải là số nguyên không âm (tối đa 14 chữ số).");
                    response.sendRedirect(ctx + "/admin/suppliers?editId=" + supplierId);
                    return;
                }
                supplierDAO.update(supplierId, name, contact, debt);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã cập nhật nhà cung cấp #" + supplierId + " thành công.");
            } else if ("delete".equals(action)) {
                Integer supplierId = parsePositiveInt(request.getParameter("supplierId"));
                if (supplierId == null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY, "Mã nhà cung cấp cần xóa không hợp lệ.");
                    response.sendRedirect(ctx + "/admin/suppliers");
                    return;
                }
                supplierDAO.delete(supplierId);
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                        "Đã xóa nhà cung cấp #" + supplierId + " thành công.");
            } else {
                session.setAttribute(SESSION_FLASH_ERROR_KEY, "Thao tác yêu cầu không hợp lệ.");
            }
        } catch (SupplierDAO.SupplierBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai AdminSupplierServlet (doPost: " + action + ")", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Không thể lưu thay đổi nhà cung cấp do ràng buộc dữ liệu, vui lòng kiểm tra lại.");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai AdminSupplierServlet (doPost: " + action + ")", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận khi xử lý nhà cung cấp, vui lòng thử lại sau.");
        }

        response.sendRedirect(ctx + "/admin/suppliers");
    }

    private User requireAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return null;
        }
        if (!AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName())) {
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
        Object err = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (err != null) {
            request.setAttribute("error", err.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
        Object ok = session.getAttribute(SESSION_FLASH_SUCCESS_KEY);
        if (ok != null) {
            request.setAttribute("successNotice", ok.toString());
            session.removeAttribute(SESSION_FLASH_SUCCESS_KEY);
        }
    }

    private BigDecimal parseDebtAmount(String raw) {
        String trimmed = trimParam(raw);
        if (trimmed.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (!trimmed.matches("^\\d{1,14}$")) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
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
            int val = Integer.parseInt(trimmed);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trimParam(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
