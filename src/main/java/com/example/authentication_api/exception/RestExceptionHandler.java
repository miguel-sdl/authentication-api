package com.example.authentication_api.exception;

import com.auth0.jwt.exceptions.JWTVerificationException;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

@Log4j2
@ControllerAdvice
public class RestExceptionHandler {
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ExceptionResponse> handleBadRequestException(BadRequestException e) {
        HttpStatus httpStatus = HttpStatus.BAD_REQUEST;

        log.warn("BadRequestException foi lancada");
        return new ResponseEntity<>(generateExceptionResponse(e, "Bad Request", httpStatus), httpStatus);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ExceptionResponse> handleUserAlreadyExistsException(UserAlreadyExistsException e) {
        HttpStatus httpStatus = HttpStatus.BAD_REQUEST;

        log.warn("UserAlreadyExistsException foi lancada");
        return new ResponseEntity<>(generateExceptionResponse(e, "Usuario ja existe", httpStatus), httpStatus);
    }

    @ExceptionHandler(JWTVerificationException.class)
    public ResponseEntity<ExceptionResponse> handleJWTVerificationException(JWTVerificationException e) {
        HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;

        log.warn("JWTVerificationException foi lancada");
        return new ResponseEntity<>(generateExceptionResponse(e, "Token JWT invalido", httpStatus), httpStatus);
    }

    @ExceptionHandler(MissingTokenException.class)
    public ResponseEntity<ExceptionResponse> handleMissingTokenException(MissingTokenException e) {
        HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;

        log.warn("MissingTokenException foi lancada");
        return new ResponseEntity<>(generateExceptionResponse(e, "Token JWT nao encontrado no header Authorization", httpStatus), httpStatus);
    }

    @ExceptionHandler(RefreshTokenNotFoundException.class)
    public ResponseEntity<ExceptionResponse> handleRefreshTokenNotFoundException(RefreshTokenNotFoundException e) {
        HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;

        log.warn("RefreshTokenNotFoundException foi lancada");
        return new ResponseEntity<>(generateExceptionResponse(e, "Refresh Token não encontrado", httpStatus), httpStatus);
    }

    @ExceptionHandler(RefreshTokenReuseException.class)
    public ResponseEntity<ExceptionResponse> handleRefreshTokenReuseException(RefreshTokenReuseException e) {
        HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;

        ResponseCookie cookie = generateEmptyRefreshCookie();

        log.warn("RefreshTokenReuseException foi lancada");
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(generateExceptionResponse(e, "Foi detectado o uso de um refresh token revogado.", httpStatus));
    }


    @ExceptionHandler(RefreshTokenExpiredException.class)
    public ResponseEntity<ExceptionResponse> handleRefreshTokenExpiredException(RefreshTokenExpiredException e) {
        HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;
        ResponseCookie cookie = generateEmptyRefreshCookie();


        log.warn("RefreshTokenExpiredException foi lancada");
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(generateExceptionResponse(e, "Refresh token expirado, realizar novo login", httpStatus));
    }


    private ExceptionResponse generateExceptionResponse(RuntimeException e, String title, HttpStatus httpStatus) {
        return ExceptionResponse.builder()
                .status(httpStatus.value())
                .title(title)
                .message(e.getMessage())
                .timestamp(LocalDateTime.now())
                .build();
    }

    private ResponseCookie generateEmptyRefreshCookie() {
        return ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/auth")
                .maxAge(0)
                .build();
    }
}
