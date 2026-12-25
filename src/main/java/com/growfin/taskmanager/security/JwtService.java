package com.growfin.taskmanager.security;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JwtService {

    private static final String ALGORITHM = "HmacSHA256";
    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final String issuer;
    private final long expirationSeconds;

    public JwtService(ObjectMapper objectMapper,
                      @Value("${app.security.jwt-secret}") String secret,
                      @Value("${app.security.jwt-issuer:taskmanager-local}") String issuer,
                      @Value("${app.security.jwt-expiration-seconds:900}") long expirationSeconds) {
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalArgumentException("JWT secret must contain at least 32 bytes");
        }
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    public String issue(Integer userId, boolean administrator) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", userId.toString());
            claims.put("iss", issuer);
            claims.put("iat", now);
            claims.put("exp", now + expirationSeconds);
            claims.put("role", administrator ? "ADMIN" : "USER");
            String first = encode(objectMapper.writeValueAsBytes(header));
            String second = encode(objectMapper.writeValueAsBytes(claims));
            String signingInput = first + "." + second;
            return signingInput + "." + encode(sign(signingInput));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not issue JWT", exception);
        }
    }

    public AuthenticatedUser validate(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new IllegalArgumentException("Malformed token");
            }
            JsonNode header = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
            if (!"HS256".equals(header.path("alg").asText())) {
                throw new IllegalArgumentException("Unsupported signing algorithm");
            }
            byte[] supplied = Base64.getUrlDecoder().decode(parts[2]);
            if (!java.security.MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), supplied)) {
                throw new IllegalArgumentException("Invalid signature");
            }
            JsonNode claims = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            if (!issuer.equals(claims.path("iss").asText())) {
                throw new IllegalArgumentException("Invalid issuer");
            }
            if (claims.path("exp").asLong(0) <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("Token expired");
            }
            int userId = Integer.parseInt(claims.path("sub").asText());
            if (userId <= 0) {
                throw new IllegalArgumentException("Invalid subject");
            }
            return new AuthenticatedUser(userId, "ADMIN".equals(claims.path("role").asText()));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid bearer token", exception);
        }
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance(ALGORITHM);
        mac.init(new SecretKeySpec(secret, ALGORITHM));
        return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
