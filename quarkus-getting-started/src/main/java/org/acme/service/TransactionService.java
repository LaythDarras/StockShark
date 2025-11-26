package org.acme.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.acme.dto.PaginatedResponse;
import org.acme.entity.Product;
import org.acme.entity.Transaction;
import org.acme.entity.Transaction.TransactionType;
import org.acme.repository.ProductRepository;
import org.acme.repository.TransactionRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class TransactionService {

    @Inject
    TransactionRepository transactionRepository;

    @Inject
    ProductRepository productRepository;

    public PaginatedResponse<Transaction> getAllTransactions(
            int page, 
            int size, 
            String type,
            String fromDate,
            String toDate) {
        try {
            LocalDateTime startDateTime = null;
            LocalDateTime endDateTime = null;
            
            // Parse dates first and convert to LocalDateTime start and end of day
            try {
                if (fromDate != null && !fromDate.isEmpty()) {
                    startDateTime = LocalDate.parse(fromDate).atStartOfDay();
                }
                if (toDate != null && !toDate.isEmpty()) {
                    endDateTime = LocalDate.parse(toDate).atTime(23, 59, 59);
                }
            } catch (Exception e) {
                throw new WebApplicationException("Invalid date format. Use YYYY-MM-DD", 
                    Response.Status.BAD_REQUEST);
            }
            
            // Handle repository call separately
            try {
                return transactionRepository.findAllPaginated(
                    page, 
                    size, 
                    type,
                    startDateTime,
                    endDateTime);
            } catch (IllegalArgumentException e) {
                throw new WebApplicationException(e.getMessage(), 
                    Response.Status.BAD_REQUEST);
            }
        } catch (WebApplicationException e) {
            throw e;
        } catch (Exception e) {
            throw new WebApplicationException("Failed to get transactions: " + e.getMessage(),
                Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public Transaction createTransaction(Transaction transaction) {
        try {
            Product product = productRepository.findById(transaction.getProduct().getId());
            if (product == null) {
                throw new WebApplicationException("Product not found", Response.Status.BAD_REQUEST);
            }

            if (transaction.getType() == TransactionType.TAKE_OUT) {
                if (product.getCurrentStock() < transaction.getQuantity()) {
                    throw new WebApplicationException("Insufficient stock", Response.Status.BAD_REQUEST);
                }
                product.setCurrentStock(product.getCurrentStock() - transaction.getQuantity());
            } else {
                product.setCurrentStock(product.getCurrentStock() + transaction.getQuantity());
            }

            productRepository.update(product);
            transaction.setProduct(product); // Set managed product entity to transaction
            return transactionRepository.create(transaction);
        } catch (Exception e) {
            e.printStackTrace(); // Log full stack trace to console or logs
            throw new WebApplicationException("Failed to create transaction: " + e.getMessage(),
                    Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    public PaginatedResponse<Transaction> getTransactionsByProduct(Long productId, int page, int size) {
        return transactionRepository.findByProductIdPaginated(productId, page, size);
    }

    public Map<LocalDate, Map<String, Object>> getDailyTransactionStats(String fromDate, String toDate) {
        LocalDate start = fromDate != null ? LocalDate.parse(fromDate) : LocalDate.now().minusMonths(1);
        LocalDate end = toDate != null ? LocalDate.parse(toDate) : LocalDate.now();
        return transactionRepository.getDailyStats(start, end);
    }

    public Map<String, Map<String, Object>> getMonthlyTransactionStats(int year) {
        return transactionRepository.getMonthlyStats(year);
    }
}
