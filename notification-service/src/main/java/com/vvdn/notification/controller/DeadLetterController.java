package com.vvdn.notification.controller;

import com.vvdn.notification.service.DeadLetterService;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.amqp.AmqpException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications/dlq")
public class DeadLetterController {
    private final DeadLetterService service;
    private final JwtParser parser;

    DeadLetterController(DeadLetterService service, @Value("${JWT_SECRET:}") String secret) {
        this.service = service;
        this.parser = secret.isBlank() ? null : Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret))).build();
    }

    @PostMapping("/replay")
    public Map<String, Integer> replay(@RequestHeader(value = "Authorization", defaultValue = "") String authorization,
                                       @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        requireAdmin(authorization);
        try {
            return Map.of("replayed", service.replay(limit));
        } catch (AmqpException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Replay stopped", failure);
        }
    }

    private void requireAdmin(String authorization) {
        if (parser == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        if (!authorization.startsWith("Bearer ")) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try {
            var claims = parser.parseSignedClaims(authorization.substring(7)).getPayload();
            if (claims.getExpiration() == null || claims.getSubject() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            if (!"ADMIN".equals(claims.get("role"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        } catch (JwtException | IllegalArgumentException failure) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}
