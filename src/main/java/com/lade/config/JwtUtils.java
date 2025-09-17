package com.lade.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    @Value("${jwt.secret:${app.jwt.secret}}")
    private String secret;

    @Value("${jwt.expirationMs:#{null}}")
    private Long expirationMs;

    @Value("${app.jwt.ttl-minutes:#{null}}")
    private Long ttlMinutes;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String username, Map<String, Object> claims) {
        Date now = new Date();
        long durationMs = expirationMs != null ? expirationMs
                : (ttlMinutes != null ? Duration.ofMinutes(ttlMinutes).toMillis() : Duration.ofHours(1).toMillis());
        Date expiry = new Date(now.getTime() + durationMs);
        return Jwts.builder()
                .subject(username)
                .claims(claims)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).build()
                .parseSignedClaims(token)
                .getPayload().getSubject();
    }

    public boolean isTokenValid(String token, String username) {
        String subject = extractUsername(token);
        return subject != null && subject.equals(username) && !isExpired(token);
    }

    public boolean isExpired(String token) {
        Date exp = Jwts.parser().verifyWith(getSigningKey()).build()
                .parseSignedClaims(token)
                .getPayload().getExpiration();
        return exp.before(new Date());
    }
}
