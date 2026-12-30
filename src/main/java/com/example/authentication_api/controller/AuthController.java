package com.example.authentication_api.controller;

import com.example.authentication_api.model.dto.LoginDTO;
import com.example.authentication_api.model.dto.LoginResponseDTO;
import com.example.authentication_api.model.dto.RegisterDTO;
import com.example.authentication_api.model.entity.User;
import com.example.authentication_api.security.TokenPair;
import com.example.authentication_api.service.AuthService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
@RequestMapping("/auth")
@RestController
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Quando o usuario e cadastrado."),
            @ApiResponse(responseCode = "400", description = "Quando o usuario ja existe ou a validacao de campos falha.")
    }
    )
    public ResponseEntity<Void> register(@RequestBody @Valid RegisterDTO dto) {
        authService.register(dto);

        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @PostMapping("/login")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quando retorna o token JWT."),
            @ApiResponse(responseCode = "400", description = "Quando a validacao de campos falha."),
            @ApiResponse(responseCode = "403", description = "Quando usuario e/ou senha estao incorretos.")

    })
    public ResponseEntity<LoginResponseDTO> login(@RequestBody @Valid LoginDTO dto) {
        TokenPair tokenPair = authService.login(dto);
        ResponseCookie cookie = createRefreshCookie(tokenPair.rawRefreshToken(), Duration.between(Instant.now(), tokenPair.refreshToken().getExpiresAt()));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponseDTO(tokenPair.accessToken()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponseDTO> refresh(@CookieValue("refreshToken") String refreshToken) {
        TokenPair tokenPair = authService.refresh(refreshToken);

        ResponseCookie cookie = createRefreshCookie(tokenPair.rawRefreshToken(), Duration.between(Instant.now(), tokenPair.refreshToken().getExpiresAt()));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponseDTO(tokenPair.accessToken()));
    }


    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue("refreshToken") String refreshToken) {
        authService.logout(refreshToken);
        ResponseCookie cookie = createRefreshCookie("", Duration.ZERO);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }

    @GetMapping
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quando retorna todos usuarios"),
            @ApiResponse(responseCode = "401", description = "Quando nao esta autenticado")
    })
    public ResponseEntity<List<User>> findAll() {
        return ResponseEntity.ok(authService.findAll());
    }


    private ResponseCookie createRefreshCookie(String token, Duration maxAge) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/auth")
                .maxAge(maxAge)
                .build();
    }
}
