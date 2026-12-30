package com.example.authentication_api.security;

import com.example.authentication_api.util.RefreshTokenCreator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private final RefreshTokenService refreshTokenService = RefreshTokenCreator.getRefreshTokenService();


    @Test
    void hashToken_GenerateValidHash() {
        String token = UUID.randomUUID().toString();

        String hash = refreshTokenService.hashToken(token);

        assertNotNull(hash);
        assertNotEquals(token, hash);
        assertTrue(hash.matches("[0-9a-f]+"));
    }

    @Test
    void hashToken_GenerateSameHashForSameToken() {
        String token = UUID.randomUUID().toString();

        String hash1 = refreshTokenService.hashToken(token);
        String hash2 = refreshTokenService.hashToken(token);

        assertEquals(hash1, hash2);
    }

    @Test
    void hashToken_GenerateDifferentHashesForDifferentTokens() {
        String token1 = UUID.randomUUID().toString();
        String token2 = UUID.randomUUID().toString();

        String hash1 = refreshTokenService.hashToken(token1);
        String hash2 = refreshTokenService.hashToken(token2);

        assertNotEquals(hash1, hash2);
    }
}