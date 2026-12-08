package com.shopflow.order.exception;

/** Technical failure of a remote service (timeout, connection refused, open circuit...). */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
}
