package org.acme.util;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.jboss.logging.Logger;

@ApplicationScoped
public class KeySetup {
    private static final Logger LOG = Logger.getLogger(KeySetup.class);
    
    @Inject
    KeyGenerator keyGenerator;
    
    void onStart(@Observes StartupEvent ev) {
        try {
            Path resourcePath = Paths.get("src/main/resources/META-INF/resources");
            Files.createDirectories(resourcePath);
            
            Path privateKeyPath = resourcePath.resolve("privateKey.pem");
            Path publicKeyPath = resourcePath.resolve("publicKey.pem");
            
            if (!Files.exists(privateKeyPath) || !Files.exists(publicKeyPath)) {
                String[] keys = keyGenerator.generateKeyPair();
                Files.write(privateKeyPath, keys[0].getBytes());
                Files.write(publicKeyPath, keys[1].getBytes());
                LOG.info("Generated new key pair");
            }
        } catch (Exception e) {
            LOG.error("Failed to setup keys", e);
        }
    }
}