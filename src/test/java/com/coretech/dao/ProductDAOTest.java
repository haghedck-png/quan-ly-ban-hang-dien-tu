package com.coretech.dao;

import com.coretech.entity.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp ProductDAO bằng JPA trực tiếp trên CSDL QLBHDTnew (tự xóa sạch dữ liệu tạm sau test)
class ProductDAOTest {

    private final ProductDAO productDAO = new ProductDAO();

    @Test
    void findFilteredVaPhanTrang_traVe12SanPhamTrang1Co10Trang2Co2VaDuCategoryName() {
        assertEquals(12L, productDAO.countFiltered(null, null, null),
                "CSDL mẫu phải có đúng 12 sản phẩm");

        List<Product> page1 = productDAO.findFiltered(null, null, "all", 1, 10);
        List<Product> page2 = productDAO.findFiltered(null, null, "all", 2, 10);

        assertEquals(10, page1.size(), "Trang 1 (pageSize=10) phải trả về 10 sản phẩm");
        assertEquals(2, page2.size(), "Trang 2 (pageSize=10) phải trả về 2 sản phẩm");

        // Đảm bảo đọc được categoryName an toàn sau khi đóng EntityManager (không LazyInitializationException)
        for (Product p : page1) {
            assertNotNull(p.getCategoryName(), "categoryName không được null cho sản phẩm #" + p.getProductId());
            assertFalse(p.getCategoryName().isBlank());
        }
        for (Product p : page2) {
            assertNotNull(p.getCategoryName(), "categoryName không được null cho sản phẩm #" + p.getProductId());
            assertFalse(p.getCategoryName().isBlank());
        }
    }

    @Test
    void locTheoTuKhoaDanhMucVaTrangThai_traVeDungKetQua() {
        // Lọc theo từ khóa không phân biệt hoa thường trên tên sản phẩm và cột specs
        assertEquals(1L, productDAO.countFiltered("iphone", null, null));
        List<Product> byKeyword = productDAO.findFiltered("iphone", null, null, 1, 10);
        assertEquals(1, byKeyword.size());
        assertEquals("iPhone 15 128GB", byKeyword.get(0).getProductName());

        assertEquals(2L, productDAO.countFiltered("RTX", null, null),
                "Tìm từ khóa 'RTX' trên cột specs phải trả về đúng 2 laptop gaming mẫu");
        List<Product> bySpecs = productDAO.findFiltered("RTX", null, null, 1, 10);
        assertEquals(2, bySpecs.size());

        // Kiểm tra chống tràn số offset khi page = Integer.MAX_VALUE -> không ném lỗi SQL Server, trả rỗng
        List<Product> overflowPage = assertDoesNotThrow(
                () -> productDAO.findFiltered(null, null, null, Integer.MAX_VALUE, 10));
        assertNotNull(overflowPage);
        assertTrue(overflowPage.isEmpty(), "page = Integer.MAX_VALUE phải trả về danh sách rỗng an toàn");

        // Lọc theo danh mục Điện thoại (id=1) -> đúng 2 sản phẩm
        assertEquals(2L, productDAO.countFiltered(null, 1, null));
        List<Product> phones = productDAO.findFiltered(null, 1, null, 1, 10);
        assertEquals(2, phones.size());
        for (Product p : phones) {
            assertEquals(1, p.getCategoryId());
            assertEquals("Điện thoại", p.getCategoryName());
        }

        // Lọc theo trạng thái: available (11), unavailable (1), out_of_stock (2: id=5 và id=12)
        assertEquals(11L, productDAO.countFiltered(null, null, "available"));
        assertEquals(1L, productDAO.countFiltered(null, null, "unavailable"));
        assertEquals(2L, productDAO.countFiltered(null, null, "out_of_stock"));

        List<Product> unavailable = productDAO.findFiltered(null, null, "unavailable", 1, 10);
        assertEquals(1, unavailable.size());
        assertEquals(12, unavailable.get(0).getProductId());
        assertFalse(unavailable.get(0).isAvailable());
    }

