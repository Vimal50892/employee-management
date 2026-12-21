package com.vvdn.ems;

import com.vvdn.ems.config.AppProperties;
import com.vvdn.ems.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;
import java.util.Base64;

import static org.assertj.core.api.Assertions.*;

class TokenTest {
    JwtService issuer(String seed, long lifetime) {
        String key = Base64.getEncoder().encodeToString(seed.repeat(32).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return new JwtService(new AppProperties(key, lifetime));
    }

    @Test
    void onlyMatchingIssuerAcceptsToken() {
        var service = issuer("a", 60000);
        String token = service.generate("lee", "USER");
        assertThat(service.extractUsername(token)).isEqualTo("lee");
        assertThatThrownBy(() -> issuer("b", 60000).extractUsername(token)).isInstanceOf(SignatureException.class);
    }

    @Test
    void alreadyExpiredTokenIsRejected() {
        var service = issuer("a", -60000);
        String token = service.generate("lee", "ADMIN");
        assertThatThrownBy(() -> service.extractUsername(token)).isInstanceOf(ExpiredJwtException.class);
    }
}
