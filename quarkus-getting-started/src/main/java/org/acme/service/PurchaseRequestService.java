  package org.acme.service;

import java.util.List;

import org.acme.entity.PurchaseRequest;
import org.acme.repository.PurchaseRequestRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class PurchaseRequestService {

    @Inject
    PurchaseRequestRepository repository;

    public List<PurchaseRequest> listAll() {
        return repository.list("FROM PurchaseRequest pr LEFT JOIN FETCH pr.product ORDER BY pr.id");
    }

    @Transactional
    public PurchaseRequest create(PurchaseRequest request) {
        repository.persist(request);
        return request;
    }

    @Transactional
    public PurchaseRequest updateStatus(Long id, String status, String justification) {
        // Validate status value
        List<String> validStatuses = List.of("Pending Approval", "Approved", "Completed", "Rejected");
        if (!validStatuses.contains(status)) {
            throw new IllegalArgumentException("Invalid status value: " + status + 
                ". Valid values are: " + validStatuses);
        }

        try {
            PurchaseRequest request = repository.findById(id);
            if (request == null) {
                throw new IllegalArgumentException("Purchase request not found with id: " + id);
            }

            // Additional validation based on current state
            if (request.status.equals("Completed") && !status.equals("Completed")) {
                throw new IllegalStateException("Cannot modify status of completed request");
            }

            // Check for database constraints
            if (status.equals("Rejected") && request.status.equals("Pending Approval")) {
                // Additional validation for rejection scenario
                if (justification == null || justification.isBlank()) {
                    throw new IllegalStateException("Rejection requires justification");
                }
                request.setJustification(justification);
            }

            String oldStatus = request.status;
            request.status = status;
            
            
            try {
                repository.persistAndFlush(request);
                return request;
            } catch (Exception e) {
                // Rollback transaction
                throw new RuntimeException("Database constraint violation", e);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update purchase request status: " + e.getMessage(), e);
        }
    }

    public PurchaseRequest findById(Long id) {
        return repository.find("FROM PurchaseRequest pr LEFT JOIN FETCH pr.product WHERE pr.id = ?1", id).firstResult();
    }
}
