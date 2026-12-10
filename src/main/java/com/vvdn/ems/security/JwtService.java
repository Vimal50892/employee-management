package com.vvdn.ems.security;

import com.vvdn.ems.config.AppProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expirationMs;

    public JwtService(AppProperties props){
        this.key= Keys.hmacShaKeyFor(Decoders.BASE64.decode(props.jwtSecret()));
        this.expirationMs=props.jwtExpirationMs();
    }

    public String generate(String username,String role){
        Date now=new Date();
        return Jwts.builder()
                .subject(username)
                .claim("role",role)
                .issuedAt(now)
                .expiration(new Date(now.getTime()+expirationMs))
                .signWith(key)
                .compact();
    }

    public String extractUsername(String token){
        return Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload().getSubject();
    }
}
