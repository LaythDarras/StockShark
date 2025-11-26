package org.acme.security;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

@ApplicationScoped
public class JwtConfig {
    public String generateToken(String email) {
        Set<String> groups = new HashSet<>();
        groups.add("user");
        
        return Jwt.issuer("https://example.com/issuer")
                 .subject(email)
                 .groups(groups)
                 .expiresIn(Duration.ofHours(24))
                 .sign();
    }
}