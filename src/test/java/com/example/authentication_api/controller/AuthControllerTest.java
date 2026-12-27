package com.example.authentication_api.controller;

import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.TokenPair;
import com.example.authentication_api.security.TokenService;
import com.example.authentication_api.service.AuthService;
import com.example.authentication_api.util.RefreshTokenCreator;
import com.example.authentication_api.util.UserCreator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    UserRepository userRepository;

    @MockitoBean
    TokenService tokenService;

    private final ObjectMapper objectMapper = new ObjectMapper();


    @Test
    void register_Return201_WhenSuccessful() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                UserCreator.createValidRegisterDTO())))
                .andExpect(status().isCreated());
    }

    @Test
    void login_Return200AndRefreshTokenCookie_WhenSuccessful() throws Exception {
        String accessToken = "valid-access-token";
        String rawRefreshToken = "valid-refresh-token";

        TokenPair tokenPair = new TokenPair(
                RefreshTokenCreator.createValidRefreshToken(),
                rawRefreshToken,
                accessToken
        );

        BDDMockito.given(authService.login(ArgumentMatchers.any()))
                .willReturn(tokenPair);


        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                UserCreator.createValidLoginDTO())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(accessToken))
                .andExpect(cookie().exists("refreshToken"))
                .andExpect(cookie().value("refreshToken", rawRefreshToken))
                .andExpect(header().string(
                        HttpHeaders.SET_COOKIE,
                        Matchers.containsString("HttpOnly")
                ));
    }

    @Test
    void refresh_Return200AndNewRefreshTokenCookie_WhenSuccessful() throws Exception {
        String oldRefreshToken = "old-refresh-token";
        String newRefreshToken = "new-refresh-token";
        String newAccessToken = "new-access-token";

        TokenPair tokenPair = new TokenPair(
                RefreshTokenCreator.createValidRefreshToken(),
                newRefreshToken,
                newAccessToken
        );

        BDDMockito.given(authService.refresh(oldRefreshToken))
                .willReturn(tokenPair);


        mockMvc.perform(post("/auth/refresh")
                        .cookie(new Cookie("refreshToken", oldRefreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(newAccessToken))
                .andExpect(cookie().exists("refreshToken"))
                .andExpect(cookie().value("refreshToken", newRefreshToken))
                .andExpect(header().string(
                        HttpHeaders.SET_COOKIE,
                        Matchers.containsString("HttpOnly")
                ));

        BDDMockito.then(authService).should()
                .refresh(oldRefreshToken);
    }


    @Test
    void refresh_Return400_WhenRefreshTokenCookieIsMissing() throws Exception {
        mockMvc.perform(post("/auth/refresh"))
                .andExpect(status().isBadRequest());

        BDDMockito.then(authService).shouldHaveNoInteractions();
    }

    @Test
    void logout_Return204_WhenSuccessful() throws Exception {
        String rawRefreshToken = "valid-refresh-token";

        mockMvc.perform(post("/auth/logout")
                        .cookie(new Cookie("refreshToken", rawRefreshToken)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("refreshToken"))
                .andExpect(cookie().value("refreshToken", ""))
                .andExpect(cookie().maxAge("refreshToken", 0))
                .andExpect(header().string(
                        HttpHeaders.SET_COOKIE,
                        Matchers.containsString("HttpOnly")
                ));

    }

}