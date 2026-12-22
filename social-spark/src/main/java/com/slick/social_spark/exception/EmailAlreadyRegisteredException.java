package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class EmailAlreadyRegisteredException extends ApplicationException {
    public EmailAlreadyRegisteredException() { super(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "An account with this email already exists."); }
}
