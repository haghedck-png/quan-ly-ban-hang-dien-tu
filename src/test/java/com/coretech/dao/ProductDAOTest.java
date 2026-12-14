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
        long total = productDAO.countFiltered(null, null, null);
        assertTrue(total >= 12L, "CSDL phải có ít nhất 12 sản phẩm mẫu");

        List<Product> page1 = productDAO.findFiltered(null, null, "all", 1, 10);
        List<Product> page2 = productDAO.findFiltered(null, null, "all", 2, 10);

        assertEquals(10, page1.size(), "Trang 1 (pageSize=10) phải trả về 10 sản phẩm");
        int expectedPage2Size = (int) Math.min(10, total - 10);
        assertEquals(expectedPage2Size, page2.size(), "Trang 2 phải khớp tổng số sản phẩm thực tế");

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
        long iphoneCount = productDAO.countFiltered("iphone", null, null);
        assertTrue(iphoneCount >= 1L);
        List<Product> byKeyword = productDAO.findFiltered("iphone", null, null, 1, 10);
        assertEquals((int) Math.min(10, iphoneCount), byKeyword.size());
        assertTrue(byKeyword.stream().anyMatch(p -> "iPhone 15 128GB".equals(p.getProductName())));

        long rtxCount = productDAO.countFiltered("RTX", null, null);
        assertTrue(rtxCount >= 2L,
                "Tìm từ khóa 'RTX' trên cột specs phải trả về ít nhất 2 laptop gaming mẫu");
        List<Product> bySpecs = productDAO.findFiltered("RTX", null, null, 1, 10);
        assertEquals((int) Math.min(10, rtxCount), bySpecs.size());

        // Kiểm tra chống tràn số offset khi page = Integer.MAX_VALUE -> không ném lỗi SQL Server, trả rỗng
        List<Product> overflowPage = assertDoesNotThrow(
                () -> productDAO.findFiltered(null, null, null, Integer.MAX_VALUE, 10));
        assertNotNull(overflowPage);
        assertTrue(overflowPage.isEmpty(), "page = Integer.MAX_VALUE phải trả về danh sách rỗng an toàn");

        // Lọc theo danh mục Điện thoại (id=1) -> tối thiểu 2 sản phẩm mẫu và tất cả thuộc Điện thoại
        long phoneCount = productDAO.countFiltered(null, 1, null);
        assertTrue(phoneCount >= 2L);
        List<Product> phones = productDAO.findFiltered(null, 1, null, 1, 10);
        assertEquals((int) Math.min(10, phoneCount), phones.size());
        for (Product p : phones) {
            assertEquals(1, p.getCategoryId());
            assertEquals("Điện thoại", p.getCategoryName());
        }

        // Lọc theo trạng thái: tổng available + unavailable == tổng sản phẩm; ID 12 nằm trong unavailable
        long total = productDAO.countFiltered(null, null, null);
        long availCount = productDAO.countFiltered(null, null, "available");
        long unavailCount = productDAO.countFiltered(null, null, "unavailable");
        assertEquals(total, availCount + unavailCount);
        assertTrue(unavailCount >= 1L);
        long outOfStockCount = productDAO.countFiltered(null, null, "out_of_stock");
        assertTrue(outOfStockCount >= 1L);
        List<Product> outOfStockList = productDAO.findFiltered(null, null, "out_of_stock", 1, 10);
        assertFalse(outOfStockList.isEmpty());
        assertTrue(outOfStockList.stream().allMatch(p -> p.getStockQuantity() == 0));

        List<Product> unavailable = productDAO.findFiltered(null, null, "unavailable", 1, 10);
        assertTrue(unavailable.stream().anyMatch(p -> p.getProductId() == 12 && !p.isAvailable()));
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
        long countBefore = productDAO.countFiltered(null, null, null);
        int newId = -1;
        String suffix = String.valueOf(System.currentTimeMillis());
        String initialName = "Sản phẩm tạm " + suffix;
        String updatedName = "Sản phẩm cập nhật " + suffix;

        try {
            // 1. Insert sản phẩm tạm vào danh mục Điện thoại (id=1) kèm imageUrl
            Product draft = new Product();
            draft.setCategoryId(1);
            draft.setProductName("  " + initialName + "  ");
            draft.setSpecs("  Chip test | RAM 8GB  ");
            draft.setPrice(new BigDecimal("12500000"));
            draft.setStockQuantity(10);
            draft.setAvailable(true);
            draft.setImageUrl("  /assets/images/products/default-product.svg  ");

            newId = productDAO.insert(draft);
            assertTrue(newId > 0, "insert phải trả về product_id tự tăng > 0");

            Product created = productDAO.findById(newId);
            assertNotNull(created);
            assertEquals(initialName, created.getProductName());
            assertEquals("Chip test | RAM 8GB", created.getSpecs());
            assertEquals(0, new BigDecimal("12500000").compareTo(created.getPrice()));
            assertEquals(10, created.getStockQuantity());
            assertTrue(created.isAvailable());
            assertEquals("/assets/images/products/default-product.svg", created.getImageUrl());
            assertEquals(1, created.getCategoryId());
            assertEquals("Điện thoại", created.getCategoryName());

            Product publicCreated = productDAO.findPublicById(newId);
            assertNotNull(publicCreated);
            assertEquals("/assets/images/products/default-product.svg", publicCreated.getImageUrl());

            // 2. Update đổi tên, giá, tồn kho, chuyển danh mục và xóa imageUrl (trống -> null)
            created.setCategoryId(9);
            created.setProductName(updatedName);
            created.setSpecs("Core i7 | RTX 4060");
            created.setPrice(new BigDecimal("29990000"));
            created.setStockQuantity(5);
            created.setAvailable(true);
            created.setImageUrl("   ");
            assertTrue(productDAO.update(created), "update phải trả về true");

            Product updated = productDAO.findById(newId);
            assertNotNull(updated);
            assertEquals(updatedName, updated.getProductName());
            assertEquals("Core i7 | RTX 4060", updated.getSpecs());
            assertEquals(0, new BigDecimal("29990000").compareTo(updated.getPrice()));
            assertEquals(5, updated.getStockQuantity());
            assertNull(updated.getImageUrl(), "imageUrl chỉ có khoảng trắng phải lưu thành null");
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

        // 5. Xác nhận bảng Products giữ nguyên đúng số dòng trước khi chạy test
        assertEquals(countBefore, productDAO.countFiltered(null, null, null));
    }

    @Test
    void truyVanCongKhai_anSanPhamNgungBanVaGopDanhMucConVaSapXep() {
        // 1. Tổng sản phẩm công khai phải khớp số sản phẩm đang bán (is_available = 1, ẩn ID 12)
        long expectedPublic = productDAO.countFiltered(null, null, "available");
        assertTrue(expectedPublic >= 11L);
        assertEquals(expectedPublic, productDAO.countPublicProducts(null, null),
                "Phía khách hàng chỉ được thấy đúng các sản phẩm đang bán (is_available = 1)");

        // 2. findPublicById ẩn ID 12, hiển thị ID 5 kèm categoryName
        assertNull(productDAO.findPublicById(12), "Sản phẩm ngừng bán (ID 12) phải trả null");
        Product msi = productDAO.findPublicById(5);
        assertNotNull(msi, "Sản phẩm hết hàng nhưng đang bán (ID 5) vẫn hiển thị công khai");
        assertEquals("MSI Katana 15", msi.getProductName());
        assertEquals(0, msi.getStockQuantity());
        assertEquals("Laptop gaming", msi.getCategoryName());

        // 3. Lọc theo danh mục cha tự động gộp sản phẩm ở danh mục con
        long laptopCount = productDAO.countPublicProducts(null, 2);
        assertTrue(laptopCount >= 3L);
        List<Product> laptops = productDAO.findPublicProducts(null, 2, "newest", 1, 20);
        assertEquals((int) Math.min(20, laptopCount), laptops.size());

        long compCount = productDAO.countPublicProducts(null, 3);
        assertTrue(compCount >= 3L);
        List<Product> components = productDAO.findPublicProducts(null, 3, "newest", 1, 20);
        assertEquals((int) Math.min(20, compCount), components.size());

        // Lọc từ khóa trên specs ("RTX") -> ít nhất 2 laptop gaming
        long rtxPublic = productDAO.countPublicProducts("RTX", null);
        assertTrue(rtxPublic >= 2L);
        List<Product> rtxProducts = productDAO.findPublicProducts("RTX", null, "newest", 1, 20);
        assertEquals((int) Math.min(20, rtxPublic), rtxProducts.size());

        // 4. Kiểm tra sắp xếp price_asc và price_desc đúng thứ tự
        List<Product> asc = productDAO.findPublicProducts(null, null, "price_asc", 1, 50);
        assertEquals((int) expectedPublic, asc.size());
        for (int i = 1; i < asc.size(); i++) {
            assertTrue(asc.get(i - 1).getPrice().compareTo(asc.get(i).getPrice()) <= 0,
                    "price_asc phải tăng dần theo giá");
        }

        List<Product> desc = productDAO.findPublicProducts(null, null, "price_desc", 1, 50);
        assertEquals((int) expectedPublic, desc.size());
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

        // Xem Dell Inspiron 15 (id=3, cat=8, cha=2 Laptop) -> gợi ý các laptop khác, không gồm id=3
        List<Product> related = productDAO.findRelatedPublicProducts(8, 3, 4);
        assertTrue(related.size() >= 2 && related.size() <= 4);
        for (Product p : related) {
            assertNotEquals(3, p.getProductId());
            assertTrue(p.isAvailable());
        }
    }
}
