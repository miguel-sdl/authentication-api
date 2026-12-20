package com.example.authentication_api.controller;


import com.example.authentication_api.model.entity.Car;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.TokenService;
import com.example.authentication_api.service.CarService;
import com.example.authentication_api.util.CarCreator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = CarController.class,
        excludeAutoConfiguration = {
                SecurityAutoConfiguration.class,
                UserDetailsServiceAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
class CarControllerTest {

    @Autowired
    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    CarService carService;

    @MockitoBean
    UserRepository userRepository;

    @MockitoBean
    TokenService tokenService;

    @Test
    void findAll_Return200_WhenSuccessful() throws Exception {
        BDDMockito.given(carService.findAll())
                .willReturn(List.of(CarCreator.createValidCar()));

        mockMvc.perform(get("/car"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void findByName_Return200_WhenSuccessful() throws Exception {
        BDDMockito.given(carService.findByName("test"))
                .willReturn(List.of(CarCreator.createValidCar()));

        mockMvc.perform(get("/car/find")
                        .param("name", "test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void findById_Return200_WhenSuccessful() throws Exception {
        BDDMockito.given(carService.findById(1))
                .willReturn(CarCreator.createValidCar());

        mockMvc.perform(get("/car/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").exists());
    }

    @Test
    void save_Return201_WhenSuccessful() throws Exception {
        Car car = CarCreator.createValidCar();

        BDDMockito.given(carService.save(ArgumentMatchers.any()))
                .willReturn(car);

        mockMvc.perform(post("/car")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                CarCreator.createValidCarPostDTO())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").exists());
    }

    @Test
    void update_Return204_WhenSuccessful() throws Exception {
        mockMvc.perform(put("/car")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                CarCreator.createValidCarPutDTO())))
                .andExpect(status().isNoContent());

        BDDMockito.then(carService).should().update(ArgumentMatchers.any());
    }

    @Test
    void delete_Return204_WhenSuccessful() throws Exception {
        mockMvc.perform(delete("/car/{id}", 1))
                .andExpect(status().isNoContent());

        BDDMockito.then(carService).should().delete(1);
    }
}