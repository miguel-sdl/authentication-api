package com.example.authentication_api.security;

import com.auth0.jwt.algorithms.Algorithm;
import com.example.authentication_api.model.entity.RefreshToken;
import com.example.authentication_api.model.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private final Algorithm ALGORITHM;
    private final TokenService tokenService;
    private final long refreshExpiration;


    public RefreshTokenService(@Value("${refresh.secret}") String secret, @Value("${refresh.expiration}")
    long refreshExpiration, TokenService tokenService) {
        this.ALGORITHM = Algorithm.HMAC256(secret);
        this.tokenService = tokenService;
        this.refreshExpiration = refreshExpiration;
    }


    public TokenPair generateTokenPair(User user) {
        String rawRefreshToken = UUID.randomUUID().toString();
        RefreshToken refreshToken = generateRefreshToken(user, rawRefreshToken);

        String accessToken = tokenService.generateToken(user);

        return new TokenPair(refreshToken, rawRefreshToken, accessToken);
    }

    private RefreshToken generateRefreshToken(User user, String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);
        return RefreshToken.builder()
                .tokenHash(tokenHash)
                .user(user)
                .expiresAt(getExpiration())
                .createdAt(Instant.now())
                .revoked(false)
                .build();

    }

    public String hashToken(String rawRefreshToken) {
        byte[] signature = ALGORITHM.sign(rawRefreshToken.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(signature);
    }

    private Instant getExpiration() {
        return Instant.now().plus(refreshExpiration, ChronoUnit.SECONDS);
    }

}
