package org.acme.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.acme.model.User;
import org.jboss.logging.Logger;

@ApplicationScoped
public class UserRepository implements PanacheRepository<User> {
    private static final Logger LOG = Logger.getLogger(UserRepository.class);
    
    public User findByEmail(String email) {
        LOG.debugf("Finding user by email: %s", email);
        try {
            return find("email", email).firstResult();
        } catch (Exception e) {
            LOG.errorf("Error finding user by email: %s", e.getMessage());
            return null;
        }
    }
    
    public boolean existsByEmail(String email) {
        LOG.debugf("Checking if user exists with email: %s", email);
        try {
            return count("email", email) > 0;
        } catch (Exception e) {
            LOG.errorf("Error checking email existence: %s", e.getMessage());
            return false;
        }
    }

    @Transactional
    public User persistUser(User user) {
        LOG.debugf("Persisting user with email: %s", user.getEmail());
        try {
            persist(user);
            return user;
        } catch (Exception e) {
            LOG.errorf("Error persisting user: %s", e.getMessage());
            throw new RuntimeException("Failed to create user", e);
        }
    }
}