package com.slick.social_spark.service;

import com.slick.social_spark.api.brand.UpdateBrandRequest;
import com.slick.social_spark.api.brand.BrandResponse;
import com.slick.social_spark.exception.BrandNotFoundException;
import com.slick.social_spark.exception.InvalidBrandWebsiteException;
import com.slick.social_spark.model.Brand;
import com.slick.social_spark.repository.BrandRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BrandService {
    private final BrandRepository brands;
    public BrandService(BrandRepository brands) { this.brands=brands; }

    @Transactional(readOnly=true)
    public Brand getOwnedBrand(UUID id) { return brands.findById(id).orElseThrow(() -> new BrandNotFoundException(id)); }

    @Transactional(readOnly=true)
    public BrandResponse getProfile(UUID authenticatedBrandId) { return BrandResponse.from(getOwnedBrand(authenticatedBrandId)); }

    @Transactional(readOnly=true)
    public boolean needsOnboarding(UUID authenticatedBrandId) {
        Brand brand = getOwnedBrand(authenticatedBrandId);
        return (brand.getDescription() == null || brand.getDescription().isBlank())
                && (brand.getTargetAudience() == null || brand.getTargetAudience().isBlank())
                && brand.getNiches().isEmpty()
                && brand.getGoals().isEmpty();
    }

    public BrandResponse update(UUID authenticatedBrandId, UpdateBrandRequest request) {
        Brand brand = getOwnedBrand(authenticatedBrandId);
        if (request.name() != null) brand.setName(request.name().trim());
        if (request.description() != null) brand.setDescription(blankToNull(request.description()));
        if (request.goals() != null) brand.setGoals(normalizeLabels(request.goals()));
        if (request.website() != null) brand.setWebsite(normalizeWebsite(request.website()));
        if (request.targetAudience() != null) brand.setTargetAudience(blankToNull(request.targetAudience()));
        if (request.niches() != null) brand.setNiches(normalizeLabels(request.niches()));
        if (request.challenges() != null) brand.setChallenges(normalizeLabels(request.challenges()));
        return BrandResponse.from(brands.save(brand));
    }

    private java.util.List<String> normalizeLabels(java.util.List<String> values) {
        return new LinkedHashSet<>(values.stream().map(String::trim).toList()).stream().toList();
    }

    private String blankToNull(String value) { String trimmed=value.trim(); return trimmed.isEmpty()?null:trimmed; }

    private String normalizeWebsite(String value) {
        String trimmed=value.trim();
        if (trimmed.isEmpty()) return null;
        try {
            URI uri=new URI(trimmed);
            String scheme=uri.getScheme();
            if (uri.isAbsolute() && uri.getHost()!=null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) return uri.toASCIIString();
        } catch (URISyntaxException ignored) {
            // Return a safe validation error instead of leaking URI parser details.
        }
        throw new InvalidBrandWebsiteException();
    }
}
