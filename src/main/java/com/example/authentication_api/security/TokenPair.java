package com.example.authentication_api.security;

import com.example.authentication_api.model.entity.RefreshToken;


public record TokenPair(
        RefreshToken refreshToken,
        String rawRefreshToken,
        String accessToken
) {
}
