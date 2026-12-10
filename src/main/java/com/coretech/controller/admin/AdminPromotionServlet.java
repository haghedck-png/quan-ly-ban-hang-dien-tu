package com.coretech.controller.admin;

import com.coretech.dao.PromotionDAO;
import com.coretech.entity.Promotion;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller quản lý mã giảm giá / voucher phía Quản trị (/admin/promotions — chỉ ADMIN)
@WebServlet("/admin/promotions")
public class AdminPromotionServlet extends HttpServlet {

    private static final String PROMOTIONS_VIEW = "/WEB-INF/views/admin/promotions.jsp";
    private static final Logger LOGGER = Logger.getLogger(AdminPromotionServlet.class.getName());
    private static final DateTimeFormatter DISPLAY_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int SQL_SERVER_FK_VIOLATION = 547;
    private static final int SQL_SERVER_UNIQUE_KEY = 2627;
    private static final int SQL_SERVER_UNIQUE_INDEX = 2601;
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";

    private final PromotionDAO promotionDAO;

    public AdminPromotionServlet() {
        this(new PromotionDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub DAO
    AdminPromotionServlet(PromotionDAO promotionDAO) {
        this.promotionDAO = promotionDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setDefaultCreateForm(request);

        String action = trimParam(request.getParameter("action"));
        if ("edit".equals(action)) {
            Integer id = parsePositiveInt(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("error", "Không tìm thấy mã khuyến mãi cần sửa.");
            } else {
                try {
                    Promotion promo = promotionDAO.findById(id);
                    if (promo == null) {
                        request.setAttribute("error", "Không tìm thấy mã khuyến mãi #" + id + ".");
                    } else {
                        populateEditForm(request, promo);
                    }
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminPromotionServlet (doGet edit)", e);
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
            setDefaultCreateForm(request);
            request.setAttribute("error", "Thao tác không hợp lệ.");
            loadListAndForward(request, response);
        }
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String rawCode = trimParam(request.getParameter("code")).toUpperCase(Locale.ROOT);
        String discountType = trimParam(request.getParameter("discount_type")).toUpperCase(Locale.ROOT);
        String rawValue = trimParam(request.getParameter("discount_value"));
        String rawStart = trimParam(request.getParameter("start_date"));
        String rawEnd = trimParam(request.getParameter("end_date"));

        Promotion parsed = parseAndValidateForm(request, response, "create", null,
                rawCode, discountType, rawValue, rawStart, rawEnd);
        if (parsed == null) {
            return;
        }

        try {
            int newId = promotionDAO.insert(parsed);
            if (newId <= 0) {
                forwardFormError(request, response, "create", null,
                        rawCode, discountType, rawValue, rawStart, rawEnd, SYSTEM_ERROR_MESSAGE);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/admin/promotions?message=created");
        } catch (PromotionDAO.PromotionBusinessException e) {
            forwardFormError(request, response, "create", null,
                    rawCode, discountType, rawValue, rawStart, rawEnd, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminPromotionServlet (create)", e);
            String msg = resolveDbErrorMessage(e, rawCode);
            forwardFormError(request, response, "create", null,
                    rawCode, discountType, rawValue, rawStart, rawEnd, msg);
        }
    }

    private void handleUpdate(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer promoId = parsePositiveInt(request.getParameter("promo_id"));
        String rawCode = trimParam(request.getParameter("code")).toUpperCase(Locale.ROOT);
        String discountType = trimParam(request.getParameter("discount_type")).toUpperCase(Locale.ROOT);
        String rawValue = trimParam(request.getParameter("discount_value"));
        String rawStart = trimParam(request.getParameter("start_date"));
        String rawEnd = trimParam(request.getParameter("end_date"));

        if (promoId == null) {
            setDefaultCreateForm(request);
            request.setAttribute("error", "Mã khuyến mãi cần cập nhật không tồn tại.");
            loadListAndForward(request, response);
            return;
        }

        Promotion parsed = parseAndValidateForm(request, response, "edit", promoId,
                rawCode, discountType, rawValue, rawStart, rawEnd);
        if (parsed == null) {
            return;
        }
        parsed.setPromoId(promoId);

        try {
            boolean updated = promotionDAO.update(parsed);
            if (!updated) {
                setDefaultCreateForm(request);
                request.setAttribute("error", "Không tìm thấy mã khuyến mãi #" + promoId + ".");
                loadListAndForward(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/admin/promotions?message=updated");
        } catch (PromotionDAO.PromotionBusinessException e) {
            forwardFormError(request, response, "edit", promoId,
                    rawCode, discountType, rawValue, rawStart, rawEnd, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminPromotionServlet (update)", e);
            String msg = resolveDbErrorMessage(e, rawCode);
            forwardFormError(request, response, "edit", promoId,
                    rawCode, discountType, rawValue, rawStart, rawEnd, msg);
        }
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setDefaultCreateForm(request);
        Integer promoId = parsePositiveInt(request.getParameter("promo_id"));
        if (promoId == null) {
            request.setAttribute("error", "Mã khuyến mãi cần xóa không hợp lệ.");
            loadListAndForward(request, response);
            return;
        }

        try {
            boolean deleted = promotionDAO.delete(promoId);
            if (!deleted) {
                request.setAttribute("error", "Không tìm thấy mã khuyến mãi #" + promoId + ".");
                loadListAndForward(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/admin/promotions?message=deleted");
        } catch (PromotionDAO.PromotionBusinessException e) {
            request.setAttribute("error", e.getMessage());
            loadListAndForward(request, response);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminPromotionServlet (delete)", e);
            if (hasSqlErrorCode(e, SQL_SERVER_FK_VIOLATION)) {
                request.setAttribute("error", "Không thể xóa mã khuyến mãi vì đang được tham chiếu bởi đơn hàng.");
            } else {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
            loadListAndForward(request, response);
        }
    }

    private Promotion parseAndValidateForm(HttpServletRequest request, HttpServletResponse response,
                                           String formMode, Integer promoId,
                                           String rawCode, String discountType, String rawValue,
                                           String rawStart, String rawEnd)
            throws ServletException, IOException {
        BigDecimal parsedValue;
        try {
            if (rawValue.isEmpty()) {
                forwardFormError(request, response, formMode, promoId,
                        rawCode, discountType, rawValue, rawStart, rawEnd,
                        "Vui lòng nhập giá trị giảm giá.");
                return null;
            }
            parsedValue = new BigDecimal(rawValue.replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            forwardFormError(request, response, formMode, promoId,
                    rawCode, discountType, rawValue, rawStart, rawEnd,
                    "Giá trị giảm phải là số nguyên dương hợp lệ.");
            return null;
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            if (rawStart.isEmpty() || rawEnd.isEmpty()) {
                forwardFormError(request, response, formMode, promoId,
                        rawCode, discountType, rawValue, rawStart, rawEnd,
                        "Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
                return null;
            }
            startDate = LocalDate.parse(rawStart);
            endDate = LocalDate.parse(rawEnd);
        } catch (DateTimeParseException e) {
            forwardFormError(request, response, formMode, promoId,
                    rawCode, discountType, rawValue, rawStart, rawEnd,
                    "Định dạng ngày áp dụng không hợp lệ (YYYY-MM-DD).");
            return null;
        }

        Promotion promo = new Promotion();
        promo.setCode(rawCode);
        promo.setDiscountType(discountType);
        promo.setDiscountValue(parsedValue);
        promo.setStartDate(startDate);
        promo.setEndDate(endDate);

        try {
            PromotionDAO.validatePromotionInput(promo);
        } catch (PromotionDAO.PromotionBusinessException e) {
            forwardFormError(request, response, formMode, promoId,
                    rawCode, discountType, rawValue, rawStart, rawEnd, e.getMessage());
            return null;
        }
        return promo;
    }

    private void loadListAndForward(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > PromotionDAO.MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, PromotionDAO.MAX_KEYWORD_LENGTH);
        }
        String statusFilter = PromotionDAO.normalizeStatusFilter(request.getParameter("status"));

        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterStatus", statusFilter);

        Map<Integer, String> startDates = new HashMap<>();
        Map<Integer, String> endDates = new HashMap<>();
        long totalCount = 0;
        long activeCount = 0;
        long upcomingCount = 0;
        long expiredCount = 0;

        try {
            List<Promotion> allPromos = promotionDAO.findFiltered("", "all");
            if (allPromos != null) {
                LocalDate today = LocalDate.now();
                totalCount = allPromos.size();
                for (Promotion p : allPromos) {
                    String st = p.getValidityStatusOn(today);
                    if (Promotion.STATUS_ACTIVE.equals(st)) {
                        activeCount++;
                    } else if (Promotion.STATUS_UPCOMING.equals(st)) {
                        upcomingCount++;
                    } else {
                        expiredCount++;
                    }
                }
            }

            List<Promotion> promotions = (keyword.isEmpty() && "all".equals(statusFilter))
                    ? (allPromos != null ? allPromos : Collections.emptyList())
                    : promotionDAO.findFiltered(keyword, statusFilter);
            if (promotions == null) {
                promotions = Collections.emptyList();
            }
            for (Promotion p : promotions) {
                startDates.put(p.getPromoId(), p.getStartDate() != null ? p.getStartDate().format(DISPLAY_DATE_FMT) : "");
                endDates.put(p.getPromoId(), p.getEndDate() != null ? p.getEndDate().format(DISPLAY_DATE_FMT) : "");
            }
            request.setAttribute("promotions", promotions);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai AdminPromotionServlet (loadList)", e);
            request.setAttribute("promotions", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
            }
        }

        request.setAttribute("startDates", startDates);
        request.setAttribute("endDates", endDates);
        request.setAttribute("totalCount", totalCount);
        request.setAttribute("activeCount", activeCount);
        request.setAttribute("upcomingCount", upcomingCount);
        request.setAttribute("expiredCount", expiredCount);

        request.getRequestDispatcher(PROMOTIONS_VIEW).forward(request, response);
    }

    private void setDefaultCreateForm(HttpServletRequest request) {
        LocalDate today = LocalDate.now();
        request.setAttribute("formMode", "create");
        request.setAttribute("formCode", "");
        request.setAttribute("formDiscountType", Promotion.TYPE_PERCENT);
        request.setAttribute("formDiscountValue", "");
        request.setAttribute("formStartDate", today.toString());
        request.setAttribute("formEndDate", today.plusDays(30).toString());
    }

    private void populateEditForm(HttpServletRequest request, Promotion promo) {
        request.setAttribute("formMode", "edit");
        request.setAttribute("formPromoId", promo.getPromoId());
        request.setAttribute("formCode", promo.getCode());
        request.setAttribute("formDiscountType", promo.getDiscountType());
        request.setAttribute("formDiscountValue",
                promo.getDiscountValue() != null ? promo.getDiscountValue().toPlainString() : "");
        request.setAttribute("formStartDate", promo.getStartDate() != null ? promo.getStartDate().toString() : "");
        request.setAttribute("formEndDate", promo.getEndDate() != null ? promo.getEndDate().toString() : "");
    }

    private void forwardFormError(HttpServletRequest request, HttpServletResponse response,
                                  String formMode, Integer promoId,
                                  String code, String discountType, String discountValue,
                                  String startDate, String endDate, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("formMode", formMode);
        if (promoId != null) {
            request.setAttribute("formPromoId", promoId);
        }
        request.setAttribute("formCode", code);
        request.setAttribute("formDiscountType", discountType.isEmpty() ? Promotion.TYPE_PERCENT : discountType);
        request.setAttribute("formDiscountValue", discountValue);
        request.setAttribute("formStartDate", startDate);
        request.setAttribute("formEndDate", endDate);
        request.setAttribute("error", errorMessage);
        loadListAndForward(request, response);
    }

    private String resolveDbErrorMessage(Throwable throwable, String code) {
        if (hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_KEY)
                || hasSqlErrorCode(throwable, SQL_SERVER_UNIQUE_INDEX)) {
            return "Mã giảm giá \"" + code + "\" đã tồn tại, vui lòng chọn mã khác.";
        }
        return SYSTEM_ERROR_MESSAGE;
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

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }
}
