package com.werabe.inventory.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Generates and validates stateless JWTs for the API.
 *
 * <p>Only a user ID, username, roles, and permissions are stored in the token.
 * Password hashes and personal data are deliberately excluded.</p>
 */
@Service
public class JwtService {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PERMISSIONS = "permissions";

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(int userId,
                                String username,
                                Set<String> roles,
                                Set<String> permissions) {
        Date issuedAt = new Date();
        Date expiresAt = new Date(issuedAt.getTime() + properties.getExpirationMs());

        return Jwts.builder()
                .subject(username)
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_ROLES, roles)
                .claim(CLAIM_PERMISSIONS, permissions)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ignored) {
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        try {
            parseClaims(token);
            return false;
        } catch (ExpiredJwtException ignored) {
            return true;
        } catch (JwtException | IllegalArgumentException ignored) {
            return false;
        }
    }

    public String extractUsername(Claims claims) {
        return claims.getSubject();
    }

    public Integer extractUserId(Claims claims) {
        Object value = claims.get(CLAIM_USER_ID);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return null;
    }

    public Set<String> extractRoles(Claims claims) {
        return extractStringSet(claims.get(CLAIM_ROLES));
    }

    public Set<String> extractPermissions(Claims claims) {
        return extractStringSet(claims.get(CLAIM_PERMISSIONS));
    }

    private Set<String> extractStringSet(Object value) {
        if (!(value instanceof Collection<?> collection)) {
            return Set.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (Object item : collection) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return Set.copyOf(result);
    }
}
