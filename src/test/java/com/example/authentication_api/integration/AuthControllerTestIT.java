package com.example.authentication_api.integration;

import com.example.authentication_api.exception.ExceptionResponse;
import com.example.authentication_api.model.dto.LoginResponseDTO;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.util.TokenCreator;
import com.example.authentication_api.util.UserCreator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@AutoConfigureRestTestClient
@AutoConfigureTestDatabase
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthControllerTestIT {
    @Autowired
    RestTestClient restTestClient;

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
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
    void login_ReturnsTokenJwt_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());

        restTestClient.post()
                .uri("/auth/login")
                .body(UserCreator.createValidLoginDTO())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LoginResponseDTO.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.token())
                            .isEqualTo(TokenCreator.createTokenUserRole());
                });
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
}
