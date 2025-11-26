package org.acme.service;

import java.util.List;
import java.util.stream.Collectors;

import org.acme.dto.ProductDTO;
import org.acme.entity.Product;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class ProductService {

    @Inject
    EntityManager em;

    public List<ProductDTO> getAllProductsFromView(int page, int size) {
        try {
            // Using native query since products_view is not a mapped entity
            List<Product> products = em.createNativeQuery(
                "SELECT id, name, category, \"currentStock\" AS current_stock, \"minLevel\" AS min_level, \"unitPrice\" AS unit_price, description " +
                "FROM products_view LIMIT :size OFFSET :offset", Product.class)
                .setParameter("size", size)
                .setParameter("offset", page * size)
                .getResultList();
            
            return products.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
        } catch (PersistenceException e) {
            throw new WebApplicationException("Failed to fetch products from view",
                    Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    public List<ProductDTO> getAllProducts(int page, int size) {
        try {
            TypedQuery<Product> query = em.createQuery("SELECT p FROM Product p", Product.class);
            query.setFirstResult(page * size);
            query.setMaxResults(size);
            
            return query.getResultList().stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
        } catch (PersistenceException e) {
            throw new WebApplicationException("Failed to fetch products",
                    Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    private ProductDTO convertToDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setCategory(product.getCategory());
        dto.setCurrentStock(product.getCurrentStock());
        dto.setMinLevel(product.getMinLevel());
        dto.setUnitPrice(product.getUnitPrice());
        dto.setDescription(product.getDescription());
        return dto;
    }

    @Transactional
    public Product createProduct(Product product) {
        try {
            if (product.getId() != null) {
                throw new WebApplicationException("Product ID should not be provided",
                        Response.Status.BAD_REQUEST);
            }
            em.persist(product);
            return product;
        } catch (PersistenceException e) {
            throw new WebApplicationException("Failed to create product",
                    Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public Product updateProduct(Long id, Product product) {
        Product existingProduct = em.find(Product.class, id);
        if (existingProduct != null) {
            existingProduct.setName(product.getName());
            existingProduct.setCategory(product.getCategory());
            existingProduct.setCurrentStock(product.getCurrentStock());
            existingProduct.setMinLevel(product.getMinLevel());
            existingProduct.setUnitPrice(product.getUnitPrice());
            existingProduct.setDescription(product.getDescription());
            return em.merge(existingProduct);
        }
        return null;
    }

    @Transactional
    public boolean deleteProduct(Long id) {
        Product product = em.find(Product.class, id);
        if (product != null) {
            em.remove(product);
            return true;
        }
        return false;
    }
}