package com.coretech.dao;

import com.coretech.entity.Supplier;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SupplierDAO {

    public static final int MAX_NAME_LENGTH = 150;
    public static final int MAX_CONTACT_LENGTH = 255;
    private static final int MAX_KEYWORD_LENGTH = 100;

    public static class SupplierBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public SupplierBusinessException(String message) {
            super(message);
        }
    }

    public List<Supplier> findAll() {
        return findAll(null);
    }

    public List<Supplier> findAll(String keyword) {
        String trimmedKw = normalizeKeyword(keyword);
        StringBuilder jpql = new StringBuilder("SELECT s FROM Supplier s");
        if (!trimmedKw.isEmpty()) {
            jpql.append(" WHERE LOWER(s.supplierName) LIKE :kw ESCAPE '!' ")
                .append("OR LOWER(COALESCE(s.contactInfo, '')) LIKE :kw ESCAPE '!'");
        }
        jpql.append(" ORDER BY s.supplierId ASC");

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Supplier> query = em.createQuery(jpql.toString(), Supplier.class);
            if (!trimmedKw.isEmpty()) {
                query.setParameter("kw", "%" + escapeLike(trimmedKw.toLowerCase(Locale.ROOT)) + "%");
            }
            List<Supplier> suppliers = query.getResultList();
            Map<Integer, Long> receiptCounts = loadReceiptCounts(em);
            for (Supplier s : suppliers) {
                s.setReceiptCount(receiptCounts.getOrDefault(s.getSupplierId(), 0L));
                em.detach(s);
            }
            return suppliers;
        } finally {
            em.close();
        }
    }

    public Supplier findById(int supplierId) {
        if (supplierId <= 0) {
            return null;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Supplier s = em.find(Supplier.class, supplierId);
            if (s == null) {
                return null;
            }
            Long cnt = em.createQuery(
                            "SELECT COUNT(sr) FROM StockReceipt sr WHERE sr.supplierId = :id",
                            Long.class)
                    .setParameter("id", supplierId)
                    .getSingleResult();
            s.setReceiptCount(cnt != null ? cnt : 0L);
            em.detach(s);
            return s;
        } finally {
            em.close();
        }
    }

    public int create(String supplierName, String contactInfo, BigDecimal debtAmount) {
        String cleanName = validateName(supplierName);
        String cleanContact = validateContact(contactInfo);
        BigDecimal cleanDebt = validateDebt(debtAmount);

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Supplier supplier = new Supplier();
            supplier.setSupplierName(cleanName);
            supplier.setContactInfo(cleanContact);
            supplier.setDebtAmount(cleanDebt);
            em.persist(supplier);
            em.flush();
            int generatedId = supplier.getSupplierId();
            tx.commit();
            return generatedId;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean update(int supplierId, String supplierName, String contactInfo, BigDecimal debtAmount) {
        if (supplierId <= 0) {
            throw new SupplierBusinessException("Mã nhà cung cấp không hợp lệ.");
        }
        String cleanName = validateName(supplierName);
        String cleanContact = validateContact(contactInfo);
        BigDecimal cleanDebt = validateDebt(debtAmount);

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Supplier existing = em.find(Supplier.class, supplierId);
            if (existing == null) {
                tx.rollback();
                throw new SupplierBusinessException("Không tìm thấy nhà cung cấp #" + supplierId + ".");
            }
            existing.setSupplierName(cleanName);
            existing.setContactInfo(cleanContact);
            existing.setDebtAmount(cleanDebt);
            em.merge(existing);
            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean delete(int supplierId) {
        if (supplierId <= 0) {
            throw new SupplierBusinessException("Mã nhà cung cấp không hợp lệ.");
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Supplier existing = em.find(Supplier.class, supplierId);
            if (existing == null) {
                tx.rollback();
                throw new SupplierBusinessException("Không tìm thấy nhà cung cấp #" + supplierId + " để xóa.");
            }
            Long receiptCnt = em.createQuery(
                            "SELECT COUNT(sr) FROM StockReceipt sr WHERE sr.supplierId = :id",
                            Long.class)
                    .setParameter("id", supplierId)
                    .getSingleResult();
            if (receiptCnt != null && receiptCnt > 0) {
                tx.rollback();
                throw new SupplierBusinessException("Không thể xóa nhà cung cấp đã phát sinh phiếu nhập kho.");
            }
            em.remove(existing);
            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private Map<Integer, Long> loadReceiptCounts(EntityManager em) {
        Map<Integer, Long> counts = new HashMap<>();
        List<Object[]> rows = em.createQuery(
                        "SELECT sr.supplierId, COUNT(sr) FROM StockReceipt sr GROUP BY sr.supplierId",
                        Object[].class)
                .getResultList();
        for (Object[] row : rows) {
            if (row[0] instanceof Number id && row[1] instanceof Number cnt) {
                counts.put(id.intValue(), cnt.longValue());
            }
        }
        return counts;
    }

    private String validateName(String raw) {
        String trimmed = raw != null ? raw.trim() : "";
        if (trimmed.isEmpty()) {
            throw new SupplierBusinessException("Vui lòng nhập tên nhà cung cấp.");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new SupplierBusinessException("Tên nhà cung cấp không được vượt quá " + MAX_NAME_LENGTH + " ký tự.");
        }
        return trimmed;
    }

    private String validateContact(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_CONTACT_LENGTH) {
            throw new SupplierBusinessException(
                    "Thông tin liên hệ không được vượt quá " + MAX_CONTACT_LENGTH + " ký tự.");
        }
        return trimmed;
    }

    private BigDecimal validateDebt(BigDecimal raw) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        if (raw.compareTo(BigDecimal.ZERO) < 0) {
            throw new SupplierBusinessException("Công nợ nhà cung cấp không được âm.");
        }
        return raw;
    }

    private String normalizeKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > MAX_KEYWORD_LENGTH ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                  .replace("%", "!%")
                  .replace("_", "!_");
    }
}
