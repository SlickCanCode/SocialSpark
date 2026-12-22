package com.slick.social_spark.service;

import com.slick.social_spark.api.auth.AuthResponse;
import java.time.Instant;

/** Internal issuance result; raw tokens must only be written to HttpOnly cookies. */
public record IssuedAuthSession(AuthResponse authentication, String accessToken, Instant accessExpiresAt,
                                String refreshToken, Instant refreshExpiresAt) {}
