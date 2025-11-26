package org.acme.resource;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.acme.exception.RegistrationException;
import org.acme.model.AuthResponse;
import org.acme.model.LoginRequest;
import org.acme.model.SignUpRequest;
import org.acme.model.TokenValidationResponse;
import org.acme.model.User;
import org.acme.model.UserRegistrationDTO;
import org.acme.service.AuthService;
import org.jboss.logging.Logger;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {
    private static final Logger LOG = Logger.getLogger(AuthResource.class);

    @Inject
    AuthService authService;

    @POST
    @Path("/signin")
    public Response signin(LoginRequest loginRequest) {
        LOG.infof("Received signin request for email: %s", loginRequest.getEmail());
        try {
            String token = authService.authenticateUser(loginRequest);
            LOG.info("Authentication successful");
            return Response.ok()
                         .entity(new AuthResponse(true, token, "Login successful"))
                         .build();
        } catch (IllegalArgumentException e) {
            LOG.warnf("Authentication failed: %s", e.getMessage());
            return Response.status(Response.Status.UNAUTHORIZED)
                         .entity(new AuthResponse(false, null, e.getMessage()))
                         .build();
        }
    }

    @OPTIONS
    @Path("/signin")
    public Response optionsSignin() {
        return Response.ok()
            .header("Access-Control-Allow-Origin", "http://localhost:3000")
            .header("Access-Control-Allow-Methods", "POST, OPTIONS")
            .header("Access-Control-Allow-Headers", "Content-Type, Accept, Origin, Authorization")
            .header("Access-Control-Allow-Credentials", "true")
            .header("Access-Control-Max-Age", "86400")
            .build();
    }

    @POST
    @Path("/signup")
    public Response signup(UserRegistrationDTO registrationDTO) {
        LOG.infof("Registration attempt for email: %s", registrationDTO.getEmail());
        LOG.debugf("Registration details: %s", registrationDTO);
        try {
            authService.registerUser(registrationDTO);
            return Response.status(Status.CREATED)
                         .entity(Map.of("message", "User registered successfully"))
                         .build();
        } catch (RegistrationException e) {
            LOG.error("Registration failed", e);
            return Response.status(Status.BAD_REQUEST)
                         .entity(Map.of("message", e.getMessage()))
                         .build();
        }
    }

    @OPTIONS
    @Path("/signup")
    public Response optionsSignup() {
        return Response.ok()
            .header("Access-Control-Allow-Origin", "http://localhost:3000")
            .header("Access-Control-Allow-Methods", "POST, OPTIONS")
            .header("Access-Control-Allow-Headers", "Content-Type, Accept, Origin, Authorization")
            .header("Access-Control-Allow-Credentials", "true")
            .header("Access-Control-Max-Age", "86400")
            .build();
    }

    @GET
    @Path("/validate")
    public Response validateToken(@HeaderParam("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Response.status(Response.Status.UNAUTHORIZED)
                         .entity(new TokenValidationResponse(false, "No valid token provided", null))
                         .build();
        }

        String token = authHeader.substring(7);
        try {
            String userEmail = authService.validateToken(token);
            return Response.ok(new TokenValidationResponse(true, "Token is valid", userEmail)).build();
        } catch (SecurityException e) {
            LOG.warn("Token validation failed", e);
            return Response.status(Response.Status.UNAUTHORIZED)
                         .entity(new TokenValidationResponse(false, e.getMessage(), null))
                         .build();
        }
    }

    @GET
    @Path("/test")
    public Response test() {
        return Response.ok(Map.of("message", "Auth API is working")).build();
    }

    @GET
    @Path("/users/test")
    public Response createTestUser() {
        try {
            // Generate unique email
            String timestamp = String.valueOf(System.currentTimeMillis());
            SignUpRequest request = new SignUpRequest();
            request.setEmail("test" + timestamp + "@example.com");
            request.setPassword("password123");
            request.setFullName("Test User");
            
            User user = authService.registerUser(request);
            return Response.ok(Map.of(
                "message", "Test user created",
                "userId", user.getId(),
                "email", user.getEmail()
            )).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                         .entity(Map.of("error", e.getMessage()))
                         .build();
        }
    }

    @GET
    @Path("/users")
    public Response listUsers() {
        try {
            List<User> users = authService.getAllUsers();
            var userList = users.stream()
                .map(u -> Map.of(
                    "id", u.getId(),
                    "email", u.getEmail(),
                    "fullName", u.getFullName(),
                    "createdAt", u.getCreatedAt()
                ))
                .collect(Collectors.toList());

            LOG.infof("Retrieved %d users", users.size());
            return Response.ok(Map.of(
                "users", userList,
                "count", users.size()
            )).build();
        } catch (Exception e) {
            LOG.error("Failed to list users", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                         .entity(Map.of("error", e.getMessage()))
                         .build();
        }
    }
}
