package com.slick.social_spark.service;

import com.slick.social_spark.api.auth.AuthResponse;
import com.slick.social_spark.api.auth.LoginRequest;
import com.slick.social_spark.api.auth.RegisterRequest;
import com.slick.social_spark.exception.EmailAlreadyRegisteredException;
import com.slick.social_spark.exception.InvalidCredentialsException;
import com.slick.social_spark.exception.InvalidRefreshTokenException;
import com.slick.social_spark.exception.RefreshTokenReuseException;
import com.slick.social_spark.model.Brand;
import com.slick.social_spark.model.BrandLoginActivity;
import com.slick.social_spark.model.RefreshToken;
import com.slick.social_spark.repository.BrandLoginActivityRepository;
import com.slick.social_spark.repository.BrandRepository;
import com.slick.social_spark.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class AuthService {
    private final BrandRepository brands;
    private final BrandLoginActivityRepository loginActivities;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenTtl;
    private final String issuer;
    private final Duration refreshTokenTtl;
    private final Duration refreshFamilyTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(BrandRepository brands, BrandLoginActivityRepository loginActivities, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       @Value("${socialspark.security.access-token-ttl}") Duration tokenTtl,
                       @Value("${socialspark.security.jwt-issuer}") String issuer,
                       @Value("${socialspark.security.refresh-token-ttl}") Duration refreshTokenTtl,
                       @Value("${socialspark.security.refresh-family-ttl}") Duration refreshFamilyTtl) {
        this.brands=brands; this.loginActivities=loginActivities; this.refreshTokens=refreshTokens;
        this.passwordEncoder=passwordEncoder; this.jwtEncoder=jwtEncoder; this.tokenTtl=tokenTtl;
        this.issuer=issuer; this.refreshTokenTtl=refreshTokenTtl; this.refreshFamilyTtl=refreshFamilyTtl;
        if (tokenTtl.isNegative() || tokenTtl.isZero() || refreshTokenTtl.isNegative() || refreshTokenTtl.isZero()
                || refreshFamilyTtl.compareTo(refreshTokenTtl) < 0) {
            throw new IllegalArgumentException("Token lifetimes must be positive and refresh-family lifetime must be at least the refresh-token lifetime.");
        }
    }

    @Transactional
    public IssuedAuthSession register(RegisterRequest request) {
        String email = normalize(request.email());
        if (brands.existsByEmail(email)) throw new EmailAlreadyRegisteredException();
        Brand brand = new Brand(request.name().trim(), null);
        brand.setEmail(email); 
        brand.setPasswordHash(passwordEncoder.encode(request.password()));
        brand = brands.save(brand);
        recordSuccessfulLogin(brand);
        return startSession(brand);
    }

    @Transactional
    public IssuedAuthSession login(LoginRequest request) {
        String email=normalize(request.email());
        Brand brand=brands.findByEmail(email).orElseThrow(InvalidCredentialsException::new);
        if (brand.getPasswordHash()==null || !passwordEncoder.matches(request.password(), brand.getPasswordHash())) throw new InvalidCredentialsException();
        recordSuccessfulLogin(brand);
        return startSession(brand);
    }

    @Transactional(noRollbackFor = {RefreshTokenReuseException.class, InvalidRefreshTokenException.class})
    public IssuedAuthSession refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) throw new InvalidRefreshTokenException();
        RefreshToken current = refreshTokens.findByTokenHashForUpdate(hash(rawRefreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = Instant.now();
        if (current.getConsumedAt() != null) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw new RefreshTokenReuseException();
        }
        if (current.getRevokedAt() != null) throw new InvalidRefreshTokenException();
        if (!current.getExpiresAt().isAfter(now) || !current.getFamilyExpiresAt().isAfter(now)) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw new InvalidRefreshTokenException();
        }

        current.consume(now);
        String nextRawToken = newRefreshToken();
        Instant nextExpiresAt = min(now.plus(refreshTokenTtl), current.getFamilyExpiresAt());
        refreshTokens.save(new RefreshToken(UUID.randomUUID(), current.getBrand(), current.getFamilyId(),
                hash(nextRawToken), now, nextExpiresAt, current.getFamilyExpiresAt()));
        return createSessionResponse(current.getBrand(), nextRawToken, nextExpiresAt);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeRefreshSession(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) return;
        refreshTokens.findByTokenHashForUpdate(hash(rawRefreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), Instant.now()));
    }

    @Transactional
    public void revokeAllSessions(UUID brandId) {
        refreshTokens.revokeAllForBrand(brandId, Instant.now());
    }

    @Transactional
    public IssuedAuthSession startSession(Brand brand) {
        Instant now = Instant.now();
        Instant familyExpiresAt = now.plus(refreshFamilyTtl);
        Instant expiresAt = min(now.plus(refreshTokenTtl), familyExpiresAt);
        String rawToken = newRefreshToken();
        refreshTokens.save(new RefreshToken(UUID.randomUUID(), brand, UUID.randomUUID(), hash(rawToken),
                now, expiresAt, familyExpiresAt));
        return createSessionResponse(brand, rawToken, expiresAt);
    }

    @Transactional
    public void recordSuccessfulLogin(Brand brand) {
        loginActivities.save(new BrandLoginActivity(brand, Instant.now()));
    }

    private IssuedAuthSession createSessionResponse(Brand brand, String refreshToken, Instant refreshExpiresAt) {
        IssuedAccessToken access = issue(brand);
        AuthResponse response = new AuthResponse(brand.getId(), brand.getEmail(), access.expiresAt());
        return new IssuedAuthSession(response, access.value(), access.expiresAt(), refreshToken, refreshExpiresAt);
    }

    private IssuedAccessToken issue(Brand brand) {
        Instant now=Instant.now(), expires=now.plus(tokenTtl);
        JwtClaimsSet claims=JwtClaimsSet.builder().issuer(issuer).issuedAt(now).expiresAt(expires)
                .subject(brand.getId().toString()).claim("email", brand.getEmail()).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token=jwtEncoder.encode(JwtEncoderParameters.from(header,claims)).getTokenValue();
        return new IssuedAccessToken(token, expires); 
    }

    private String newRefreshToken() {
        byte[] value = new byte[32];
        secureRandom.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private Instant min(Instant first, Instant second) { return first.isBefore(second) ? first : second; }

    private record IssuedAccessToken(String value, Instant expiresAt) {}

    public static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
