package com.coretech.controller.admin;

import com.coretech.dao.CategoryDAO;
import com.coretech.entity.Category;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

// Xử lý CRUD danh mục sản phẩm 2 cấp trong khu vực Quản trị (/admin/categories)
@WebServlet("/admin/categories")
public class AdminCategoryServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AdminCategoryServlet.class.getName());
    private static final int SQL_SERVER_FK_VIOLATION = 547;
    private static final String CATEGORIES_VIEW = "/WEB-INF/views/admin/categories.jsp";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";
    private static final String FK_DELETE_ERROR_MESSAGE =
            "Không thể xóa danh mục vì đang có danh mục con hoặc sản phẩm liên quan.";

    private final CategoryDAO categoryDAO;

    public AdminCategoryServlet() {
        this(new CategoryDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub/mock DAO
    AdminCategoryServlet(CategoryDAO categoryDAO) {
        this.categoryDAO = categoryDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = trimParam(request.getParameter("action"));
        request.setAttribute("formMode", "create");

        if ("edit".equals(action)) {
            Integer id = parsePositiveInt(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("error", "Không tìm thấy danh mục cần sửa.");
            } else {
                try {
                    Category category = categoryDAO.findById(id);
                    if (category == null) {
                        request.setAttribute("error", "Không tìm thấy danh mục cần sửa.");
                    } else {
                        request.setAttribute("formMode", "edit");
                        request.setAttribute("formCategoryId", category.getCategoryId());
                        request.setAttribute("formCategoryName", category.getCategoryName());
                        request.setAttribute("formParentId",
                                category.getParentId() != null ? String.valueOf(category.getParentId()) : "");
                        request.setAttribute("formHasChildren", category.getChildCount() > 0);
                    }
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminCategoryServlet (doGet edit)", e);
                    request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
                }
            }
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
        } else if ("delete".equals(action)) {
            handleDelete(request, response);
        } else {
            request.setAttribute("formMode", "create");
            request.setAttribute("error", "Thao tác không hợp lệ.");
            loadListAndForward(request, response);
        }
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String categoryName = trimParam(request.getParameter("category_name"));
        String parentIdRaw = trimParam(request.getParameter("parent_id"));

        if (categoryName.length() < 2 || categoryName.length() > 100) {
            forwardCreateError(request, response, categoryName, parentIdRaw,
                    "Tên danh mục phải từ 2 đến 100 ký tự.");
            return;
        }

        try {
            if (categoryDAO.existsByName(categoryName, null)) {
                forwardCreateError(request, response, categoryName, parentIdRaw,
                        "Tên danh mục đã tồn tại, vui lòng chọn tên khác.");
                return;
            }

            Integer parentId = null;
            if (!parentIdRaw.isEmpty()) {
                parentId = parsePositiveInt(parentIdRaw);
                if (parentId == null || !categoryDAO.isRootCategory(parentId)) {
                    forwardCreateError(request, response, categoryName, parentIdRaw,
                            "Danh mục cha không hợp lệ (chỉ được chọn danh mục gốc).");
                    return;
                }
            }

            Category category = new Category();
            category.setCategoryName(categoryName);
            category.setParentId(parentId);

            int newId = categoryDAO.insert(category);
            if (newId <= 0) {
                forwardCreateError(request, response, categoryName, parentIdRaw, SYSTEM_ERROR_MESSAGE);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/categories?message=created");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminCategoryServlet (create)", e);
            forwardCreateError(request, response, categoryName, parentIdRaw, SYSTEM_ERROR_MESSAGE);
        }
    }

    private void handleUpdate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String categoryIdRaw = trimParam(request.getParameter("category_id"));
        String categoryName = trimParam(request.getParameter("category_name"));
        String parentIdRaw = trimParam(request.getParameter("parent_id"));

        Integer categoryId = parsePositiveInt(categoryIdRaw);
        if (categoryId == null) {
            request.setAttribute("formMode", "create");
            request.setAttribute("error", "Danh mục không tồn tại.");
            loadListAndForward(request, response);
            return;
        }

        boolean hasChildren = false;
        try {
            Category existing = categoryDAO.findById(categoryId);
            if (existing == null) {
                request.setAttribute("formMode", "create");
                request.setAttribute("error", "Danh mục không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            hasChildren = categoryDAO.countChildren(categoryId) > 0;

            if (categoryName.length() < 2 || categoryName.length() > 100) {
                forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                        "Tên danh mục phải từ 2 đến 100 ký tự.");
                return;
            }

            if (categoryDAO.existsByName(categoryName, categoryId)) {
                forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                        "Tên danh mục đã tồn tại, vui lòng chọn tên khác.");
                return;
            }

            Integer parentId = null;
            if (!parentIdRaw.isEmpty()) {
                parentId = parsePositiveInt(parentIdRaw);
                if (parentId == null) {
                    forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                            "Danh mục cha không hợp lệ (chỉ được chọn danh mục gốc).");
                    return;
                }
                if (parentId.intValue() == categoryId.intValue()) {
                    forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                            "Không thể chọn chính danh mục này làm danh mục cha.");
                    return;
                }
                if (!categoryDAO.isRootCategory(parentId)) {
                    forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                            "Danh mục cha không hợp lệ (chỉ được chọn danh mục gốc).");
                    return;
                }
                if (hasChildren) {
                    forwardEditError(request, response, categoryId, categoryName, parentIdRaw, true,
                            "Danh mục này đang có danh mục con, không thể chuyển thành danh mục con của mục khác.");
                    return;
                }
            }

            Category updated = new Category(categoryId, parentId, categoryName);
            boolean ok = categoryDAO.update(updated);
            if (!ok) {
                request.setAttribute("formMode", "create");
                request.setAttribute("error", "Danh mục không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/categories?message=updated");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminCategoryServlet (update)", e);
            forwardEditError(request, response, categoryId, categoryName, parentIdRaw, hasChildren,
                    SYSTEM_ERROR_MESSAGE);
        }
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        Integer categoryId = parsePositiveInt(request.getParameter("category_id"));
        if (categoryId == null) {
            request.setAttribute("error", "Không tìm thấy danh mục cần xóa.");
            loadListAndForward(request, response);
            return;
        }

        try {
            Category existing = categoryDAO.findById(categoryId);
            if (existing == null) {
                request.setAttribute("error", "Không tìm thấy danh mục cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            int childCount = categoryDAO.countChildren(categoryId);
            int productCount = categoryDAO.countProducts(categoryId);
            if (childCount > 0 || productCount > 0) {
                request.setAttribute("error", buildDeleteConstraintMessage(childCount, productCount));
                loadListAndForward(request, response);
                return;
            }

            boolean deleted = categoryDAO.delete(categoryId);
            if (!deleted) {
                request.setAttribute("error", "Không tìm thấy danh mục cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/categories?message=deleted");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminCategoryServlet (delete)", e);
            if (isSqlForeignKeyViolation(e)) {
                request.setAttribute("error", FK_DELETE_ERROR_MESSAGE);
            } else {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
            loadListAndForward(request, response);
        }
    }

    private void forwardCreateError(HttpServletRequest request, HttpServletResponse response,
                                    String categoryName, String parentIdRaw, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("formMode", "create");
        request.setAttribute("formCategoryName", categoryName);
        request.setAttribute("formParentId", parentIdRaw);
        request.setAttribute("error", errorMessage);
        loadListAndForward(request, response);
    }

    private void forwardEditError(HttpServletRequest request, HttpServletResponse response,
                                  int categoryId, String categoryName, String parentIdRaw,
                                  boolean hasChildren, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("formMode", "edit");
        request.setAttribute("formCategoryId", categoryId);
        request.setAttribute("formCategoryName", categoryName);
        request.setAttribute("formParentId", parentIdRaw);
        request.setAttribute("formHasChildren", hasChildren);
        request.setAttribute("error", errorMessage);
        loadListAndForward(request, response);
    }

    // Nạp danh sách danh mục và danh mục gốc an toàn, không văng HTTP 500 nếu CSDL gặp sự cố
    private void loadListAndForward(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            List<Category> categories = categoryDAO.findAll();
            List<Category> rootCategories = categoryDAO.findRootCategories();
            request.setAttribute("categories", categories != null ? categories : Collections.emptyList());
            request.setAttribute("rootCategories", rootCategories != null ? rootCategories : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminCategoryServlet (loadList)", e);
            request.setAttribute("categories", Collections.emptyList());
            request.setAttribute("rootCategories", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
        }
        request.getRequestDispatcher(CATEGORIES_VIEW).forward(request, response);
    }

    // Duyệt chuỗi ngoại lệ để phát hiện lỗi ràng buộc khóa ngoại SQL Server (mã 547)
    private boolean isSqlForeignKeyViolation(Throwable throwable) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 15) {
            if (current instanceof SQLException) {
                SQLException sqlEx = (SQLException) current;
                if (sqlEx.getErrorCode() == SQL_SERVER_FK_VIOLATION) {
                    return true;
                }
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }

    private String buildDeleteConstraintMessage(int childCount, int productCount) {
        if (childCount > 0 && productCount > 0) {
            return "Không thể xóa danh mục đang có " + childCount + " danh mục con và " + productCount + " sản phẩm.";
        }
        if (childCount > 0) {
            return "Không thể xóa danh mục đang có " + childCount + " danh mục con.";
        }
        return "Không thể xóa danh mục đang có " + productCount + " sản phẩm.";
    }

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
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
}
