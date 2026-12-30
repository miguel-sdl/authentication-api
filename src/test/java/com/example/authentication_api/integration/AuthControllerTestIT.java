package com.example.authentication_api.integration;

import com.example.authentication_api.exception.ExceptionResponse;
import com.example.authentication_api.model.dto.LoginResponseDTO;
import com.example.authentication_api.model.entity.RefreshToken;
import com.example.authentication_api.model.entity.User;
import com.example.authentication_api.repository.RefreshTokenRepository;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.RefreshTokenService;
import com.example.authentication_api.util.UserCreator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@AutoConfigureRestTestClient
@AutoConfigureTestDatabase
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthControllerTestIT {
    @Autowired
    RestTestClient restTestClient;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String loginAndGetRefreshToken() {
        var result = restTestClient.post()
                .uri("/auth/login")
                .body(UserCreator.createValidLoginDTO())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LoginResponseDTO.class)
                .returnResult();

        String setCookie = result.getResponseHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assert setCookie != null;
        return extractRefreshToken(setCookie);
    }

    private String extractRefreshToken(String setCookie) {
        return setCookie.substring(
                "refreshToken=".length(),
                setCookie.indexOf(';')
        );
    }

    @Test
    void register_RegistersUser_WhenSuccessful() {
        restTestClient.post()
                .uri("/auth/register")
                .body(UserCreator.createValidRegisterDTO())
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody()
                .isEmpty();
    }

    @Test
    void register_Returns400_WhenReceivesInvalidDTO() {
        restTestClient.post()
                .uri("/auth/register")
                .body(UserCreator.createInvalidRegisterDTO())
                .exchange()
                .expectStatus()
                .isBadRequest()
                .expectBody(ProblemDetail.class)
                .value(response -> assertThat(response).isNotNull());
    }

    @Test
    void register_Returns400_WhenUserAlreadyExists() {
        userRepository.save(UserCreator.createUserToBeSaved());

        restTestClient.post()
                .uri("/auth/register")
                .body(UserCreator.createValidRegisterDTO())
                .exchange()
                .expectStatus()
                .isBadRequest()
                .expectBody(ExceptionResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getMessage())
                            .isEqualTo("Nao e possivel registrar um usuario ja existente");
                });
    }

    @Test
    void login_ReturnsAccessTokenAndRefreshTokenCookie_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());

        var result = restTestClient.post()
                .uri("/auth/login")
                .body(UserCreator.createValidLoginDTO())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LoginResponseDTO.class)
                .returnResult();

        assertThat(result.getResponseBody()).isNotNull();
        assertThat(result.getResponseBody().token()).isNotBlank();

        String setCookie = result.getResponseHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).isNotNull();
        assertThat(setCookie).contains("refreshToken=");
        assertThat(setCookie).contains("HttpOnly");
    }

    @Test
    void login_Returns403_WhenReceivesBadCredentials() {
        restTestClient.post()
                .uri("/auth/login")
                .body(UserCreator.createValidRegisterDTO())
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectBody(ProblemDetail.class);
    }


    @Test
    void refresh_ReturnsNewTokensAndRevokesOldRefreshToken_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());

        String oldRefreshToken = loginAndGetRefreshToken();

        String oldTokenHash = refreshTokenService.hashToken(oldRefreshToken);

        var result = restTestClient.post()
                .uri("/auth/refresh")
                .cookie("refreshToken", oldRefreshToken)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LoginResponseDTO.class)
                .returnResult();


        assertThat(result.getResponseBody()).isNotNull();
        assertThat(result.getResponseBody().token()).isNotBlank();

        String setCookie = result.getResponseHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).isNotNull();
        assertThat(setCookie).contains("refreshToken=");
        assertThat(setCookie).contains("HttpOnly");

        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHash(oldTokenHash)
                .orElseThrow();

        assertThat(oldToken.isRevoked()).isTrue();

        String newRefreshToken = extractRefreshToken(setCookie);

        assertThat(newRefreshToken)
                .isNotBlank()
                .isNotEqualTo(oldRefreshToken);
    }


    @Test
    void logout_RevokesRefreshToken_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());

        String rawRefreshToken = loginAndGetRefreshToken();

        String tokenHash = refreshTokenService.hashToken(rawRefreshToken);

        restTestClient.post()
                .uri("/auth/logout")
                .cookie("refreshToken", rawRefreshToken)
                .exchange()
                .expectStatus()
                .isNoContent()
                .expectBody()
                .isEmpty();

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow();

        assertThat(refreshToken.isRevoked()).isTrue();
    }


    @Test
    void refresh_RevokesAllUserTokens_WhenRefreshTokenIsReused() {
        User user = userRepository.save(UserCreator.createUserToBeSaved());

        // First login: generates the first refresh token
        String oldRefreshToken = loginAndGetRefreshToken();

        String oldTokenHash = refreshTokenService.hashToken(oldRefreshToken);

        // First refresh: rotates the refresh token
        var refreshResult = restTestClient.post()
                .uri("/auth/refresh")
                .cookie("refreshToken", oldRefreshToken)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LoginResponseDTO.class)
                .returnResult();

        assertThat(refreshResult.getResponseBody()).isNotNull();

        String newRefreshToken = extractRefreshToken(
                Objects.requireNonNull(refreshResult.getResponseHeaders().getFirst(HttpHeaders.SET_COOKIE))
        );

        String newTokenHash = refreshTokenService.hashToken(newRefreshToken);

        assertThat(newRefreshToken).isNotEqualTo(oldRefreshToken);

        // Act: tries to reuse the old refresh token
        restTestClient.post()
                .uri("/auth/refresh")
                .cookie("refreshToken", oldRefreshToken)
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectBody(ProblemDetail.class);

        // Assert: all user's refresh tokens must be revoked
        List<RefreshToken> userTokens =
                refreshTokenRepository.findByUser(user);

        assertThat(userTokens)
                .hasSize(2)
                .allSatisfy(token ->
                        assertThat(token.isRevoked()).isTrue()
                );


        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHash(oldTokenHash)
                .orElseThrow();

        RefreshToken newToken = refreshTokenRepository
                .findByTokenHash(newTokenHash)
                .orElseThrow();

        assertThat(oldToken.isRevoked()).isTrue();
        assertThat(newToken.isRevoked()).isTrue();
    }

}
