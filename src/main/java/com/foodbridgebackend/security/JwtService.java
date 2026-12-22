package com.foodbridgebackend.security;

//This one simply generates the access and refresh token and also validates, prase, etc.

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final long ACCESS_TOKEN_VALIDITY_MS = 15L * 60L * 1000L;
    private static final long REFRESH_TOKEN_VALIDITY_MS = 30L * 24L * 60L * 60L * 1000L;

    private final SecretKey secretKey;

    public JwtService(@Value("${jwt.secret}") String jwtSecret) {
        byte[] keyBytes = Base64.getDecoder().decode(jwtSecret);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public long getRefreshTokenValidityMs() {
        return REFRESH_TOKEN_VALIDITY_MS;
    }

    public String generateAccessToken(String userId) {
        return generateToken(userId, "access", ACCESS_TOKEN_VALIDITY_MS);
    }

    public String generateRefreshToken(String userId) {
        return generateToken(userId, "refresh", REFRESH_TOKEN_VALIDITY_MS);
    }

    public boolean isAccessTokenValid(String token) {
        return hasTokenType(token, "access");
    }

    public boolean isRefreshTokenValid(String token) {
        return hasTokenType(token, "refresh");
    }

    public String extractUserId(String token) {
        Claims claims = parseAllClaims(token);
        if (claims == null || claims.getSubject() == null) {
            throw new IllegalArgumentException("Invalid token");
        }
        return claims.getSubject();
    }

    private boolean hasTokenType(String token, String expectedType) {
        Claims claims = parseAllClaims(token);
        if (claims == null) {
            return false;
        }
        Object type = claims.get("type");
        return expectedType.equals(type);
    }

    private String generateToken(String userId, String type, long validityMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + validityMs);

        return Jwts.builder()
                .subject(userId)
                .claim("type", type)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    private Claims parseAllClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String rawToken = token.startsWith(BEARER_PREFIX)
                ? token.substring(BEARER_PREFIX.length()).trim()
                : token.trim();
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(rawToken)
                    .getPayload();
        } catch (Exception ex) {
            return null;
        }
    }
}