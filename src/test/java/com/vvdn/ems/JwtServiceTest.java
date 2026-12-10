package com.vvdn.ems;

import com.vvdn.ems.config.AppProperties;
import com.vvdn.ems.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test void generate_createsTokenWithUsername() {
        JwtService service = new JwtService(new AppProperties(SECRET, 60_000));
        String token = service.generate("asha", "USER");
        assertThat(service.extractUsername(token)).isEqualTo("asha");
    }

    @Test void extractUsername_rejectsExpiredToken() {
        JwtService service = new JwtService(new AppProperties(SECRET, -1));
        String token = service.generate("asha", "USER");
        assertThatThrownBy(() -> service.extractUsername(token)).isInstanceOf(JwtException.class);
    }

    @Test void extractUsername_rejectsTokenSignedWithDifferentKey() {
        JwtService issuer = new JwtService(new AppProperties(SECRET, 60_000));
        JwtService verifier = new JwtService(new AppProperties("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWc=", 60_000));
        String token = issuer.generate("asha", "USER");
        assertThatThrownBy(() -> verifier.extractUsername(token)).isInstanceOf(JwtException.class);
    }
}
