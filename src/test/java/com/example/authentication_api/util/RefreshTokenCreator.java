package com.example.authentication_api.util;

import com.example.authentication_api.model.entity.RefreshToken;
import com.example.authentication_api.security.RefreshTokenService;
import com.example.authentication_api.security.TokenPair;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

public class RefreshTokenCreator {
    @Getter
    private static final RefreshTokenService refreshTokenService;

    public static final long REFRESH_TOKEN_EXPIRATION = 3600L;

    static {
        refreshTokenService = new RefreshTokenService("refresh-secret", REFRESH_TOKEN_EXPIRATION, TokenCreator.getTokenService());
    }

    public static RefreshToken createValidRefreshToken() {
        return RefreshToken.builder()
                .tokenHash("hashed-token")
                .user(UserCreator.createValidUser())
                .expiresAt(Instant.now().plusSeconds(REFRESH_TOKEN_EXPIRATION))
                .createdAt(Instant.now())
                .revoked(false)
                .build();
    }

    public static RefreshToken createRevokedRefreshToken() {
        return RefreshToken.builder()
                .tokenHash("hashed-token")
                .user(UserCreator.createValidUser())
                .expiresAt(Instant.now().plusSeconds(REFRESH_TOKEN_EXPIRATION))
                .revokedAt(Instant.now().plusSeconds(1000L))
                .createdAt(Instant.now())
                .revoked(true)
                .build();
    }

    public static RefreshToken createExpiredRefreshToken() {
        return RefreshToken.builder()
                .tokenHash("hashed-token")
                .user(UserCreator.createValidUser())
                .expiresAt(Instant.now().minusSeconds(500))
                .createdAt(Instant.now().minusSeconds(1000))
                .revoked(false)
                .build();
    }

    public static TokenPair createTokenPair() {
        return new TokenPair(createValidRefreshToken(), UUID.randomUUID().toString(), TokenCreator.createTokenUserRole());
    }
}
