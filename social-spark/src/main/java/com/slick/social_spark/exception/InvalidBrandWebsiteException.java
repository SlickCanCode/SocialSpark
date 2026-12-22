package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class InvalidBrandWebsiteException extends ApplicationException {
    public InvalidBrandWebsiteException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_BRAND_WEBSITE", "Website must be a complete http or https URL.");
    }
}
