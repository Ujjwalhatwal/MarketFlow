package com.trading.userservice.service.impl;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoder;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.websocket.DecodeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.security.Key;
import java.util.Date;

@Service
public class AuthService {

    @Value("${jwt.secret_key}")
    private String jwt_Secret;
    @Value("${jwt.expiration}")
    private Long jwt_Expiration;
    @Value("${jwt.refreshExpiration}")
    private Long jwt_RefreshExpiration;

    public String generateRefreshToken(String id) {
        return Jwts.builder()
                .claim("userId", id)
                .setSubject(id)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwt_RefreshExpiration)) // 1 days
                .signWith(getSigninKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    private Key getSigninKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwt_Secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(String id, String email) {
        return Jwts.builder()
                .claim("userId", id)
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwt_Expiration)) // 15 minutes
                .signWith(getSigninKey(), SignatureAlgorithm.HS256)
                .compact();
    }
}
