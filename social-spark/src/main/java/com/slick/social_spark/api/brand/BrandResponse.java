package com.slick.social_spark.api.brand;

import com.slick.social_spark.model.Brand;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BrandResponse(UUID id, String email, String name, String description, List<String> goals,
                            String website, String targetAudience, List<String> niches, List<String> challenges,
                            Instant createdAt, Instant updatedAt) {
    public static BrandResponse from(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getEmail(), brand.getName(), brand.getDescription(), brand.getGoals(),
                brand.getWebsite(), brand.getTargetAudience(), brand.getNiches(), brand.getChallenges(), brand.getCreatedAt(), brand.getUpdatedAt());
    }
}
