package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class InvalidTimeZoneException extends ApplicationException {
    public InvalidTimeZoneException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_TIME_ZONE", "Use a valid IANA time zone, such as Africa/Lagos.");
    }
}
