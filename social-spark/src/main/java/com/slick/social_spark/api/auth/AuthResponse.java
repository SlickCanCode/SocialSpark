package com.slick.social_spark.api.auth;

import java.util.UUID;
import java.time.Instant;

/** Authentication metadata. Credentials are delivered only through HttpOnly cookies. */
public record AuthResponse(UUID brandId, String email, Instant accessExpiresAt) {}