    @Test
    void existsByNameVaDemRangBuoc3BangFK_traVeDungSoLieuMau() {
        // Trùng tên không phân biệt hoa thường và loại trừ chính productId khi sửa
        assertTrue(productDAO.existsByName("iphone 15 128gb", null));
        assertTrue(productDAO.existsByName("  ĐỒNG HỒ THÔNG MINH XIAOMI BAND 8  ", null));
        assertFalse(productDAO.existsByName("iPhone 15 128GB", 1));
        assertFalse(productDAO.existsByName("Sản phẩm chưa tồn tại", null));
        assertFalse(productDAO.existsByName("   ", null));
        assertFalse(productDAO.existsByName(null, null));

        // Sản phẩm mẫu id=1 (iPhone 15 128GB) có tham chiếu ở cả 3 bảng: OrderDetails=1, Reviews=1, StockReceiptDetails=1
        assertEquals(1, productDAO.countOrderDetails(1));
        assertEquals(1, productDAO.countReviews(1));
        assertEquals(1, productDAO.countStockReceiptDetails(1));

        Product iphone = productDAO.findById(1);
        assertNotNull(iphone);
        assertEquals("Điện thoại", iphone.getCategoryName());
        assertEquals(1, iphone.getOrderDetailCount());
        assertEquals(1, iphone.getReviewCount());
        assertEquals(1, iphone.getStockReceiptDetailCount());

        // Sản phẩm mẫu id=11 (Camera Imou Ranger 2MP) chưa có tham chiếu FK nào
        assertEquals(0, productDAO.countOrderDetails(11));
        assertEquals(0, productDAO.countReviews(11));
        assertEquals(0, productDAO.countStockReceiptDetails(11));

        // Sản phẩm không tồn tại
        assertNull(productDAO.findById(99999));
    }

    @Test
    void crudVongDoiSanPhamTam_insertUpdateToggleDeleteVaGiuNguyen12Dong() {
        int newId = -1;
        String suffix = String.valueOf(System.currentTimeMillis());
        String initialName = "Sản phẩm tạm " + suffix;
        String updatedName = "Sản phẩm cập nhật " + suffix;

        try {
            // 1. Insert sản phẩm tạm vào danh mục Điện thoại (id=1)
            Product draft = new Product();
            draft.setCategoryId(1);
            draft.setProductName("  " + initialName + "  ");
            draft.setSpecs("  Chip test | RAM 8GB  ");
            draft.setPrice(new BigDecimal("12500000"));
            draft.setStockQuantity(10);
            draft.setAvailable(true);

            newId = productDAO.insert(draft);
            assertTrue(newId > 0, "insert phải trả về product_id tự tăng > 0");

            Product created = productDAO.findById(newId);
            assertNotNull(created);
            assertEquals(initialName, created.getProductName());
            assertEquals("Chip test | RAM 8GB", created.getSpecs());
            assertEquals(0, new BigDecimal("12500000").compareTo(created.getPrice()));
            assertEquals(10, created.getStockQuantity());
            assertTrue(created.isAvailable());
            assertEquals(1, created.getCategoryId());
            assertEquals("Điện thoại", created.getCategoryName());

            // 2. Update đổi tên, giá, tồn kho và chuyển sang danh mục Laptop gaming (id=9)
            created.setCategoryId(9);
            created.setProductName(updatedName);
            created.setSpecs("Core i7 | RTX 4060");
            created.setPrice(new BigDecimal("29990000"));
            created.setStockQuantity(5);
            created.setAvailable(true);
            assertTrue(productDAO.update(created), "update phải trả về true");

            Product updated = productDAO.findById(newId);
            assertNotNull(updated);
            assertEquals(updatedName, updated.getProductName());
            assertEquals("Core i7 | RTX 4060", updated.getSpecs());
            assertEquals(0, new BigDecimal("29990000").compareTo(updated.getPrice()));
            assertEquals(5, updated.getStockQuantity());
            assertEquals(9, updated.getCategoryId());
            assertEquals("Laptop gaming", updated.getCategoryName());

            // 3. Toggle trạng thái is_available sang false (ngừng bán)
            assertTrue(productDAO.updateAvailability(newId, false), "updateAvailability phải trả về true");
            Product toggled = productDAO.findById(newId);
            assertNotNull(toggled);
            assertFalse(toggled.isAvailable());

            // 4. Delete sản phẩm tạm
            assertTrue(productDAO.delete(newId), "delete phải trả về true");
            assertNull(productDAO.findById(newId), "Sau khi xóa findById phải trả về null");
            newId = -1;
        } finally {
            // Đảm bảo dọn sạch kể cả khi assert thất bại giữa chừng
            if (newId > 0) {
                productDAO.delete(newId);
            }
        }

        // 5. Xác nhận bảng Products giữ nguyên đúng 12 dòng dữ liệu mẫu
        assertEquals(12L, productDAO.countFiltered(null, null, null));
    }

