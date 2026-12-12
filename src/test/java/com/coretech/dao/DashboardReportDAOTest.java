package com.coretech.dao;

import com.coretech.entity.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardReportDAOTest {

    @Test
    void summarizeOrders_loaiTruCancelled_tachPaidUnpaid_vaTruDungVoucher() {
        Order paidWithVoucher = new Order(1, 5, 2, 1, Order.CHANNEL_ONLINE, Order.STATUS_COMPLETED,
                "12 NH", LocalDateTime.of(2026, 12, 10, 10, 0));
        paidWithVoucher.setTotalAmount(new BigDecimal("10000000"));
        paidWithVoucher.setDiscountAmount(new BigDecimal("1000000"));
        paidWithVoucher.setFinalAmount(new BigDecimal("9000000"));
        paidWithVoucher.setPaymentMethod(Order.PAYMENT_METHOD_COD);
        paidWithVoucher.setPaymentStatus(Order.PAYMENT_STATUS_PAID);

        Order unpaidBank = new Order(2, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING,
                "12 NH", LocalDateTime.of(2026, 12, 11, 14, 0));
        unpaidBank.setTotalAmount(new BigDecimal("3500000"));
        unpaidBank.setDiscountAmount(BigDecimal.ZERO);
        unpaidBank.setFinalAmount(new BigDecimal("3500000"));
        unpaidBank.setPaymentMethod(Order.PAYMENT_METHOD_BANK_TRANSFER);
        unpaidBank.setPaymentStatus(Order.PAYMENT_STATUS_UNPAID);

        Order cancelledEvenIfPaid = new Order(3, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_CANCELLED,
                "12 NH", LocalDateTime.of(2026, 12, 12, 9, 0));
        cancelledEvenIfPaid.setTotalAmount(new BigDecimal("5000000"));
        cancelledEvenIfPaid.setFinalAmount(new BigDecimal("5000000"));
        cancelledEvenIfPaid.setPaymentMethod(Order.PAYMENT_METHOD_COD);
        cancelledEvenIfPaid.setPaymentStatus(Order.PAYMENT_STATUS_PAID);

        DashboardReportDAO.DashboardReport rep = DashboardReportDAO.summarizeOrders(
                List.of(cancelledEvenIfPaid, unpaidBank, paidWithVoucher),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 12));

        // Doanh thu PAID phải tính theo finalAmount (9.000.000 sau voucher, không phải 10.000.000) và loại bỏ đơn CANCELLED
        assertEquals(0, new BigDecimal("9000000").compareTo(rep.getPaidRevenue()));
        assertEquals(1, rep.getPaidOrderCount());

        // Chờ thu UNPAID = 3.500.000
        assertEquals(0, new BigDecimal("3500000").compareTo(rep.getUnpaidValue()));
        assertEquals(1, rep.getUnpaidOrderCount());

        assertEquals(3, rep.getTotalOrders());
        assertEquals(1, rep.getPendingCount());
        assertEquals(1, rep.getCodOrderCount());
        assertEquals(1, rep.getBankTransferOrderCount());
        assertEquals(50, rep.getCodPercent());
        assertEquals(50, rep.getBankTransferPercent());
        assertEquals(1, rep.getRevenueSeries().size());
        assertEquals(6, rep.getStatusBars().size());
    }

    @Test
    void escapeCsvCellVaBuildCsvReport_chanFormulaInjectionVaCoUtf8Bom() {
        assertEquals("'=CMD|' /C calc'!A0", DashboardReportDAO.escapeCsvCell("=CMD|' /C calc'!A0"));
        assertEquals("'+1+2", DashboardReportDAO.escapeCsvCell("+1+2"));
        assertEquals("'-1+2", DashboardReportDAO.escapeCsvCell("-1+2"));
        assertEquals("'@SUM(A1:A10)", DashboardReportDAO.escapeCsvCell("@SUM(A1:A10)"));
        assertEquals("\"'=A1,B1\"", DashboardReportDAO.escapeCsvCell("=A1,B1"));
        assertEquals("\"Xin \"\"chào\"\", CoreTech\"", DashboardReportDAO.escapeCsvCell("Xin \"chào\", CoreTech"));
        assertEquals("Nguyễn Văn An", DashboardReportDAO.escapeCsvCell("Nguyễn Văn An"));

        Order o = new Order(99, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_COMPLETED,
                "HCM", LocalDateTime.of(2026, 12, 12, 10, 0));
        o.setCustomerName("=HYPERLINK(\"evil\")");
        o.setTotalAmount(new BigDecimal("2000000"));
        o.setFinalAmount(new BigDecimal("2000000"));
        o.setPaymentStatus(Order.PAYMENT_STATUS_PAID);

        DashboardReportDAO.DashboardReport rep = DashboardReportDAO.summarizeOrders(List.of(o), null, null);
        String csv = DashboardReportDAO.buildCsvReport(rep, "Toàn bộ");
        assertTrue(csv.startsWith("\uFEFF"), "CSV phải bắt đầu bằng UTF-8 BOM");
        assertTrue(csv.contains("'=HYPERLINK(\"\"evil\"\")"));
    }

    @Test
    void loadReport_docDuLieuThucTeTuQLBHDTnewKhongLoi() {
        DashboardReportDAO dao = new DashboardReportDAO();
        DashboardReportDAO.DashboardReport rep = dao.loadReport(null, null);
        assertNotNull(rep);
        assertTrue(rep.getTotalOrders() >= 6);
        assertTrue(rep.getPaidRevenue().compareTo(BigDecimal.ZERO) > 0);
        assertFalse(rep.getTopProducts().isEmpty());
        assertEquals(6, rep.getStatusBars().size());
    }
}
