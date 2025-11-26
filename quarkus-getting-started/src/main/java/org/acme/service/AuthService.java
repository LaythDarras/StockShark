package org.acme.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.acme.exception.RegistrationException;
import org.acme.model.LoginRequest;
import org.acme.model.LoginResponse;
import org.acme.model.SignUpRequest;
import org.acme.model.User;
import org.acme.model.UserRegistrationDTO;
import org.acme.repository.UserRepository;
import org.acme.security.PasswordEncoder;
import org.jboss.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AuthService {
    private static final Logger LOG = Logger.getLogger(AuthService.class);

    @Inject
    UserRepository userRepository;

    @Inject
    PasswordEncoder passwordEncoder;

    @Inject
    JWTParser parser;

    public LoginResponse authenticate(String email, String password) {
        LOG.infof("Authenticating user: %s", email);
        User user = userRepository.findByEmail(email);
        
        if (user == null) {
            LOG.warn("User not found");
            throw new SecurityException("Invalid credentials");
        }

        if (!verifyPassword(password, user.getPassword())) {
            LOG.warn("Invalid password");
            throw new SecurityException("Invalid credentials");
        }

        // Check approval status
        if (!"approved".equalsIgnoreCase(user.getApprovalStatus())) {
            LOG.warn("User not approved: " + user.getApprovalStatus());
            throw new SecurityException("User not approved");
        }

        String token = generateToken(user);
        return new LoginResponse("Authentication successful", token);
    }

    public String authenticateUser(LoginRequest loginRequest) {
        LOG.infof("Authenticating user: %s", loginRequest.getEmail());
        User user = userRepository.findByEmail(loginRequest.getEmail());
        
        if (user == null) {
            LOG.warn("User not found: " + loginRequest.getEmail());
            throw new IllegalArgumentException("Invalid credentials");
        }

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            LOG.warn("Invalid password for user: " + loginRequest.getEmail());
            throw new IllegalArgumentException("Invalid credentials");
        }

        // Check approval status
        if (!"approved".equalsIgnoreCase(user.getApprovalStatus())) {
            LOG.warn("User not approved: " + user.getApprovalStatus());
            throw new IllegalArgumentException("User not approved");
        }

        return generateToken(user);
    }

    private boolean verifyPassword(String plainPassword, String hashedPassword) {
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            LOG.errorf("Error verifying password: %s", e.getMessage());
            return false;
        }
    }

    private String generateToken(User user) {
        Set<String> groups = new HashSet<>();
        groups.add("user");
        
        return Jwt.issuer("https://example.com/issuer")
                 .subject(user.getEmail())
                 .groups(groups)
                 .expiresIn(Duration.ofHours(24))
                 .sign();
    }

    @Transactional
    public User registerUser(SignUpRequest request) {
        LOG.info("Registering new user: " + request.getEmail());
        
        User existingUser = userRepository.findByEmail(request.getEmail());
        if (existingUser != null) {
            LOG.warn("Email already registered: " + request.getEmail());
            throw new IllegalArgumentException("Email already registered");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setApprovalStatus("pending");
        user.setCreatedAt(LocalDateTime.now());

        try {
            userRepository.persist(user);
            LOG.info("User registered successfully: " + user.getEmail());
            return user;
        } catch (Exception e) {
            LOG.error("Failed to register user", e);
            throw new RuntimeException("Failed to register user", e);
        }
    }

    @Transactional
    public User registerUser(UserRegistrationDTO registrationDTO) throws RegistrationException {
        try {
            SignUpRequest request = new SignUpRequest();
            request.setEmail(registrationDTO.getEmail());
            request.setPassword(registrationDTO.getPassword());
            request.setFullName(registrationDTO.getFullName());
            
            return registerUser(request);
        } catch (IllegalArgumentException e) {
            throw new RegistrationException(e.getMessage());
        }
    }

    public String validateToken(String token) throws SecurityException {
        try {
            var jwt = parser.parse(token);
            String userEmail = jwt.getSubject();
            LOG.infof("Token validated for user: %s", userEmail);
            return userEmail;
        } catch (ParseException e) {
            LOG.error("Token validation failed", e);
            throw new SecurityException("Invalid token");
        }
    }

    public List<User> getAllUsers() {
        LOG.info("Retrieving all users");
        return userRepository.listAll();
    }
}
