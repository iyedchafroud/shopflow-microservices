package com.shopflow.order.exception;

import org.springframework.http.HttpStatus;

/** Expected business error: triggers NEITHER retry NOR circuit breaker (see application.yml). */
public class BusinessException extends RuntimeException {
    private final HttpStatus status;
    public BusinessException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus getStatus() { return status; }
}
