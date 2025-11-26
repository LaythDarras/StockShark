package org.acme.service;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

import org.acme.model.LoginResponse;
import org.acme.model.User;
import org.mindrot.jbcrypt.BCrypt;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;

@ApplicationScoped
public class AuthServiceUpdated {
    
    @Inject
    EntityManager em;
    
    public LoginResponse authenticate(String email, String password) {
        try {
            User user = em.createQuery(
                "SELECT u FROM User u WHERE u.email = :email", User.class)
                .setParameter("email", email)
                .getSingleResult();

            if (user != null && BCrypt.checkpw(password, user.getPassword())) {
                if (!"approved".equalsIgnoreCase(user.getApprovalStatus())) {
                    throw new SecurityException("User is not approved yet.");
                }
                String token = generateToken(email);
                return new LoginResponse("Authentication successful", token);
            }
        } catch (NoResultException e) {
            // User not found
        }
        throw new SecurityException("Invalid credentials. Please check your email and password.");
    }

    public String hashPassword(String plainTextPassword) {
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt());
    }

    protected String generateToken(String email) {
        Set<String> groups = new HashSet<>();
        groups.add("user");
        groups.add("REPORT_GENERATOR"); // Add the required role here
        
        return Jwt.issuer("https://example.com/issuer")
                 .subject(email)
                 .groups(groups)
                 .expiresIn(Duration.ofHours(24))
                 .sign();
    }
}
