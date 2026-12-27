package com.example.authentication_api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.example.authentication_api.model.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;


@Service
public class TokenService {
    private final Algorithm ALGORITHM;

    private final long jwtExpiration;


    public TokenService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}")
    long jwtExpiration) {
        this.ALGORITHM = Algorithm.HMAC256(secret);
        this.jwtExpiration = jwtExpiration;
    }

    public String generateToken(User user) {
        return JWT.create()
                .withIssuer("auth-api")
                .withSubject(user.getUsername())
                .withExpiresAt(getExpiration())
                .sign(ALGORITHM);
    }

    public String validateToken(String token) {
        return JWT.require(ALGORITHM)
                .withIssuer("auth-api")
                .build()
                .verify(token)
                .getSubject();
    }

    private Instant getExpiration() {
        return Instant.now().plus(jwtExpiration, ChronoUnit.SECONDS);
    }
}
