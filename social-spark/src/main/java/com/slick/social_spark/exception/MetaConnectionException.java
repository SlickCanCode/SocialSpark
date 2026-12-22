package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class MetaConnectionException extends ApplicationException {
    public MetaConnectionException(String code, String message, HttpStatus status) { super(status, code, message); }
    public MetaConnectionException(String code, String message, HttpStatus status, Throwable cause) {
        super(status, code, message);
        initCause(cause);
    }
}
