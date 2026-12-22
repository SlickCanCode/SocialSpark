package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class RefreshTokenReuseException extends ApplicationException {
    public RefreshTokenReuseException() {
        super(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSE", "This session could not be renewed. Please sign in again.");
    }
}
