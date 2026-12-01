package com.brewlab.security;

import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Servicio Spring de emisión y verificación de JWT firmados con HMAC-SHA256 (HS256),
 * incluyendo el perfil del usuario ({@code role}) y la versión de token ({@code tv}).
 */
@Service
public class JwtService {
    public static final String COOKIE_NAME = "brewlab_jwt";

    public static final class VerifiedToken {
        private final String userId;
        private final String email;
        private final String displayName;
        private final Role role;
        private final int tokenVersion;
        private final Instant issuedAt;
        private final Instant expiresAt;

        public VerifiedToken(String userId, String email, String displayName, Role role,
                             int tokenVersion, Instant issuedAt, Instant expiresAt) {
            this.userId = userId;
            this.email = email;
            this.displayName = displayName;
            this.role = role;
            this.tokenVersion = tokenVersion;
            this.issuedAt = issuedAt;
            this.expiresAt = expiresAt;
        }

        public String getUserId() {
            return userId;
        }

        public String getEmail() {
            return email;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Role getRole() {
            return role;
        }

        public int getTokenVersion() {
            return tokenVersion;
        }

        public Instant getIssuedAt() {
            return issuedAt;
        }

        public Instant getExpiresAt() {
            return expiresAt;
        }
    }

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtService(@Value("${brewlab.jwt.secret:}") String base64Secret,
                      @Value("${brewlab.jwt.ttl-minutes:720}") int ttlMinutes) {
        byte[] raw = resolveSecretBytes(base64Secret);
        if (raw.length < 32) {
            throw new IllegalArgumentException("El secreto JWT debe tener al menos 256 bits (32 bytes)");
        }
        this.key = Keys.hmacShaKeyFor(raw);
        this.ttlSeconds = Math.max(60L, ttlMinutes * 60L);
    }

    public String issueToken(User user, Instant now) {
        Instant exp = now.plusSeconds(ttlSeconds);
        return Jwts.builder()
                .subject(user.getId())
                .claim("email", user.getEmail())
                .claim("name", user.getDisplayName())
                .claim("role", user.getRoleCode())
                .claim("tv", Integer.valueOf(user.getTokenVersion()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public VerifiedToken verify(String token, final Instant referenceNow) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(referenceNow))
                    .build()
                    .parseSignedClaims(token.trim())
                    .getPayload();
            String sub = claims.getSubject();
            String email = claims.get("email", String.class);
            String name = claims.get("name", String.class);
            Role role = Role.fromCode(claims.get("role", String.class));
            Number tvNum = claims.get("tv", Number.class);
            Date iat = claims.getIssuedAt();
            Date exp = claims.getExpiration();
            if (sub == null || email == null || role == null || tvNum == null || exp == null) {
                return null;
            }
            return new VerifiedToken(
                    sub,
                    email,
                    name != null ? name : email,
                    role,
                    tvNum.intValue(),
                    iat != null ? iat.toInstant() : Instant.EPOCH,
                    exp.toInstant()
            );
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public int getMaxAgeSeconds() {
        return (int) ttlSeconds;
    }

    private static byte[] resolveSecretBytes(String secret) {
        if (secret == null || secret.trim().isEmpty()) {
            byte[] randomBytes = new byte[48];
            new SecureRandom().nextBytes(randomBytes);
            return randomBytes;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(secret.trim());
            if (decoded.length >= 32) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return secret.trim().getBytes(StandardCharsets.UTF_8);
    }
}
