package com.example.authentication_api.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.example.authentication_api.security.TokenService;
import lombok.Getter;

import java.time.Instant;

public class TokenCreator {
    @Getter
    private static final TokenService tokenService;

    static {
        tokenService = new TokenService("secret", 360L);
    }

    public static String createTokenUserRole() {
        return tokenService.generateToken(UserCreator.createValidUser());
    }

    public static String createTokenAdminRole() {
        return tokenService.generateToken(UserCreator.createValidAdminUser());
    }

    public static String createExpiredToken() {
        return JWT.create()
                .withSubject("teste")
                .withIssuer("auth-api")
                .withExpiresAt(Instant.now())
                .sign(Algorithm.HMAC256("secret"));

    }
}
