package com.coretech.controller.admin;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

// Xử lý CRUD người dùng, phân quyền, khóa/mở khóa, lọc và phân trang trong khu vực Quản trị (/admin/users)
@WebServlet("/admin/users")
public class AdminUserServlet extends HttpServlet {

    public static final List<String> ALLOWED_ROLES = List.of(
            "ADMIN", "SALES", "WAREHOUSE", "TECHNICAL", "CUSTOMER"
    );

    private static final Logger LOGGER = Logger.getLogger(AdminUserServlet.class.getName());
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final int SQL_SERVER_FK_VIOLATION = 547;
    private static final int SQL_SERVER_UNIQUE_KEY = 2627;
    private static final int SQL_SERVER_UNIQUE_INDEX = 2601;

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?\\d{9,15}$");

    private static final String USERS_VIEW = "/WEB-INF/views/admin/users.jsp";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";
    private static final String DUPLICATE_USERNAME_MESSAGE =
            "Tên đăng nhập đã tồn tại, vui lòng chọn tên khác.";
    private static final String DUPLICATE_EMAIL_MESSAGE =
            "Email này đã được sử dụng, vui lòng dùng email khác.";
    private static final String FK_DELETE_FALLBACK_MESSAGE =
            "Không thể xóa người dùng vì đang có dữ liệu liên quan (đơn hàng, đánh giá, bảo hành hoặc phiếu nhập kho). Hãy dùng nút \"Khóa\" để vô hiệu hóa tài khoản.";

    private final UserDAO userDAO;

