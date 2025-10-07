package com.oshanenterprise.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    private final SecretKey jwtSecretKey;
    @Value("${jwt.expiration}")
    private int jwtExpiration;

    private final ConcurrentHashMap<String, Long> blacklistedTokens = new ConcurrentHashMap<>();

    public JwtUtils() {
        this.jwtSecretKey = Keys.secretKeyFor(SignatureAlgorithm.HS512);
        logger.info("Generated JWT secret key for HS512");
    }

    public String generateToken(UserDetails userDetails) {
        try {
            return Jwts.builder()
                    .setSubject(userDetails.getUsername())
                    .setIssuedAt(new Date())
                    .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration * 1000L))
                    .signWith(jwtSecretKey)
                    .compact();
        } catch (Exception e) {
            logger.error("Error generating JWT token for user {}: {}", userDetails.getUsername(), e.getMessage());
            throw new RuntimeException("Failed to generate token", e);
        }
    }

    public String getUsernameFromToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(jwtSecretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return claims.getSubject();
        } catch (Exception e) {
            logger.error("Error extracting username from token: {}", e.getMessage());
            return null;
        }
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            if (blacklistedTokens.containsKey(token)) {
                logger.warn("Token is blacklisted: {}", token);
                return false;
            }
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(jwtSecretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            String username = claims.getSubject();
            boolean isTokenExpired = claims.getExpiration().before(new Date());
            boolean isValid = username.equals(userDetails.getUsername()) && !isTokenExpired;
            if (!isValid) {
                logger.warn("Token validation failed: usernameMatch={}, expired={}", username.equals(userDetails.getUsername()), isTokenExpired);
            }
            return isValid;
        } catch (Exception e) {
            logger.error("Error validating token: {}", e.getMessage());
            return false;
        }
    }

    public void blacklistToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(jwtSecretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            long expirationTime = claims.getExpiration().getTime();
            blacklistedTokens.put(token, expirationTime);
            logger.info("Token blacklisted: {}", token);
        } catch (Exception e) {
            logger.error("Error blacklisting token: {}", e.getMessage());
        }
    }

    public void cleanupExpiredTokens() {
        long currentTime = System.currentTimeMillis();
        blacklistedTokens.entrySet().removeIf(entry -> {
            boolean isExpired = entry.getValue() <= currentTime;
            if (isExpired) {
                logger.info("Removed expired blacklisted token: {}", entry.getKey());
            }
            return isExpired;
        });
    }
}