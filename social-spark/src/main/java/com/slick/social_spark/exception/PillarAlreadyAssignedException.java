package com.slick.social_spark.exception;

import org.springframework.http.HttpStatus;

public class PillarAlreadyAssignedException extends ApplicationException {
    public PillarAlreadyAssignedException() {
        super(HttpStatus.CONFLICT, "PILLAR_ALREADY_ASSIGNED", "A content pillar can belong to only one content type.");
    }
}
