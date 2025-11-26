package org.acme.service;

import java.util.List;

import org.acme.entity.User;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserService {

    @Inject
    EntityManager em;

    public List<User> getPendingUsers(jakarta.ws.rs.core.SecurityContext securityContext) {
        if (securityContext == null || securityContext.getUserPrincipal() == null) {
            return java.util.Collections.emptyList();
        }
        String email = securityContext.getUserPrincipal().getName();
        if (!"admin@linsoft.com".equals(email)) {
            return java.util.Collections.emptyList();
        }
        TypedQuery<User> query = em.createQuery(
            "SELECT u FROM User u WHERE u.approvalStatus = :status", User.class);
        query.setParameter("status", "pending");
        return query.getResultList();
    }

    public User getCurrentUser() {
        // TODO: Implement method to get current authenticated user from security context
        // Placeholder implementation returns null
        return null;
    }

    public User getCurrentUser(jakarta.ws.rs.core.SecurityContext securityContext) {
        if (securityContext == null || securityContext.getUserPrincipal() == null) {
            return null;
        }
        String email = securityContext.getUserPrincipal().getName();
        TypedQuery<User> query = em.createQuery("SELECT u FROM User u WHERE u.email = :email", User.class);
        query.setParameter("email", email);
        List<User> users = query.getResultList();
        if (users.isEmpty()) {
            return null;
        }
        return users.get(0);
    }

    @Transactional
    public void approveUser(Long userId) {
        User user = em.find(User.class, userId);
        if (user != null) {
            user.setApprovalStatus("approved");
            em.merge(user);
        }
    }

    @Transactional
    public void rejectUser(Long userId) {
        User user = em.find(User.class, userId);
        if (user != null) {
            user.setApprovalStatus("rejected");
            em.merge(user);
        }
    }
}
