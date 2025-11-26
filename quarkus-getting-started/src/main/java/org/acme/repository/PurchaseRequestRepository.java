
package org.acme.repository;

import org.acme.entity.PurchaseRequest;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PurchaseRequestRepository implements PanacheRepository<PurchaseRequest> {
}
