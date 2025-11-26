package org.acme.util;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class KeyGenerator {
    public String[] generateKeyPair() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        
        String privateKey = Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded());
        String publicKey = Base64.getEncoder().encodeToString(kp.getPublic().getEncoded());
        
        return new String[]{
            "-----BEGIN PRIVATE KEY-----\n" + privateKey + "\n-----END PRIVATE KEY-----",
            "-----BEGIN PUBLIC KEY-----\n" + publicKey + "\n-----END PUBLIC KEY-----"
        };
    }
}