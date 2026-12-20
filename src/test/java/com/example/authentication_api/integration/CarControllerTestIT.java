package com.example.authentication_api.integration;

import com.example.authentication_api.exception.ExceptionResponse;
import com.example.authentication_api.model.entity.Car;
import com.example.authentication_api.repository.CarRepository;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.util.CarCreator;
import com.example.authentication_api.util.TokenCreator;
import com.example.authentication_api.util.UserCreator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@AutoConfigureTestDatabase
@AutoConfigureRestTestClient
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CarControllerTestIT {

    @Autowired
    RestTestClient restTestClient;

    @Autowired
    UserRepository userRepository;

    @Autowired
    CarRepository carRepository;

    @BeforeEach
    void setUp() {
        carRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void findAll_ReturnsAllCars_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());
        carRepository.save(CarCreator.createCarToBeSaved());

        restTestClient.get()
                .uri("/car")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Car>>() {
                })
                .value(cars -> {
                    assertThat(cars).isNotNull().isNotEmpty();
                    assertThat(cars).hasSize(1);
                });
    }

    @Test
    void findAll_Returns401_WhenIsNotAuthenticated() {
        restTestClient.get()
                .uri("/car")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void findByName_ReturnsListOfCars_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());
        carRepository.save(CarCreator.createCarToBeSaved());

        restTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/car/find")
                        .queryParam("name", "Honda Civic")
                        .build())
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Car>>() {
                })
                .value(cars -> {
                    assertThat(cars).isNotNull().isNotEmpty();
                    assertThat(cars).hasSize(1);
                });
    }

    @Test
    void findByName_Returns401_WhenIsNotAuthenticated() {
        restTestClient.get()
                .uri("/car/find?name=Honda Civic")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void findById_ReturnsCar_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());
        Car saved = carRepository.save(CarCreator.createCarToBeSaved());

        restTestClient.get()
                .uri("/car/{id}", saved.getId())
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .exchange()
                .expectStatus().isOk()
                .expectBody(Car.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response).isEqualTo(saved);
                });
    }

    @Test
    void findById_Returns401_WhenIsNotAuthenticated() {
        restTestClient.get()
                .uri("/car/1")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void save_SavesCar_WhenSuccessful() {
        userRepository.save(UserCreator.createUserToBeSaved());

        restTestClient.post()
                .uri("/car")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .body(CarCreator.createValidCarPostDTO())
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Car.class)
                .value(response -> assertThat(response).isNotNull());
    }

    @Test
    void save_Returns401_WhenIsNotAuthenticated() {
        restTestClient.post()
                .uri("/car")
                .body(CarCreator.createValidCarPostDTO())
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void update_UpdatesCar_WhenSuccessful() {
        userRepository.save(UserCreator.createAdminUserToBeSaved());
        Car saved = carRepository.save(CarCreator.createCarToBeSaved());
        saved.setName("nome");

        restTestClient.put()
                .uri("/car")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenAdminRole()))
                .body(saved)
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void update_Returns400_WhenCarIsNotFound() {
        userRepository.save(UserCreator.createAdminUserToBeSaved());

        restTestClient.put()
                .uri("/car")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenAdminRole()))
                .body(CarCreator.createValidCarPutDTO())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(ExceptionResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getMessage())
                            .isEqualTo("Carro nao encontrado");
                });
    }

    @Test
    void update_Returns403_WhenIsNotAdmin() {
        userRepository.save(UserCreator.createUserToBeSaved());
        Car saved = carRepository.save(CarCreator.createCarToBeSaved());
        saved.setName("nome");

        restTestClient.put()
                .uri("/car")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .body(saved)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void delete_RemovesCar_WhenSuccessful() {
        userRepository.save(UserCreator.createAdminUserToBeSaved());
        Car saved = carRepository.save(CarCreator.createCarToBeSaved());

        restTestClient.delete()
                .uri("/car/{id}", saved.getId())
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenAdminRole()))
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void delete_Returns400_WhenCarIsNotFound() {
        userRepository.save(UserCreator.createAdminUserToBeSaved());

        restTestClient.delete()
                .uri("/car/1")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenAdminRole()))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(ExceptionResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getMessage())
                            .isEqualTo("Carro nao encontrado");
                });
    }

    @Test
    void delete_Returns403_WhenIsNotAdmin() {
        userRepository.save(UserCreator.createUserToBeSaved());
        carRepository.save(CarCreator.createCarToBeSaved());

        restTestClient.delete()
                .uri("/car/1")
                .headers(headers -> headers.setBearerAuth(
                        TokenCreator.createTokenUserRole()))
                .exchange()
                .expectStatus().isForbidden();
    }
}
