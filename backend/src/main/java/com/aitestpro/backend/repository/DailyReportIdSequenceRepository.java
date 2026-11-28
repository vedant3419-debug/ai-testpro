package com.aitestpro.backend.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class DailyReportIdSequenceRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public long nextVal() {
        Number current = (Number) entityManager
                .createNativeQuery("SELECT next_val FROM daily_report_id_seq WHERE id = 1 FOR UPDATE")
                .getSingleResult();
        long next = current.longValue();
        entityManager.createNativeQuery("UPDATE daily_report_id_seq SET next_val = :v WHERE id = 1")
                .setParameter("v", next + 1)
                .executeUpdate();
        return next;
    }
}
