package com.tutorsync.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Validates HS256 JWT tokens issued either by Supabase Auth or by auth-service.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(@Value("${jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public Claims validateAndParse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public String extractRole(Claims claims) {
        Object directRole = claims.get("role");
        if (directRole instanceof String r && !r.isBlank() && !"authenticated".equalsIgnoreCase(r)) {
            return r.toUpperCase();
        }
        Object appMeta = claims.get("app_metadata");
        if (appMeta instanceof Map<?, ?> map && map.get("role") instanceof String r) {
            return r.toUpperCase();
        }
        Object userMeta = claims.get("user_metadata");
        if (userMeta instanceof Map<?, ?> map && map.get("role") instanceof String r) {
            return r.toUpperCase();
        }
        return "STUDENT";
    }
}
