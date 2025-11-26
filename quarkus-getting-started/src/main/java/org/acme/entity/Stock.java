package org.acme.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
@Subselect("SELECT s.id, p.name as productName, s.quantity, p.minimum_threshold as minimumThreshold, p.category, s.last_updated as lastUpdated, " +
           "CASE WHEN s.quantity <= 0 THEN 'OUT_OF_STOCK' " +
           "WHEN s.quantity <= p.minimum_threshold THEN 'LOW_STOCK' " +
           "ELSE 'IN_STOCK' END as status " +
           "FROM products p JOIN stocks s ON p.id = s.product_id")
@Immutable
public class Stock {
    
    // Removed the listAll() method
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productName;
    private Integer quantity;
    private Integer minimumThreshold;
    private String category;
    private LocalDateTime lastUpdated;
    private String status; // "IN_STOCK", "LOW_STOCK", "OUT_OF_STOCK"

    // Getters and setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getMinimumThreshold() {
        return minimumThreshold;
    }

    public void setMinimumThreshold(Integer minimumThreshold) {
        this.minimumThreshold = minimumThreshold;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}