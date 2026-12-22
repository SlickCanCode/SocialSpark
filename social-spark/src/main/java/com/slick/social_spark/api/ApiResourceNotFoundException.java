package com.slick.social_spark.api;

import com.slick.social_spark.exception.ApplicationException;
import org.springframework.http.HttpStatus;

public class ApiResourceNotFoundException extends ApplicationException {
    public ApiResourceNotFoundException(String resource) { super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", resource + " was not found."); }
}
