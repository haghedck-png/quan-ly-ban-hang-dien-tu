package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.Promotion;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardReportDAO {

    private static final DateTimeFormatter DAY_LABEL_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter CSV_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final int REVENUE_CHART_HEIGHT = 170;
    private static final int STATUS_BAR_MAX_WIDTH = 220;

    public static class RevenuePoint {
        private final String label;
        private final BigDecimal amount;
        private final String shortAmount;
        private int barX;
        private int barY;
        private int barWidth;
        private int barHeight;
        private int labelX;

        public RevenuePoint(String label, BigDecimal amount, String shortAmount) {
            this.label = label;
            this.amount = amount != null ? amount : BigDecimal.ZERO;
            this.shortAmount = shortAmount;
        }

        public String getLabel() {
            return label;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public String getShortAmount() {
            return shortAmount;
        }

        public int getBarX() {
            return barX;
        }

        public int getBarY() {
            return barY;
        }

        public int getBarWidth() {
            return barWidth;
        }

        public int getBarHeight() {
            return barHeight;
        }

        public int getLabelX() {
            return labelX;
        }
    }

    public static class StatusBar {
        private final String statusCode;
        private final String label;
        private final long count;
        private final int barWidth;
        private final String cssClass;

        public StatusBar(String statusCode, String label, long count, int barWidth, String cssClass) {
            this.statusCode = statusCode;
            this.label = label;
            this.count = count;
            this.barWidth = barWidth;
            this.cssClass = cssClass;
        }

        public String getStatusCode() {
            return statusCode;
        }

        public String getLabel() {
            return label;
        }

        public long getCount() {
            return count;
        }

        public int getBarWidth() {
            return barWidth;
        }

        public String getCssClass() {
            return cssClass;
        }
    }

    public static class TopProductRow {
        private final int productId;
        private final String productName;
        private final long totalQuantity;
        private final BigDecimal estimatedRevenue;

        public TopProductRow(int productId, String productName, long totalQuantity, BigDecimal estimatedRevenue) {
            this.productId = productId;
            this.productName = productName;
            this.totalQuantity = totalQuantity;
            this.estimatedRevenue = estimatedRevenue != null ? estimatedRevenue : BigDecimal.ZERO;
        }

        public int getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public long getTotalQuantity() {
            return totalQuantity;
        }

        public BigDecimal getEstimatedRevenue() {
            return estimatedRevenue;
        }
    }

    public static class DashboardReport {
        private BigDecimal paidRevenue = BigDecimal.ZERO;
        private long paidOrderCount;
        private BigDecimal unpaidValue = BigDecimal.ZERO;
        private long unpaidOrderCount;
        private long totalOrders;
        private long pendingCount;
        private long pendingApprovalCount;
        private long outOfStockCount;
        private long lowStockCount;
        private long codOrderCount;
        private long bankTransferOrderCount;
        private int codPercent;
        private int bankTransferPercent;
        private boolean monthlyGrouping;
        private int revenueChartWidth = 600;
        private List<RevenuePoint> revenueSeries = Collections.emptyList();
        private List<StatusBar> statusBars = Collections.emptyList();
        private List<TopProductRow> topProducts = Collections.emptyList();
        private List<Order> recentOrders = Collections.emptyList();
        private List<Order> ordersInRange = Collections.emptyList();

        public BigDecimal getPaidRevenue() {
            return paidRevenue;
        }

        public long getPaidOrderCount() {
            return paidOrderCount;
        }

        public BigDecimal getUnpaidValue() {
            return unpaidValue;
        }

        public long getUnpaidOrderCount() {
            return unpaidOrderCount;
        }

        public long getTotalOrders() {
            return totalOrders;
        }

        public long getPendingCount() {
            return pendingCount;
        }

        public long getPendingApprovalCount() {
            return pendingApprovalCount;
        }

        public long getOutOfStockCount() {
            return outOfStockCount;
        }

        public long getLowStockCount() {
            return lowStockCount;
        }

        public long getCodOrderCount() {
            return codOrderCount;
        }

        public long getBankTransferOrderCount() {
            return bankTransferOrderCount;
        }

        public int getCodPercent() {
            return codPercent;
        }

        public int getBankTransferPercent() {
            return bankTransferPercent;
        }

        public boolean isMonthlyGrouping() {
            return monthlyGrouping;
        }

        public int getRevenueChartWidth() {
            return revenueChartWidth;
        }

        public List<RevenuePoint> getRevenueSeries() {
            return revenueSeries;
        }

        public List<StatusBar> getStatusBars() {
            return statusBars;
        }

        public List<TopProductRow> getTopProducts() {
            return topProducts;
        }

        public List<Order> getRecentOrders() {
            return recentOrders;
        }

        public List<Order> getOrdersInRange() {
            return ordersInRange;
        }
    }

    @SuppressWarnings("unchecked")
    public DashboardReport loadReport(LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromTs = (fromDate != null) ? fromDate.atStartOfDay() : null;
        LocalDateTime toExclusiveTs = (toDate != null) ? toDate.plusDays(1).atStartOfDay() : null;

        EntityManager em = JPAUtil.getEntityManager();
        try {
            StringBuilder orderSql = new StringBuilder(
                    "SELECT o.order_id, o.customer_id, o.promo_id, o.order_channel, o.status, "
                  + "       o.created_date, pr.code AS promo_code, "
                  + "       ISNULL((SELECT SUM(od.quantity * od.unit_price) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_amount, "
                  + "       pr.discount_type, pr.discount_value, "
                  + "       o.payment_method, o.payment_status, cu.fullname AS customer_name "
                  + "FROM Orders o "
                  + "INNER JOIN Users cu ON o.customer_id = cu.user_id "
                  + "LEFT JOIN Promotions pr ON o.promo_id = pr.promo_id "
                  + "WHERE 1 = 1");
            if (fromTs != null) {
                orderSql.append(" AND o.created_date >= :fromTs");
            }
            if (toExclusiveTs != null) {
                orderSql.append(" AND o.created_date < :toTs");
            }
            orderSql.append(" ORDER BY o.created_date DESC, o.order_id DESC");

            Query orderQuery = em.createNativeQuery(orderSql.toString());
            if (fromTs != null) {
                orderQuery.setParameter("fromTs", Timestamp.valueOf(fromTs));
            }
            if (toExclusiveTs != null) {
                orderQuery.setParameter("toTs", Timestamp.valueOf(toExclusiveTs));
            }

            List<Object[]> orderRows = orderQuery.getResultList();
            List<Order> orders = new ArrayList<>(orderRows.size());
            for (Object[] row : orderRows) {
                orders.add(mapReportOrderRow(row));
            }

            DashboardReport report = summarizeOrders(orders, fromDate, toDate);

            // Top 5 sản phẩm bán chạy trong kỳ (loại trừ đơn CANCELLED)
            StringBuilder topSql = new StringBuilder(
                    "SELECT TOP 5 p.product_id, p.product_name, "
                  + "       SUM(od.quantity) AS total_qty, "
                  + "       SUM(CAST(od.quantity AS DECIMAL(14,0)) * od.unit_price) AS est_rev "
                  + "FROM OrderDetails od "
                  + "INNER JOIN Orders o ON od.order_id = o.order_id "
                  + "INNER JOIN Products p ON od.product_id = p.product_id "
                  + "WHERE o.status <> 'CANCELLED'");
            if (fromTs != null) {
                topSql.append(" AND o.created_date >= :fromTs");
            }
            if (toExclusiveTs != null) {
                topSql.append(" AND o.created_date < :toTs");
            }
            topSql.append(" GROUP BY p.product_id, p.product_name ORDER BY total_qty DESC, est_rev DESC");

            Query topQuery = em.createNativeQuery(topSql.toString());
            if (fromTs != null) {
                topQuery.setParameter("fromTs", Timestamp.valueOf(fromTs));
            }
            if (toExclusiveTs != null) {
                topQuery.setParameter("toTs", Timestamp.valueOf(toExclusiveTs));
            }

            List<Object[]> topRows = topQuery.getResultList();
            List<TopProductRow> topProducts = new ArrayList<>(topRows.size());
            for (Object[] r : topRows) {
                topProducts.add(new TopProductRow(
                        ((Number) r[0]).intValue(),
                        r[1] != null ? r[1].toString() : "Sản phẩm",
                        r[2] instanceof Number ? ((Number) r[2]).longValue() : 0L,
                        toBigDecimal(r[3])));
            }
            report.topProducts = topProducts;

            // Cảnh báo tồn kho hiện tại từ bảng Products
            Object[] stockRow = (Object[]) em.createNativeQuery(
                    "SELECT ISNULL(SUM(CASE WHEN stock_quantity = 0 THEN 1 ELSE 0 END), 0), "
                  + "       ISNULL(SUM(CASE WHEN stock_quantity > 0 AND stock_quantity <= 5 THEN 1 ELSE 0 END), 0) "
                  + "FROM Products").getSingleResult();
            if (stockRow != null) {
                report.outOfStockCount = stockRow[0] instanceof Number ? ((Number) stockRow[0]).longValue() : 0L;
                report.lowStockCount = stockRow[1] instanceof Number ? ((Number) stockRow[1]).longValue() : 0L;
            }

            return report;
        } finally {
            em.close();
        }
    }

    public static DashboardReport summarizeOrders(List<Order> orders, LocalDate fromDate, LocalDate toDate) {
        DashboardReport report = new DashboardReport();
        List<Order> safeOrders = orders != null ? orders : Collections.emptyList();
        report.ordersInRange = safeOrders;
        report.totalOrders = safeOrders.size();
        report.recentOrders = safeOrders.size() > 8 ? safeOrders.subList(0, 8) : safeOrders;

        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put(Order.STATUS_PENDING_APPROVAL, 0L);
        statusMap.put(Order.STATUS_PENDING, 0L);
        statusMap.put(Order.STATUS_CONFIRMED, 0L);
        statusMap.put(Order.STATUS_SHIPPING, 0L);
        statusMap.put(Order.STATUS_COMPLETED, 0L);
        statusMap.put(Order.STATUS_CANCELLED, 0L);

        boolean monthly = shouldGroupByMonth(fromDate, toDate, safeOrders);
        report.monthlyGrouping = monthly;
        Map<String, BigDecimal> bucketTotals = new LinkedHashMap<>();

        List<Order> chronoOrders = new ArrayList<>(safeOrders);
        Collections.reverse(chronoOrders);

        for (Order o : chronoOrders) {
            if (o == null) {
                continue;
            }
            String st = o.getStatus() != null ? o.getStatus() : Order.STATUS_PENDING;
            statusMap.put(st, statusMap.getOrDefault(st, 0L) + 1L);

            if (Order.STATUS_CANCELLED.equals(st)) {
                continue;
            }

            BigDecimal finalAmt = o.getFinalAmount() != null ? o.getFinalAmount() : BigDecimal.ZERO;
            if (Order.PAYMENT_METHOD_BANK_TRANSFER.equals(o.getPaymentMethod())) {
                report.bankTransferOrderCount++;
            } else {
                report.codOrderCount++;
            }

            if (Order.PAYMENT_STATUS_PAID.equals(o.getPaymentStatus())) {
                report.paidRevenue = report.paidRevenue.add(finalAmt);
                report.paidOrderCount++;

                if (o.getCreatedDate() != null) {
                    String key = monthly
                            ? YearMonth.from(o.getCreatedDate()).format(MONTH_LABEL_FMT)
                            : o.getCreatedDate().toLocalDate().format(DAY_LABEL_FMT);
                    bucketTotals.put(key, bucketTotals.getOrDefault(key, BigDecimal.ZERO).add(finalAmt));
                }
            } else {
                report.unpaidValue = report.unpaidValue.add(finalAmt);
                report.unpaidOrderCount++;
            }
        }

        report.pendingCount = statusMap.getOrDefault(Order.STATUS_PENDING, 0L);
        report.pendingApprovalCount = statusMap.getOrDefault(Order.STATUS_PENDING_APPROVAL, 0L);

        long activePayTotal = report.codOrderCount + report.bankTransferOrderCount;
        if (activePayTotal > 0) {
            report.codPercent = (int) Math.round((report.codOrderCount * 100.0) / activePayTotal);
            report.bankTransferPercent = 100 - report.codPercent;
        }

        // Dựng tọa độ SVG cho biểu đồ cột doanh thu
        List<RevenuePoint> series = new ArrayList<>(bucketTotals.size());
        BigDecimal maxRev = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> entry : bucketTotals.entrySet()) {
            if (entry.getValue().compareTo(maxRev) > 0) {
                maxRev = entry.getValue();
            }
            series.add(new RevenuePoint(entry.getKey(), entry.getValue(), formatCompactVnd(entry.getValue())));
        }
        int count = series.size();
        int step = count > 10 ? 52 : 68;
        int barW = count > 10 ? 32 : 42;
        int leftPad = 24;
        int topPad = 26;
        report.revenueChartWidth = Math.max(480, leftPad * 2 + Math.max(1, count) * step);
        for (int i = 0; i < count; i++) {
            RevenuePoint pt = series.get(i);
            int h = 0;
            if (maxRev.compareTo(BigDecimal.ZERO) > 0 && pt.amount.compareTo(BigDecimal.ZERO) > 0) {
                h = pt.amount.multiply(BigDecimal.valueOf(REVENUE_CHART_HEIGHT))
                        .divide(maxRev, 0, RoundingMode.HALF_UP)
                        .intValue();
                h = Math.max(6, Math.min(REVENUE_CHART_HEIGHT, h));
            }
            pt.barX = leftPad + i * step + (step - barW) / 2;
            pt.barWidth = barW;
            pt.barHeight = h;
            pt.barY = topPad + (REVENUE_CHART_HEIGHT - h);
            pt.labelX = pt.barX + barW / 2;
        }
        report.revenueSeries = series;

        // Dựng độ rộng SVG cho biểu đồ thanh ngang trạng thái đơn hàng
        long maxStatus = 0L;
        for (Long val : statusMap.values()) {
            if (val > maxStatus) {
                maxStatus = val;
            }
        }
        List<StatusBar> bars = new ArrayList<>(6);
        bars.add(buildStatusBar(Order.STATUS_PENDING_APPROVAL, "Chờ duyệt lớn", statusMap.get(Order.STATUS_PENDING_APPROVAL), maxStatus, "svg-bar-approval"));
        bars.add(buildStatusBar(Order.STATUS_PENDING, "Chờ xác nhận", statusMap.get(Order.STATUS_PENDING), maxStatus, "svg-bar-pending"));
        bars.add(buildStatusBar(Order.STATUS_CONFIRMED, "Đã xác nhận", statusMap.get(Order.STATUS_CONFIRMED), maxStatus, "svg-bar-confirmed"));
        bars.add(buildStatusBar(Order.STATUS_SHIPPING, "Đang giao", statusMap.get(Order.STATUS_SHIPPING), maxStatus, "svg-bar-shipping"));
        bars.add(buildStatusBar(Order.STATUS_COMPLETED, "Hoàn thành", statusMap.get(Order.STATUS_COMPLETED), maxStatus, "svg-bar-completed"));
        bars.add(buildStatusBar(Order.STATUS_CANCELLED, "Đã hủy", statusMap.get(Order.STATUS_CANCELLED), maxStatus, "svg-bar-cancelled"));
        report.statusBars = bars;

        return report;
    }

    public static String escapeCsvCell(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (needsQuotes) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static String buildCsvReport(DashboardReport report, String periodLabel) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("BAO CAO DOANH THU CORETECH\r\n");
        sb.append("Ky bao cao,").append(escapeCsvCell(periodLabel)).append("\r\n");
        sb.append("Doanh thu thuc thu (PAID),").append(report.getPaidRevenue().toPlainString()).append("\r\n");
        sb.append("So don da thanh toan,").append(report.getPaidOrderCount()).append("\r\n");
        sb.append("Gia tri cho thu (UNPAID),").append(report.getUnpaidValue().toPlainString()).append("\r\n");
        sb.append("So don chua thanh toan,").append(report.getUnpaidOrderCount()).append("\r\n");
        sb.append("Tong don hang trong ky,").append(report.getTotalOrders()).append("\r\n");
        sb.append("\r\n");
        sb.append("Ma don,Ngay dat,Khach hang,Kenh,Phuong thuc TT,Trang thai TT,Trang thai don,Ma KM,Tam tinh,Giam gia,Thanh toan cuoi\r\n");

        for (Order o : report.getOrdersInRange()) {
            String dateStr = o.getCreatedDate() != null ? o.getCreatedDate().format(CSV_DATE_FMT) : "";
            sb.append(o.getOrderId()).append(',')
              .append(escapeCsvCell(dateStr)).append(',')
              .append(escapeCsvCell(o.getCustomerName())).append(',')
              .append(escapeCsvCell(o.getOrderChannel())).append(',')
              .append(escapeCsvCell(o.getPaymentMethod())).append(',')
              .append(escapeCsvCell(o.getPaymentStatus())).append(',')
              .append(escapeCsvCell(o.getStatus())).append(',')
              .append(escapeCsvCell(o.getPromoCode() != null ? o.getPromoCode() : "")).append(',')
              .append(o.getTotalAmount() != null ? o.getTotalAmount().toPlainString() : "0").append(',')
              .append(o.getDiscountAmount() != null ? o.getDiscountAmount().toPlainString() : "0").append(',')
              .append(o.getFinalAmount() != null ? o.getFinalAmount().toPlainString() : "0")
              .append("\r\n");
        }
        return sb.toString();
    }

    private static StatusBar buildStatusBar(String code, String label, long count, long max, String cssClass) {
        int width = 0;
        if (max > 0 && count > 0) {
            width = (int) Math.round((count * (double) STATUS_BAR_MAX_WIDTH) / max);
            width = Math.max(6, Math.min(STATUS_BAR_MAX_WIDTH, width));
        }
        return new StatusBar(code, label, count, width, cssClass);
    }

    private static boolean shouldGroupByMonth(LocalDate fromDate, LocalDate toDate, List<Order> orders) {
        if (fromDate != null && toDate != null) {
            return ChronoUnit.DAYS.between(fromDate, toDate) > 60;
        }
        if (orders == null || orders.size() < 2) {
            return false;
        }
        LocalDate min = null;
        LocalDate max = null;
        for (Order o : orders) {
            if (o != null && o.getCreatedDate() != null) {
                LocalDate d = o.getCreatedDate().toLocalDate();
                if (min == null || d.isBefore(min)) {
                    min = d;
                }
                if (max == null || d.isAfter(max)) {
                    max = d;
                }
            }
        }
        return min != null && max != null && ChronoUnit.DAYS.between(min, max) > 60;
    }

    private static String formatCompactVnd(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return "0";
        }
        BigDecimal million = new BigDecimal("1000000");
        BigDecimal thousand = new BigDecimal("1000");
        if (amount.compareTo(million) >= 0) {
            return amount.divide(million, 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "tr";
        }
        if (amount.compareTo(thousand) >= 0) {
            return amount.divide(thousand, 0, RoundingMode.HALF_UP).toPlainString() + "k";
        }
        return amount.toPlainString();
    }

    private Order mapReportOrderRow(Object[] row) {
        Order o = new Order();
        o.setOrderId(((Number) row[0]).intValue());
        o.setCustomerId(((Number) row[1]).intValue());
        o.setPromoId(row[2] instanceof Number ? ((Number) row[2]).intValue() : null);
        o.setOrderChannel(row[3] != null ? row[3].toString().trim() : Order.CHANNEL_ONLINE);
        o.setStatus(row[4] != null ? row[4].toString().trim() : Order.STATUS_PENDING);
        o.setCreatedDate(toLocalDateTime(row[5]));
        o.setPromoCode(row[6] != null ? row[6].toString().trim() : null);

        BigDecimal subtotal = toBigDecimal(row[7]);
        String promoType = row[8] != null ? row[8].toString().trim() : null;
        BigDecimal promoValue = row[9] != null ? toBigDecimal(row[9]) : null;
        o.setTotalAmount(subtotal);
        o.setPromoDiscountType(promoType);
        o.setPromoDiscountValue(promoValue);
        o.setDiscountAmount(Promotion.calculateDiscount(promoType, promoValue, subtotal));
        o.setFinalAmount(Promotion.calculateFinalAmount(promoType, promoValue, subtotal));

        o.setPaymentMethod(row[10] != null ? row[10].toString().trim() : Order.PAYMENT_METHOD_COD);
        o.setPaymentStatus(row[11] != null ? row[11].toString().trim() : Order.PAYMENT_STATUS_UNPAID);
        o.setCustomerName(row[12] != null ? row[12].toString().trim() : "Khách hàng");
        return o;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        return new BigDecimal(val.toString());
    }

    private LocalDateTime toLocalDateTime(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDateTime) {
            return (LocalDateTime) val;
        }
        if (val instanceof Timestamp) {
            return ((Timestamp) val).toLocalDateTime();
        }
        return null;
    }
}