    @Test
    void truyVanCongKhai_anSanPhamNgungBanVaGopDanhMucConVaSapXep() {
        // 1. Tổng sản phẩm công khai phải là 11 (ẩn ID 12 is_available = 0, vẫn có ID 5 hết hàng)
        assertEquals(11L, productDAO.countPublicProducts(null, null),
                "Phía khách hàng chỉ được thấy 11 sản phẩm đang bán (is_available = 1)");

        // 2. findPublicById ẩn ID 12, hiển thị ID 5 kèm categoryName
        assertNull(productDAO.findPublicById(12), "Sản phẩm ngừng bán (ID 12) phải trả null");
        Product msi = productDAO.findPublicById(5);
        assertNotNull(msi, "Sản phẩm hết hàng nhưng đang bán (ID 5) vẫn hiển thị công khai");
        assertEquals("MSI Katana 15", msi.getProductName());
        assertEquals(0, msi.getStockQuantity());
        assertEquals("Laptop gaming", msi.getCategoryName());

        // 3. Lọc theo danh mục cha tự động gộp sản phẩm ở danh mục con
        // Laptop (id=2) gồm 3 sản phẩm thuộc id=8 (1) và id=9 (2)
        assertEquals(3L, productDAO.countPublicProducts(null, 2));
        List<Product> laptops = productDAO.findPublicProducts(null, 2, "newest", 1, 10);
        assertEquals(3, laptops.size());

        // Linh kiện máy tính (id=3) gồm 3 sản phẩm thuộc id=10, 11, 12
        assertEquals(3L, productDAO.countPublicProducts(null, 3));
        List<Product> components = productDAO.findPublicProducts(null, 3, "newest", 1, 10);
        assertEquals(3, components.size());

        // Lọc từ khóa trên specs ("RTX") -> đúng 2 laptop gaming
        assertEquals(2L, productDAO.countPublicProducts("RTX", null));
        List<Product> rtxProducts = productDAO.findPublicProducts("RTX", null, "newest", 1, 10);
        assertEquals(2, rtxProducts.size());

        // 4. Kiểm tra sắp xếp price_asc và price_desc đúng thứ tự
        List<Product> asc = productDAO.findPublicProducts(null, null, "price_asc", 1, 12);
        assertEquals(11, asc.size());
        for (int i = 1; i < asc.size(); i++) {
            assertTrue(asc.get(i - 1).getPrice().compareTo(asc.get(i).getPrice()) <= 0,
                    "price_asc phải tăng dần theo giá");
        }

        List<Product> desc = productDAO.findPublicProducts(null, null, "price_desc", 1, 12);
        assertEquals(11, desc.size());
        for (int i = 1; i < desc.size(); i++) {
            assertTrue(desc.get(i - 1).getPrice().compareTo(desc.get(i).getPrice()) >= 0,
                    "price_desc phải giảm dần theo giá");
        }

        // 5. Chống tràn int offset khi page = Integer.MAX_VALUE
        List<Product> overflow = assertDoesNotThrow(
                () -> productDAO.findPublicProducts(null, null, "newest", Integer.MAX_VALUE, 10));
        assertTrue(overflow.isEmpty());

        // 6. Sản phẩm nổi bật và sản phẩm liên quan
        List<Product> featured = productDAO.findFeaturedPublicProducts(6);
        assertEquals(6, featured.size());
        for (Product p : featured) {
            assertTrue(p.isAvailable());
            assertNotNull(p.getCategoryName());
            assertNotEquals(12, p.getProductId());
        }

        // Xem Dell Inspiron 15 (id=3, cat=8, cha=2 Laptop) -> gợi ý các laptop khác (id=4, id=5), không gồm id=3
        List<Product> related = productDAO.findRelatedPublicProducts(8, 3, 4);
        assertEquals(2, related.size());
        for (Product p : related) {
            assertNotEquals(3, p.getProductId());
            assertTrue(p.isAvailable());
        }
    }
}
