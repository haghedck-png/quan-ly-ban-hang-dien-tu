package com.coretech.dao;

import com.coretech.entity.Supplier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SupplierDAOTest {

    private final SupplierDAO supplierDAO = new SupplierDAO();

    @Test
    void crudNhaCungCap_chanXoaKhiCoPhieuNhapVaXoaDuocKhiChuaPhatSinhPhieu() {
        // Nhà cung cấp mẫu #1 đã có phiếu nhập -> phải chặn xóa
        SupplierDAO.SupplierBusinessException ex = assertThrows(
                SupplierDAO.SupplierBusinessException.class,
                () -> supplierDAO.delete(1));
        assertTrue(ex.getMessage().contains("phiếu nhập kho"));

        int createdId = -1;
        try {
            // Tạo mới
            createdId = supplierDAO.create("NCC Test Wave3", "0909123456 - wave3@test.vn", new BigDecimal("500000"));
            assertTrue(createdId > 0);
            int id = createdId;

            // Tìm theo từ khóa & findById
            List<Supplier> found = supplierDAO.findAll("wave3@test.vn");
            assertTrue(found.stream().anyMatch(s -> s.getSupplierId() == id && s.getReceiptCount() == 0));

            // Cập nhật
            assertTrue(supplierDAO.update(id, "NCC Test Wave3 Updated", "0909999999", new BigDecimal("750000")));
            Supplier updated = supplierDAO.findById(id);
            assertNotNull(updated);
            assertEquals("NCC Test Wave3 Updated", updated.getSupplierName());
            assertEquals(0, new BigDecimal("750000").compareTo(updated.getDebtAmount()));

            // Validate tên rỗng & công nợ âm
            assertThrows(SupplierDAO.SupplierBusinessException.class,
                    () -> supplierDAO.create("   ", null, BigDecimal.ZERO));
            assertThrows(SupplierDAO.SupplierBusinessException.class,
                    () -> supplierDAO.update(id, "Valid", null, new BigDecimal("-1")));

            // Xóa thành công vì chưa có phiếu nhập
            assertTrue(supplierDAO.delete(id));
            createdId = -1;
            assertNull(supplierDAO.findById(id));
        } finally {
            if (createdId > 0) {
                supplierDAO.delete(createdId);
            }
        }
    }
}
