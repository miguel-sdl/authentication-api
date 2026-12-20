package com.example.authentication_api.controller;

import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.TokenService;
import com.example.authentication_api.service.AuthService;
import com.example.authentication_api.util.TokenCreator;
import com.example.authentication_api.util.UserCreator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
    void login_Return200_WhenSuccessful() throws Exception {
        BDDMockito.given(authService.login(ArgumentMatchers.any()))
                .willReturn(TokenCreator.createTokenUserRole());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                UserCreator.createValidLoginDTO())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

}