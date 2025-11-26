package org.acme.repository;

import java.util.List;

import org.acme.entity.Product;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProductRepository {

    @PersistenceContext
    EntityManager em;

    public List<Product> listAll() {
        return em.createQuery("SELECT p FROM Product p", Product.class).getResultList();
    }

    @Transactional
    public Product create(Product product) {
        // Check if product with same name already exists
        Long count = em.createQuery("SELECT COUNT(p) FROM Product p WHERE p.name = :name", Long.class)
                     .setParameter("name", product.getName())
                     .getSingleResult();
        
        if (count > 0) {
            throw new RuntimeException("Product with name '" + product.getName() + "' already exists");
        }
        
        em.persist(product);
        return product;
    }

    @Transactional
    public Product update(Product product) {
        return em.merge(product);
    }

    public Product findById(Long id) {
        return em.find(Product.class, id);
    }

    public long count(String whereClause) {
        String query = "SELECT COUNT(p) FROM Product p";
        if (whereClause != null && !whereClause.isEmpty()) {
            query += " WHERE " + whereClause;
        }
        return em.createQuery(query, Long.class)
                .getSingleResult();
    }

    @Transactional
    public void delete(Long id) {
        Product product = findById(id);
        if (product != null) {
            em.remove(product);
        }
    }
}
