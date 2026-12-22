package com.slick.social_spark.api.brand;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateBrandRequest(@Pattern(regexp=".*\\S.*", message="must not be blank") @Size(max=120) String name,
                                 @Size(max=10000) String description,
                                 @Size(max=50) List<@NotBlank @Size(max=500) String> goals,
                                 @Size(max=2048) String website,
                                 @Size(max=5000) String targetAudience,
                                 @Size(max=50) List<@NotBlank @Size(max=120) String> niches,
                                 @Size(max=50) List<@NotBlank @Size(max=500) String> challenges) {}
