package ar.edu.utn.frc.tup.piii.utils.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002, SPEC-AUTH-003
 * Utility class for JWT token generation and validation
 */
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long expiration;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration) {
        byte[] decoded = Base64.getDecoder().decode(secret);
        if (decoded.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes (256 bits) for HS256. Current: " + decoded.length + " bytes");
        }
        this.key = Keys.hmacShaKeyFor(decoded);
        this.expiration = expiration;
    }

    public String generateToken(String userId, String username, String role) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(userId)
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    public String getUserIdFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    public String getUsernameFromToken(String token) {
        return parseClaims(token).get("username", String.class);
    }

    public String getRoleFromToken(String token) {
        return parseClaims(token).get("role", String.class);
    }

    public ValidationResult validateToken(String token) {
        try {
            parseClaims(token);
            return ValidationResult.valid();
        } catch (ExpiredJwtException e) {
            return ValidationResult.expired();
        } catch (SecurityException | MalformedJwtException e) {
            return ValidationResult.invalidSignature();
        } catch (UnsupportedJwtException e) {
            return ValidationResult.unsupported();
        } catch (IllegalArgumentException e) {
            return ValidationResult.malformed();
        }
    }

    public boolean validateTokenSimple(String token) {
        return validateToken(token).isValid();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static class ValidationResult {
        private final boolean valid;
        private final String errorCode;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorCode, String errorMessage) {
            this.valid = valid;
            this.errorCode = errorCode;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null, null);
        }

        public static ValidationResult expired() {
            return new ValidationResult(false, "TOKEN_EXPIRED", "Token has expired");
        }

        public static ValidationResult invalidSignature() {
            return new ValidationResult(false, "INVALID_SIGNATURE", "Token signature is invalid");
        }

        public static ValidationResult unsupported() {
            return new ValidationResult(false, "UNSUPPORTED_TOKEN", "Token format is not supported");
        }

        public static ValidationResult malformed() {
            return new ValidationResult(false, "MALFORMED_TOKEN", "Token is malformed");
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorCode() {
            return errorCode;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
