package org.acme.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.acme.dto.PaginatedResponse;
import org.acme.entity.Product;
import org.acme.entity.StockTransaction;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class StockService {

    @Inject
    EntityManager em;

    public PaginatedResponse<Product> getAllStock(int page, int size, 
            String productName, String category, String status, 
            Double minPrice, Double maxPrice,
            java.time.LocalDateTime lastUpdatedStart, java.time.LocalDateTime lastUpdatedEnd) {
        
        StringBuilder queryBuilder = new StringBuilder("SELECT p FROM Product p WHERE 1=1");
        StringBuilder countBuilder = new StringBuilder("SELECT COUNT(p) FROM Product p WHERE 1=1");
        
        if (productName != null && !productName.isEmpty()) {
            queryBuilder.append(" AND LOWER(p.name) LIKE LOWER(:productName)");
            countBuilder.append(" AND LOWER(p.name) LIKE LOWER(:productName)");
        }
        if (category != null && !category.isEmpty()) {
            queryBuilder.append(" AND LOWER(p.category) = LOWER(:category)");
            countBuilder.append(" AND LOWER(p.category) = LOWER(:category)");
        }
        if (status != null && !status.isEmpty()) {
            switch(status.toUpperCase()) {
                case "LOW":
                    queryBuilder.append(" AND p.currentStock <= p.minLevel AND p.currentStock > 0");
                    countBuilder.append(" AND p.currentStock <= p.minLevel AND p.currentStock > 0");
                    break;
                case "OUT":
                    queryBuilder.append(" AND p.currentStock = 0");
                    countBuilder.append(" AND p.currentStock = 0");
                    break;
                case "IN":
                    queryBuilder.append(" AND p.currentStock > p.minLevel");
                    countBuilder.append(" AND p.currentStock > p.minLevel");
                    break;
            }
        }
        if (minPrice != null) {
            queryBuilder.append(" AND p.unitPrice >= :minPrice");
            countBuilder.append(" AND p.unitPrice >= :minPrice");
        }
        if (maxPrice != null) {
            queryBuilder.append(" AND p.unitPrice <= :maxPrice");
            countBuilder.append(" AND p.unitPrice <= :maxPrice");
        }
        if (lastUpdatedStart != null) {
            queryBuilder.append(" AND p.lastUpdated >= :lastUpdatedStart");
            countBuilder.append(" AND p.lastUpdated >= :lastUpdatedStart");
        }
        if (lastUpdatedEnd != null) {
            queryBuilder.append(" AND p.lastUpdated <= :lastUpdatedEnd");
            countBuilder.append(" AND p.lastUpdated <= :lastUpdatedEnd");
        }

        var query = em.createQuery(queryBuilder.toString(), Product.class)
                .setFirstResult(page * size)
                .setMaxResults(size);
                
        var countQuery = em.createQuery(countBuilder.toString(), Long.class);

        // Set parameters
        if (productName != null && !productName.isEmpty()) {
            query.setParameter("productName", "%" + productName + "%");
            countQuery.setParameter("productName", "%" + productName + "%");
        }
        if (category != null && !category.isEmpty()) {
            query.setParameter("category", category);
            countQuery.setParameter("category", category);
        }
        if (minPrice != null) {
            query.setParameter("minPrice", minPrice);
            countQuery.setParameter("minPrice", minPrice);
        }
        if (maxPrice != null) {
            query.setParameter("maxPrice", maxPrice);
            countQuery.setParameter("maxPrice", maxPrice);
        }
        if (lastUpdatedStart != null) {
            query.setParameter("lastUpdatedStart", lastUpdatedStart);
            countQuery.setParameter("lastUpdatedStart", lastUpdatedStart);
        }
        if (lastUpdatedEnd != null) {
            query.setParameter("lastUpdatedEnd", lastUpdatedEnd);
            countQuery.setParameter("lastUpdatedEnd", lastUpdatedEnd);
        }

        List<Product> items = query.getResultList();
        long total = countQuery.getSingleResult();
                
        return new PaginatedResponse<>(items, page, size, total);
    }

    public PaginatedResponse<Product> getLowStock(int page, int size) {
        List<Product> items = em.createQuery(
                "SELECT p FROM Product p WHERE p.currentStock <= p.minLevel",
                Product.class)
                .setFirstResult(page * size)
                .setMaxResults(size)
                .getResultList();
                
        long total = em.createQuery(
                "SELECT COUNT(p) FROM Product p WHERE p.currentStock <= p.minLevel", 
                Long.class)
                .getSingleResult();
                
        return new PaginatedResponse<>(items, page, size, total);
    }

    @Transactional
    public Product updateStock(Long id, Product product) {
        Product existingProduct = em.find(Product.class, id);
        if (existingProduct != null) {
            existingProduct.setCurrentStock(product.getCurrentStock());
            existingProduct.setMinLevel(product.getMinLevel());
            existingProduct.setStatus(determineStatus(product.getCurrentStock(), product.getMinLevel()));
            // Remove manual setting of lastUpdated to allow DB trigger to update it
            // existingProduct.setLastUpdated(LocalDateTime.now());
            em.merge(existingProduct);
        }
        return existingProduct;
    }

    public Product getStock(Long id) {
        return em.find(Product.class, id);
    }

    @Transactional
    public boolean deleteStock(Long id) {
        Product product = em.find(Product.class, id);
        if (product != null) {
            em.remove(product);
            return true;
        }
        return false;
    }

    private String determineStatus(int quantity, int threshold) {
        if (quantity <= 0)
            return "OUT_OF_STOCK";
        if (quantity <= threshold)
            return "LOW_STOCK";
        return "IN_STOCK";
    }

    public int getTotalProductCount() {
        return em.createQuery("SELECT COUNT(p) FROM Product p", Long.class)
                .getSingleResult()
                .intValue();
    }

    public Map<String, Integer> getStockStats() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("totalStock", getTotalStock());
        stats.put("lowStock", getLowStockCount());
        stats.put("outOfStock", getOutOfStockCount());
        return stats;
    }

    @Transactional
    public StockTransaction addTransaction(StockTransaction transaction) {
        transaction.setTransactionDate(LocalDateTime.now());
        em.persist(transaction);

        // Update product stock
        Product product = transaction.getProduct();
        
        if (transaction.getType().equals("TAKE_OUT")) {
            product.setCurrentStock(product.getCurrentStock() - transaction.getQuantity());
        } else {
            product.setCurrentStock(product.getCurrentStock() + transaction.getQuantity());
        }
        em.merge(product);

        return transaction;
    }

    public List<StockTransaction> getAllTransactions() {
        return em.createQuery("SELECT t FROM StockTransaction t", StockTransaction.class).getResultList();
    }

    private int getTotalStock() {
        return em.createQuery("SELECT COUNT(p) FROM Product p", Long.class)
                .getSingleResult()
                .intValue();
    }

    private int getLowStockCount() {
        return em.createQuery("SELECT COUNT(p) FROM Product p WHERE p.currentStock <= p.minLevel", Long.class)
                .getSingleResult()
                .intValue();
    }

    private int getOutOfStockCount() {
        return em.createQuery("SELECT COUNT(p) FROM Product p WHERE p.currentStock = 0", Long.class)
                .getSingleResult()
                .intValue();
    }
}
