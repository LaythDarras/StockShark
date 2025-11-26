package org.acme.repository;

import java.util.List;

import org.acme.entity.ReportEntity;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ReportRepository implements PanacheRepository<ReportEntity> {
    // Additional custom queries can be added here if needed

    public List<ReportSummary> listAllSummaries() {
        return getEntityManager().createQuery(
            "SELECT new org.acme.rest.ReportResource$ReportSummary(r.id, r.name, r.createdAt) FROM ReportEntity r",
            ReportSummary.class)
            .getResultList();
    }

    public static class ReportSummary {
        public Long id;
        public String name;
        public java.time.LocalDateTime createdAt;

        public ReportSummary(Long id, String name, java.time.LocalDateTime createdAt) {
            this.id = id;
            this.name = name;
            this.createdAt = createdAt;
        }
    }
}
