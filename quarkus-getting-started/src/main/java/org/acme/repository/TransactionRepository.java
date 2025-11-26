package org.acme.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.acme.dto.PaginatedResponse;
import org.acme.entity.Transaction;
import org.acme.entity.Transaction.TransactionType;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TransactionRepository {

    @PersistenceContext
    EntityManager em;

    public PaginatedResponse<Transaction> findAllPaginated(
            int page,
            int size,
            String type,
            LocalDateTime fromDate,
            LocalDateTime toDate) {
        
        String queryStr = "SELECT t FROM Transaction t WHERE 1=1";
        if (type != null) {
            queryStr += " AND t.type = :type";
        }
        if (fromDate != null) {
            queryStr += " AND t.transactionDate >= :fromDate";
        }
        if (toDate != null) {
            queryStr += " AND t.transactionDate <= :toDate";
        }
        queryStr += " ORDER BY t.transactionDate DESC";

        TypedQuery<Transaction> query = em.createQuery(queryStr, Transaction.class);
        
        if (type != null && !type.isEmpty()) {
            try {
                query.setParameter("type", TransactionType.valueOf(type));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid transaction type: " + type);
            }
        }
        if (fromDate != null) {
            query.setParameter("fromDate", fromDate);
        }
        if (toDate != null) {
            query.setParameter("toDate", toDate);
        }

        List<Transaction> results = query
            .setFirstResult(page * size)
            .setMaxResults(size)
            .getResultList();

        long total = countAll(type, fromDate, toDate);
        return new PaginatedResponse<>(results, page, size, total);
    }

    private long countAll(String type, LocalDateTime fromDate, LocalDateTime toDate) {
        String queryStr = "SELECT COUNT(t) FROM Transaction t WHERE 1=1";
        if (type != null) {
            queryStr += " AND t.type = :type";
        }
        if (fromDate != null) {
            queryStr += " AND t.transactionDate >= :fromDate";
        }
        if (toDate != null) {
            queryStr += " AND t.transactionDate <= :toDate";
        }

        TypedQuery<Long> query = em.createQuery(queryStr, Long.class);
        
        if (type != null && !type.isEmpty()) {
            try {
                query.setParameter("type", TransactionType.valueOf(type));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid transaction type: " + type);
            }
        }
        if (fromDate != null) {
            query.setParameter("fromDate", fromDate);
        }
        if (toDate != null) {
            query.setParameter("toDate", toDate);
        }

        return query.getSingleResult();
    }

    @Transactional
    public Transaction create(Transaction transaction) {
        em.persist(transaction);
        return transaction;
    }

    public Transaction findById(Long id) {
        return em.find(Transaction.class, id);
    }

    public PaginatedResponse<Transaction> findByProductIdPaginated(Long productId, int page, int size) {
        TypedQuery<Transaction> query = em.createQuery(
            "SELECT t FROM Transaction t WHERE t.product.id = :productId ORDER BY t.transactionDate DESC",
            Transaction.class)
            .setParameter("productId", productId)
            .setFirstResult(page * size)
            .setMaxResults(size);

        List<Transaction> results = query.getResultList();
        long total = countByProductId(productId);
        return new PaginatedResponse<>(results, page, size, total);
    }

    private long countByProductId(Long productId) {
        return em.createQuery(
            "SELECT COUNT(t) FROM Transaction t WHERE t.product.id = :productId", Long.class)
            .setParameter("productId", productId)
            .getSingleResult();
    }

    public Map<LocalDate, Map<String, Object>> getDailyStats(LocalDate start, LocalDate end) {
        // Convert LocalDate to LocalDateTime at start and end of day
        var startDateTime = start.atStartOfDay();
        var endDateTime = end.atTime(23, 59, 59, 999999999);

        // Implementation for daily statistics
        var results = em.createQuery(
            "SELECT FUNCTION('DATE', t.transactionDate) as day, " +
            "COUNT(t) as count, SUM(t.quantity) as totalQuantity " +
            "FROM Transaction t " +
            "WHERE t.transactionDate BETWEEN :start AND :end " +
            "GROUP BY FUNCTION('DATE', t.transactionDate)", Object[].class)
            .setParameter("start", startDateTime)
            .setParameter("end", endDateTime)
            .getResultList();

        // Log raw query results for debugging
        for (Object[] row : results) {
            System.out.println("Date: " + row[0] + ", Count: " + row[1] + ", TotalQuantity: " + row[2]);
        }

        return results.stream()
            .collect(java.util.stream.Collectors.toMap(
                arr -> {
                    if (arr[0] instanceof java.sql.Date) {
                        return ((java.sql.Date) arr[0]).toLocalDate();
                    } else if (arr[0] instanceof java.time.LocalDate) {
                        return (java.time.LocalDate) arr[0];
                    } else {
                        throw new IllegalStateException("Unexpected date type: " + arr[0].getClass());
                    }
                },
                arr -> Map.of(
                    "count", arr[1],
                    "totalQuantity", arr[2]
                )
            ));
    }

    public Map<String, Map<String, Object>> getMonthlyStats(int year) {
        // Implementation for monthly statistics
        return em.createQuery(
            "SELECT FUNCTION('MONTHNAME', t.transactionDate) as month, " +
            "COUNT(t) as count, SUM(t.quantity) as totalQuantity " +
            "FROM Transaction t " +
            "WHERE FUNCTION('YEAR', t.transactionDate) = :year " +
            "GROUP BY FUNCTION('MONTHNAME', t.transactionDate)", Object[].class)
            .setParameter("year", year)
            .getResultStream()
            .collect(java.util.stream.Collectors.toMap(
                arr -> (String) arr[0],
                arr -> Map.of(
                    "count", arr[1],
                    "totalQuantity", arr[2]
                )
            ));
    }
}