    public AdminUserServlet() {
        this(new UserDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub DAO
    AdminUserServlet(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = trimParam(request.getParameter("action"));
        setDefaultCreateFormAttributes(request);

        if ("edit".equals(action)) {
            Integer id = parsePositiveInt(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("error", "Không tìm thấy người dùng cần sửa.");
            } else {
                try {
                    User user = userDAO.findById(id);
                    if (user == null) {
                        request.setAttribute("error", "Không tìm thấy người dùng cần sửa.");
                    } else {
                        populateEditFormAttributes(request, user);
                    }
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (doGet edit)", e);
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
        } else if ("toggle".equals(action)) {
            handleToggle(request, response);
        } else if ("delete".equals(action)) {
            handleDelete(request, response);
        } else {
            setDefaultCreateFormAttributes(request);
            request.setAttribute("error", "Thao tác không hợp lệ.");
            loadListAndForward(request, response);
        }
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = trimParam(request.getParameter("username"));
        String fullname = trimParam(request.getParameter("fullname"));
        String email = trimParam(request.getParameter("email"));
        String phoneRaw = trimParam(request.getParameter("phone"));
        String roleName = normalizeAllowedRole(request.getParameter("role"));
        String password = request.getParameter("password");
        boolean isActive = parseCheckbox(request.getParameter("is_active"));

        try {
            // 1. Validate username (3–50 ký tự, chỉ gồm chữ/số/gạch dưới)
            if (username.length() < 3 || username.length() > 50 || !USERNAME_PATTERN.matcher(username).matches()) {
                forwardFormError(request, response, "create", null,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        "Tên đăng nhập từ 3 đến 50 ký tự, chỉ gồm chữ cái, chữ số và dấu gạch dưới.");
                return;
            }
            if (userDAO.existsByUsername(username, null)) {
                forwardFormError(request, response, "create", null,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        DUPLICATE_USERNAME_MESSAGE);
                return;
            }

            // 2. Validate mật khẩu bắt buộc khi tạo mới (6–50 ký tự, không trim)
            if (password == null || password.length() < 6 || password.length() > 50) {
                forwardFormError(request, response, "create", null,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        "Mật khẩu phải từ 6 đến 50 ký tự.");
                return;
            }

            // 3. Validate các trường chung (fullname, email, phone, role)
            User validUser = validateCommonUserFields(
                    request, response, "create", null,
                    username, fullname, email, phoneRaw, roleName, isActive);
            if (validUser == null) {
                return;
            }
            validUser.setUsername(username);
            validUser.setPassword(PasswordUtil.hashPassword(password));

            int newId = userDAO.insertByAdmin(validUser);
            if (newId <= 0) {
                forwardFormError(request, response, "create", null,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        SYSTEM_ERROR_MESSAGE);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/users?message=created");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (create)", e);
            String msg = resolveUniqueOrSystemError(e, username, email, null);
            forwardFormError(request, response, "create", null,
                    username, fullname, email, phoneRaw, roleName, isActive, msg);
        }
    }

    private void handleUpdate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer userId = parsePositiveInt(request.getParameter("user_id"));
        String fullname = trimParam(request.getParameter("fullname"));
        String email = trimParam(request.getParameter("email"));
        String phoneRaw = trimParam(request.getParameter("phone"));
        String roleName = normalizeAllowedRole(request.getParameter("role"));
        String password = request.getParameter("password");
        boolean isActive = parseCheckbox(request.getParameter("is_active"));

        if (userId == null) {
            setDefaultCreateFormAttributes(request);
            request.setAttribute("error", "Người dùng không tồn tại.");
            loadListAndForward(request, response);
            return;
        }

        try {
            User existing = userDAO.findById(userId);
            if (existing == null) {
                setDefaultCreateFormAttributes(request);
                request.setAttribute("error", "Người dùng không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            // Bảo vệ chống tự hạ vai trò ADMIN hoặc tự khóa tài khoản đang đăng nhập
            User currentUser = getCurrentUser(request);
            boolean isSelf = (currentUser != null && currentUser.getUserId() == userId);
            if (isSelf) {
                if (!"ADMIN".equals(roleName)) {
                    forwardFormError(request, response, "edit", userId,
                            existing.getUsername(), fullname, email, phoneRaw, "ADMIN", true,
                            "Không thể tự hạ vai trò ADMIN của tài khoản đang đăng nhập.");
                    return;
                }
                if (!isActive) {
                    forwardFormError(request, response, "edit", userId,
                            existing.getUsername(), fullname, email, phoneRaw, "ADMIN", true,
                            "Không thể tự khóa tài khoản quản trị đang đăng nhập.");
                    return;
                }
            }

            // Validate mật khẩu mới nếu Admin có nhập (để trống thì giữ nguyên hash cũ)
            String hashedNewPassword = null;
            if (password != null && !password.isEmpty()) {
                if (password.length() < 6 || password.length() > 50) {
                    forwardFormError(request, response, "edit", userId,
                            existing.getUsername(), fullname, email, phoneRaw, roleName, isActive,
                            "Mật khẩu mới phải từ 6 đến 50 ký tự (hoặc để trống để giữ nguyên mật khẩu cũ).");
                    return;
                }
                hashedNewPassword = PasswordUtil.hashPassword(password);
            }

            User validUser = validateCommonUserFields(
                    request, response, "edit", userId,
                    existing.getUsername(), fullname, email, phoneRaw, roleName, isActive);
            if (validUser == null) {
                return;
            }
            validUser.setUserId(userId);
            validUser.setUsername(existing.getUsername());
            validUser.setPassword(hashedNewPassword);

            boolean updated = userDAO.updateByAdmin(validUser);
            if (!updated) {
                setDefaultCreateFormAttributes(request);
                request.setAttribute("error", "Người dùng không tồn tại.");
                loadListAndForward(request, response);
                return;
            }

            // Đồng bộ thông tin hiển thị trong session nếu Admin tự cập nhật hồ sơ của mình
            if (isSelf && currentUser != null) {
                currentUser.setFullname(validUser.getFullname());
                currentUser.setEmail(validUser.getEmail());
                currentUser.setPhone(validUser.getPhone());
            }

            response.sendRedirect(request.getContextPath() + "/admin/users?message=updated");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (update)", e);
            String msg = resolveUniqueOrSystemError(e, null, email, userId);
            forwardFormError(request, response, "edit", userId,
                    trimParam(request.getParameter("username")), fullname, email, phoneRaw, roleName, isActive, msg);
        }
    }

    private void handleToggle(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setDefaultCreateFormAttributes(request);
        Integer userId = parsePositiveInt(request.getParameter("user_id"));
        if (userId == null) {
            request.setAttribute("error", "Không tìm thấy người dùng cần cập nhật trạng thái.");
            loadListAndForward(request, response);
            return;
        }

        User currentUser = getCurrentUser(request);
        if (currentUser != null && currentUser.getUserId() == userId) {
            request.setAttribute("error", "Không thể tự khóa tài khoản quản trị đang đăng nhập.");
            loadListAndForward(request, response);
            return;
        }

        try {
            User existing = userDAO.findById(userId);
            if (existing == null) {
                request.setAttribute("error", "Không tìm thấy người dùng cần cập nhật trạng thái.");
                loadListAndForward(request, response);
                return;
            }

            boolean ok = userDAO.toggleActive(userId, !existing.isIsActive());
            if (!ok) {
                request.setAttribute("error", "Không tìm thấy người dùng cần cập nhật trạng thái.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/users?message=toggled");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (toggle)", e);
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            loadListAndForward(request, response);
        }
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setDefaultCreateFormAttributes(request);
        Integer userId = parsePositiveInt(request.getParameter("user_id"));
        if (userId == null) {
            request.setAttribute("error", "Không tìm thấy người dùng cần xóa.");
            loadListAndForward(request, response);
            return;
        }

        User currentUser = getCurrentUser(request);
        if (currentUser != null && currentUser.getUserId() == userId) {
            request.setAttribute("error", "Không thể tự xóa tài khoản quản trị đang đăng nhập.");
            loadListAndForward(request, response);
            return;
        }

        try {
            User existing = userDAO.findById(userId);
            if (existing == null) {
                request.setAttribute("error", "Không tìm thấy người dùng cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            int orderCount = userDAO.countOrders(userId);
            int reviewCount = userDAO.countReviews(userId);
            int warrantyCount = userDAO.countWarrantyRequests(userId);
            int receiptCount = userDAO.countStockReceipts(userId);

            if (orderCount > 0 || reviewCount > 0 || warrantyCount > 0 || receiptCount > 0) {
                request.setAttribute("error",
                        buildDeleteConstraintMessage(orderCount, reviewCount, warrantyCount, receiptCount));
                loadListAndForward(request, response);
                return;
            }

            boolean deleted = userDAO.delete(userId);
            if (!deleted) {
                request.setAttribute("error", "Không tìm thấy người dùng cần xóa.");
                loadListAndForward(request, response);
                return;
            }

            response.sendRedirect(request.getContextPath() + "/admin/users?message=deleted");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (delete)", e);
            if (hasSqlErrorCode(e, SQL_SERVER_FK_VIOLATION)) {
                request.setAttribute("error", FK_DELETE_FALLBACK_MESSAGE);
            } else {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
            loadListAndForward(request, response);
        }
    }

    // Validate các trường chung (fullname, email, phone, role) cho cả create và update
    private User validateCommonUserFields(HttpServletRequest request, HttpServletResponse response,
                                          String formMode, Integer excludeUserId,
                                          String username, String fullname, String email,
                                          String phoneRaw, String roleName, boolean isActive)
            throws ServletException, IOException {
        if (fullname.length() < 2 || fullname.length() > 100) {
            forwardFormError(request, response, formMode, excludeUserId,
                    username, fullname, email, phoneRaw, roleName, isActive,
                    "Họ và tên phải từ 2 đến 100 ký tự.");
            return null;
        }

        if (!email.isEmpty()) {
            if (email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches()) {
                forwardFormError(request, response, formMode, excludeUserId,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        "Email không hợp lệ hoặc vượt quá 100 ký tự.");
                return null;
            }
            if (userDAO.existsByEmail(email, excludeUserId)) {
                forwardFormError(request, response, formMode, excludeUserId,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        DUPLICATE_EMAIL_MESSAGE);
                return null;
            }
        }

        String normalizedPhone = "";
        if (!phoneRaw.isEmpty()) {
            normalizedPhone = phoneRaw.replaceAll("\\s+", "");
            if (normalizedPhone.length() > 15 || !PHONE_PATTERN.matcher(normalizedPhone).matches()) {
                forwardFormError(request, response, formMode, excludeUserId,
                        username, fullname, email, phoneRaw, roleName, isActive,
                        "Số điện thoại không hợp lệ (gồm 9 đến 15 chữ số, ví dụ: 0901234567).");
                return null;
            }
        }

        if (roleName == null) {
            forwardFormError(request, response, formMode, excludeUserId,
                    username, fullname, email, phoneRaw, "", isActive,
                    "Vai trò được chọn không hợp lệ.");
            return null;
        }

        User user = new User();
        user.setFullname(fullname);
        user.setEmail(email.isEmpty() ? null : email);
        user.setPhone(normalizedPhone.isEmpty() ? null : normalizedPhone);
        user.setRoleName(roleName);
        user.setIsActive(isActive);
        return user;
    }

    private void setDefaultCreateFormAttributes(HttpServletRequest request) {
        request.setAttribute("formMode", "create");
        request.setAttribute("formRoleName", "CUSTOMER");
        request.setAttribute("formIsActive", true);
    }

    private void populateEditFormAttributes(HttpServletRequest request, User user) {
        request.setAttribute("formMode", "edit");
        request.setAttribute("formUserId", user.getUserId());
        request.setAttribute("formUsername", user.getUsername());
        request.setAttribute("formFullname", user.getFullname());
        request.setAttribute("formEmail", user.getEmail() != null ? user.getEmail() : "");
        request.setAttribute("formPhone", user.getPhone() != null ? user.getPhone() : "");
        request.setAttribute("formRoleName", user.getRoleName());
        request.setAttribute("formIsActive", user.isIsActive());
    }

    private void forwardFormError(HttpServletRequest request, HttpServletResponse response,
                                  String formMode, Integer userId,
                                  String username, String fullname, String email,
                                  String phone, String roleName, boolean isActive,
                                  String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("formMode", formMode);
        if (userId != null) {
            request.setAttribute("formUserId", userId);
        }
        request.setAttribute("formUsername", username != null ? username : "");
        request.setAttribute("formFullname", fullname != null ? fullname : "");
        request.setAttribute("formEmail", email != null ? email : "");
        request.setAttribute("formPhone", phone != null ? phone : "");
        request.setAttribute("formRoleName", roleName != null ? roleName : "");
        request.setAttribute("formIsActive", isActive);
        request.setAttribute("error", errorMessage);
        loadListAndForward(request, response);
    }

    // Nạp danh sách người dùng theo bộ lọc & phân trang (pageSize = 10, keyword <= 100 ký tự)
    private void loadListAndForward(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        String filterRole = normalizeAllowedRole(request.getParameter("role"));
        String filterStatus = normalizeStatus(request.getParameter("status"));
        Boolean isActiveFilter = resolveActiveFilter(filterStatus);
        int currentPage = parsePage(request.getParameter("page"));

        request.setAttribute("roles", ALLOWED_ROLES);
        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterRole", filterRole != null ? filterRole : "");
        request.setAttribute("filterStatus", filterStatus);
        request.setAttribute("pageSize", PAGE_SIZE);

        try {
            long totalItems = userDAO.countFiltered(keyword, filterRole, isActiveFilter);
            int totalPages;
            List<User> users;
            if (totalItems == 0) {
                totalPages = 0;
                currentPage = 1;
                users = Collections.emptyList();
            } else {
                totalPages = (int) Math.ceil((double) totalItems / PAGE_SIZE);
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                users = userDAO.findFiltered(keyword, filterRole, isActiveFilter, currentPage, PAGE_SIZE);
            }

            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("users", users != null ? users : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminUserServlet (loadList)", e);
            request.setAttribute("totalItems", 0L);
            request.setAttribute("totalPages", 0);
            request.setAttribute("currentPage", 1);
            request.setAttribute("users", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
        }

        request.getRequestDispatcher(USERS_VIEW).forward(request, response);
    }

    private String buildDeleteConstraintMessage(int orderCount, int reviewCount,
                                                int warrantyCount, int receiptCount) {
        List<String> parts = new ArrayList<>(4);
        if (orderCount > 0) {
            parts.add(orderCount + " đơn hàng");
        }
        if (reviewCount > 0) {
            parts.add(reviewCount + " đánh giá");
        }
        if (warrantyCount > 0) {
            parts.add(warrantyCount + " yêu cầu bảo hành/đổi trả");
        }
        if (receiptCount > 0) {
            parts.add(receiptCount + " phiếu nhập kho");
        }
        return "Không thể xóa tài khoản vì đang liên kết với " + String.join(", ", parts)
                + ". Hãy dùng nút \"Khóa\" để vô hiệu hóa tài khoản.";
    }

    private String resolveUniqueOrSystemError(Throwable throwable, String username,
                                              String email, Integer excludeUserId) {
        if (!hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_KEY)
                && !hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_INDEX)) {
            return SYSTEM_ERROR_MESSAGE;
        }
        String sqlMsg = extractSqlMessage(throwable);
        if (sqlMsg != null && sqlMsg.toLowerCase(Locale.ROOT).contains("ux_users_email")) {
            return DUPLICATE_EMAIL_MESSAGE;
        }
        try {
            if (username != null && !username.isEmpty() && userDAO.existsByUsername(username, excludeUserId)) {
                return DUPLICATE_USERNAME_MESSAGE;
            }
            if (email != null && !email.isEmpty() && userDAO.existsByEmail(email, excludeUserId)) {
                return DUPLICATE_EMAIL_MESSAGE;
            }
        } catch (RuntimeException ignored) {
            // Bỏ qua nếu kiểm tra lại thất bại
        }
        return "Tên đăng nhập hoặc email đã được sử dụng, vui lòng kiểm tra lại.";
    }

    private boolean hasSqlErrorCode(Throwable throwable, int targetCode) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 15) {
            if (current instanceof SQLException sqlEx && sqlEx.getErrorCode() == targetCode) {
                return true;
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }

    private String extractSqlMessage(Throwable throwable) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 15) {
            if (current instanceof SQLException sqlEx) {
                return sqlEx.getMessage();
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
            depth++;
        }
        return null;
    }

    private User getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return (session != null) ? (User) session.getAttribute("currentUser") : null;
    }

    private String normalizeAllowedRole(String raw) {
        String upper = trimParam(raw).toUpperCase(Locale.ROOT);
        return ALLOWED_ROLES.contains(upper) ? upper : null;
    }

    private String normalizeStatus(String raw) {
        String normalized = trimParam(raw).toLowerCase(Locale.ROOT);
        if ("active".equals(normalized) || "inactive".equals(normalized)) {
            return normalized;
        }
        return "all";
    }

    private Boolean resolveActiveFilter(String status) {
        if ("active".equals(status)) {
            return Boolean.TRUE;
        }
        if ("inactive".equals(status)) {
            return Boolean.FALSE;
        }
        return null;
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
