package com.example.authentication_api.exception;

public class RefreshTokenReuseException extends RuntimeException {
    public RefreshTokenReuseException(String message) {
        super(message);
    }

    public RefreshTokenReuseException() {
        super("Foi detectado o uso de um refresh token revogado.");
    }
}
