package com.example.depwatch.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Issues HS256 JWTs.  Spring's OAuth2 resource server decodes them; this class only issues.
 * Secret is 32+ bytes, supplied via the JWT_SECRET environment variable — never committed.
 */
@Service
public class JwtService {

    private static final long EXPIRY_SECONDS = 3600L; // 60 minutes

    private final byte[] secretBytes;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
        }
    }

    public String issue(Long userId) {
        try {
            Instant now = Instant.now();
            var claims = new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(EXPIRY_SECONDS)))
                .build();
            var header = new JWSHeader(JWSAlgorithm.HS256);
            var jwt = new SignedJWT(header, claims);
            jwt.sign(new MACSigner(secretBytes));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to issue JWT", e);
        }
    }
}
