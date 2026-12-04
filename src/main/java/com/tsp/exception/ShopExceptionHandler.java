package com.tsp.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ShopExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(ShopException.class)
    public ResponseEntity<ShopErrorResponse> handleShopException(ShopException exception) {
        return error(exception.getMessage(), exception.getStatus());
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ShopErrorResponse> handleDataConflict(DataIntegrityViolationException exception) {
        logger.warn("Database constraint prevented a shop operation", exception);
        return error("The request conflicts with existing data.", HttpStatus.CONFLICT);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ShopErrorResponse> handleUnexpectedException(Exception exception) {
        logger.error("Unexpected error while processing a shop request", exception);
        return error("An unexpected error occurred.", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            logger.error("Server error while processing a shop request", exception);
        }
        String message = status.value() == 400 ? "Invalid request body, parameters or ID."
                : status.is5xxServerError() ? "An unexpected error occurred."
                : HttpStatus.valueOf(status.value()).getReasonPhrase();
        // Keep Spring's status, protocol headers and committed-response handling.
        return super.handleExceptionInternal(exception, response(message, status), headers, status, request);
    }

    private ResponseEntity<ShopErrorResponse> error(String message, HttpStatus status) {
        return new ResponseEntity<>(response(message, status), status);
    }

    private ShopErrorResponse response(String message, HttpStatusCode status) {
        ShopErrorResponse response = new ShopErrorResponse();
        response.setSuccess(false);
        response.setStatus(status.value());
        response.setMessage(message);
        response.setTimeStamp(System.currentTimeMillis());
        return response;
    }
}
