package com.coretech.dao;

import com.coretech.entity.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp CategoryDAO bằng JPA trực tiếp trên CSDL QLBHDTnew (tự xóa sạch dữ liệu tạm sau test)
class CategoryDAOTest {

    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Test
    void findAllVaFindRootCategories_traVeDung12DanhMucVa7DanhMucGoc() {
        List<Category> all = categoryDAO.findAll();
        assertEquals(12, all.size(), "CSDL mẫu phải có đúng 12 danh mục");

        // Kiểm tra sắp xếp gom con ngay dưới cha: sau Laptop (id=2) phải là 2 con (id=8, id=9)
        int laptopIdx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getCategoryId() == 2) {
                laptopIdx = i;
                break;
            }
        }
        assertTrue(laptopIdx >= 0, "Phải tìm thấy danh mục Laptop (id=2)");
        assertEquals(2, all.get(laptopIdx + 1).getParentId());
        assertEquals(2, all.get(laptopIdx + 2).getParentId());

        List<Category> roots = categoryDAO.findRootCategories();
        assertEquals(7, roots.size(), "CSDL mẫu phải có đúng 7 danh mục gốc");
        for (Category root : roots) {
            assertNull(root.getParentId(), "Danh mục gốc phải có parentId == null");
        }
    }

    @Test
    void findByIdVaDemConSanPham_traVeDungThongTinVaNullKhiKhongTonTai() {
        Category laptop = categoryDAO.findById(2);
        assertNotNull(laptop);
        assertEquals("Laptop", laptop.getCategoryName());
        assertNull(laptop.getParentId());
        assertNull(laptop.getParentName());
        assertEquals(2, laptop.getChildCount());
        assertEquals(2, categoryDAO.countChildren(2));

        Category phone = categoryDAO.findById(1);
        assertNotNull(phone);
        assertEquals("Điện thoại", phone.getCategoryName());
        assertTrue(phone.getProductCount() >= 2, "Danh mục Điện thoại phải có ít nhất 2 sản phẩm mẫu");
        assertEquals(phone.getProductCount(), categoryDAO.countProducts(1));

        assertNull(categoryDAO.findById(99999));
    }

    @Test
    void existsByName_kiemTraTrungKhongPhanBietHoaThuongVaLoaiTruId() {
        assertTrue(categoryDAO.existsByName("laptop", null));
        assertFalse(categoryDAO.existsByName("Laptop", 2));
        assertFalse(categoryDAO.existsByName("Danh muc chua ton tai", null));
        assertFalse(categoryDAO.existsByName("   ", null));
        assertFalse(categoryDAO.existsByName(null, null));
    }

    @Test
    void isRootCategory_phanBietDungDanhMucGocVaDanhMucCon() {
        assertTrue(categoryDAO.isRootCategory(2));
        assertFalse(categoryDAO.isRootCategory(8));
        assertFalse(categoryDAO.isRootCategory(99999));
    }

    @Test
    void crudVongDoiDanhMucTam_insertUpdateDeleteVaGiuNguyen12Dong() {
        int newId = -1;
        String suffix = String.valueOf(System.currentTimeMillis());
        String initialName = "Danh mục tạm " + suffix;
        String updatedName = "Danh mục con tạm " + suffix;

        try {
            // 1. Insert danh mục gốc tạm (parentId = null)
            Category draft = new Category();
            draft.setParentId(null);
            draft.setCategoryName(initialName);

            newId = categoryDAO.insert(draft);
            assertTrue(newId > 0, "insert phải trả về category_id tự tăng > 0");

            Category created = categoryDAO.findById(newId);
            assertNotNull(created);
            assertEquals(initialName, created.getCategoryName());
            assertNull(created.getParentId());
            assertNull(created.getParentName());

            // 2. Update đổi tên và gán parentId = 2 (Laptop)
            created.setCategoryName(updatedName);
            created.setParentId(2);
            assertTrue(categoryDAO.update(created), "update phải trả về true");

            Category updated = categoryDAO.findById(newId);
            assertNotNull(updated);
            assertEquals(updatedName, updated.getCategoryName());
            assertEquals(2, updated.getParentId());
            assertEquals("Laptop", updated.getParentName());

            // 3. Delete danh mục tạm
            assertTrue(categoryDAO.delete(newId), "delete phải trả về true");
            assertNull(categoryDAO.findById(newId), "Sau khi xóa findById phải trả về null");
            newId = -1;
        } finally {
            // Đảm bảo dọn sạch kể cả khi có assert thất bại ở giữa test
            if (newId > 0) {
                categoryDAO.delete(newId);
            }
        }

        // 4. Xác nhận bảng Categories giữ nguyên đúng 12 dòng dữ liệu mẫu
        assertEquals(12, categoryDAO.findAll().size());
    }
}
