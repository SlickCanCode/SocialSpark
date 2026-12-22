package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;
import java.util.UUID;

public class BrandNotFoundException extends ApplicationException {
    public BrandNotFoundException(UUID id) { super(HttpStatus.NOT_FOUND, "BRAND_NOT_FOUND", "Brand was not found."); }
}
