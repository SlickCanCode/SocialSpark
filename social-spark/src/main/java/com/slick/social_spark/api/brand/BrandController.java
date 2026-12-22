package com.slick.social_spark.api.brand;

import com.slick.social_spark.service.BrandService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/brand")
public class BrandController {
    private final BrandService brands;
    public BrandController(BrandService brands) { this.brands=brands; }

    @GetMapping
    public BrandResponse get(@AuthenticationPrincipal Jwt jwt) {
        return brands.getProfile(UUID.fromString(jwt.getSubject()));
    }

    @PatchMapping
    public BrandResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateBrandRequest request) {
        return brands.update(UUID.fromString(jwt.getSubject()), request);
    }
}
