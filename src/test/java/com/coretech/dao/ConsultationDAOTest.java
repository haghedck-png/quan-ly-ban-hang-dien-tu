package com.coretech.dao;

import com.coretech.entity.ConsultationRequest;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsultationDAOTest {

    private final ConsultationDAO dao = new ConsultationDAO();

    @Test
    void validation_chanPurposeBudgetNoteKhongHopLe() {
        assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                dao.create(5, "Crypto Mining", new BigDecimal("25000000"), "Cần máy đào"));
        assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                dao.create(5, "Gaming", new BigDecimal("500000"), "Ngân sách quá thấp"));
        assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                dao.create(5, "Gaming", new BigDecimal("600000000"), "Ngân sách vượt trần"));
        assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                dao.create(5, "Gaming", null, "Thiếu ngân sách"));
        assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                dao.create(5, "Gaming", new BigDecimal("25000000"), "   "));
    }

    @Test
    void lifecycle_createReplyCloseChongIdorVaChanSuaPhieuDaDong() {
        int createdId = 0;
        try {
            createdId = dao.create(5, "Gaming", new BigDecimal("25000000"), "Cần cấu hình chơi game 2K ổn định");
            assertTrue(createdId > 0);

            int targetId = createdId;
            List<ConsultationRequest> customerList = dao.findByCustomerId(5);
            ConsultationRequest found = customerList.stream()
                    .filter(r -> r.getRequestId() == targetId)
                    .findFirst()
                    .orElse(null);
            assertNotNull(found);
            assertEquals(ConsultationRequest.STATUS_PENDING, found.getStatus());
            assertEquals("Gaming", found.getPurpose());
            assertNotNull(found.getCustomerName());

            // Reply -> ANSWERED
            assertTrue(dao.reply(createdId, 2, "- CPU Intel Core i5-12400F | 3.500.000 ₫\n- RAM Kingston Fury 16GB | 950.000 ₫"));
            ConsultationRequest answered = dao.findAll("ANSWERED").stream()
                    .filter(r -> r.getRequestId() == targetId)
                    .findFirst()
                    .orElse(null);
            assertNotNull(answered);
            assertEquals(ConsultationRequest.STATUS_ANSWERED, answered.getStatus());
            assertEquals(Integer.valueOf(2), answered.getStaffId());
            assertNotNull(answered.getStaffName());
            assertNotNull(answered.getUpdatedDate());

            // IDOR: customer 6 cannot close customer 5's consultation request
            assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                    dao.close(targetId, 6, false));

            // Owner customer 5 closes own request -> CLOSED
            assertTrue(dao.close(createdId, 5, false));

            // Reply on CLOSED request must be blocked
            assertThrows(ConsultationDAO.ConsultationBusinessException.class, () ->
                    dao.reply(targetId, 2, "Cố gắng sửa phiếu đã đóng"));
        } finally {
            if (createdId > 0) {
                deleteTestRequest(createdId);
            }
        }
    }

    private void deleteTestRequest(int requestId) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery("DELETE FROM ConsultationRequest c WHERE c.requestId = :id")
                    .setParameter("id", requestId)
                    .executeUpdate();
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
        } finally {
            em.close();
        }
    }
}
