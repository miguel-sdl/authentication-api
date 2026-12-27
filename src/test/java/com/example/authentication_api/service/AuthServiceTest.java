package com.example.authentication_api.service;

import com.example.authentication_api.exception.RefreshTokenExpiredException;
import com.example.authentication_api.exception.RefreshTokenNotFoundException;
import com.example.authentication_api.exception.RefreshTokenReuseException;
import com.example.authentication_api.exception.UserAlreadyExistsException;
import com.example.authentication_api.model.entity.RefreshToken;
import com.example.authentication_api.repository.RefreshTokenRepository;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.RefreshTokenService;
import com.example.authentication_api.security.TokenPair;
import com.example.authentication_api.security.TokenService;
import com.example.authentication_api.util.RefreshTokenCreator;
import com.example.authentication_api.util.UserCreator;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.BDDMockito;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @InjectMocks
    AuthService authService;
    @Mock
    UserRepository userRepository;
    @Mock
    BCryptPasswordEncoder passwordEncoder;
    @Mock
    TokenService tokenService;
    @Mock
    AuthenticationManager authenticationManager;
    @Mock
    RefreshTokenRepository refreshTokenRepository;
    @Mock
    RefreshTokenService refreshTokenService = RefreshTokenCreator.getRefreshTokenService();

    @Test
    void register_ThrowsUserAlreadyExistsException_WhenUserAlreadyExist() {
        BDDMockito.when(userRepository.findByEmail(ArgumentMatchers.anyString())).thenReturn(UserCreator.createValidUser());
        Assertions.assertThatThrownBy(() -> authService.register(UserCreator.createValidRegisterDTO()))
                .isInstanceOf(UserAlreadyExistsException.class);
    }

    @Test
    void register_RegisterUser_WhenSuccessful() {
        BDDMockito.when(userRepository.findByEmail(ArgumentMatchers.anyString())).thenReturn(null);

        Assertions.assertThatCode(() -> authService.register(UserCreator.createValidRegisterDTO())).doesNotThrowAnyException();
    }

    @Test
    void login_ReturnsJWTToken_WhenSuccessful() {
        TokenPair expectedTokenPair = RefreshTokenCreator.createTokenPair();
        BDDMockito.when(authenticationManager.authenticate(ArgumentMatchers.any())).thenReturn(new UsernamePasswordAuthenticationToken(UserCreator.createValidUser(), ""));
        BDDMockito.when(refreshTokenService.generateTokenPair(ArgumentMatchers.any())).thenReturn(expectedTokenPair);

        TokenPair token = authService.login(UserCreator.createValidLoginDTO());

        Assertions.assertThat(token).isNotNull();
        Assertions.assertThat(token).isEqualTo(expectedTokenPair);
    }

    @Test
    void refresh_ReturnsNewTokenPair_WhenSuccessful() {
        String rawToken = "valid-refresh-token";
        String hashedToken = "hashed-token";

        RefreshToken oldToken = RefreshTokenCreator.createValidRefreshToken();
        TokenPair expectedTokenPair = RefreshTokenCreator.createTokenPair();

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.of(oldToken));

        BDDMockito.given(refreshTokenService.generateTokenPair(ArgumentMatchers.any()))
                .willReturn(expectedTokenPair);


        TokenPair result = authService.refresh(rawToken);

        // Assert
        Assertions.assertThat(result).isNotNull();
        Assertions.assertThat(result).isEqualTo(expectedTokenPair);

        BDDMockito.then(refreshTokenService).should()
                .generateTokenPair(ArgumentMatchers.any());

        BDDMockito.then(refreshTokenRepository).should()
                .saveAll(ArgumentMatchers.anyList());
    }

    @Test
    void refresh_ThrowsRefreshTokenNotFoundException_WhenTokenDoesNotExist() {
        String rawToken = "invalid-refresh-token";
        String hashedToken = "hashed-token";

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.empty());


        Assertions.assertThatThrownBy(() -> authService.refresh(rawToken))
                .isInstanceOf(RefreshTokenNotFoundException.class);

        BDDMockito.then(refreshTokenService).should(never())
                .generateTokenPair(ArgumentMatchers.any());

        BDDMockito.then(refreshTokenRepository).should(never())
                .saveAll(ArgumentMatchers.anyList());
    }

    @Test
    void refresh_ThrowsRefreshTokenExpiredException_WhenTokenIsExpired() {
        String rawToken = "expired-refresh-token";
        String hashedToken = "hashed-token";

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.of(RefreshTokenCreator.createExpiredRefreshToken()));


        Assertions.assertThatThrownBy(() -> authService.refresh(rawToken))
                .isInstanceOf(RefreshTokenExpiredException.class);

        BDDMockito.then(refreshTokenService).should(never())
                .generateTokenPair(ArgumentMatchers.any());

        BDDMockito.then(refreshTokenRepository).should(never())
                .saveAll(ArgumentMatchers.anyList());
    }

    @Test
    void refresh_ThrowsRefreshTokenReuseException_AndRevokesAllUserTokens_WhenTokenIsAlreadyRevoked() {
        String rawToken = "revoked-refresh-token";
        String hashedToken = "hashed-token";

        RefreshToken revokedToken = RefreshTokenCreator.createRevokedRefreshToken();
        RefreshToken anotherToken = RefreshTokenCreator.createValidRefreshToken();

        List<RefreshToken> userTokens = List.of(revokedToken, anotherToken);

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.of(revokedToken));

        BDDMockito.given(refreshTokenRepository.findByUser(ArgumentMatchers.any()))
                .willReturn(userTokens);

        // Act & Assert
        Assertions.assertThatThrownBy(() -> authService.refresh(rawToken))
                .isInstanceOf(RefreshTokenReuseException.class);

        Assertions.assertThat(revokedToken.isRevoked()).isTrue();
        Assertions.assertThat(anotherToken.isRevoked()).isTrue();

        BDDMockito.then(refreshTokenRepository).should()
                .saveAll(userTokens);

        BDDMockito.then(refreshTokenService).should(never())
                .generateTokenPair(ArgumentMatchers.any());
    }

    @Test
    void logout_RevokesRefreshToken_WhenSuccessful() {
        String rawToken = "valid-refresh-token";
        String hashedToken = "hashed-token";

        RefreshToken refreshToken = RefreshTokenCreator.createValidRefreshToken();

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.of(refreshToken));

        authService.logout(rawToken);

        Assertions.assertThat(refreshToken.isRevoked()).isTrue();

        BDDMockito.then(refreshTokenRepository).should()
                .save(refreshToken);
    }

    @Test
    void logout_ThrowsRefreshTokenNotFoundException_WhenTokenDoesNotExist() {
        String rawToken = "invalid-refresh-token";
        String hashedToken = "hashed-token";

        BDDMockito.given(refreshTokenService.hashToken(rawToken))
                .willReturn(hashedToken);

        BDDMockito.given(refreshTokenRepository.findByTokenHash(hashedToken))
                .willReturn(Optional.empty());


        Assertions.assertThatThrownBy(() -> authService.logout(rawToken))
                .isInstanceOf(RefreshTokenNotFoundException.class);

        BDDMockito.then(refreshTokenRepository).should(never())
                .save(ArgumentMatchers.any());
    }
}