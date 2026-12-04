package com.tsp.exception;

import org.springframework.http.HttpStatus;

public class ShopException extends RuntimeException {
    private final HttpStatus status;

    public ShopException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public ShopException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
