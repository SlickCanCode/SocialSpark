package com.slick.social_spark.repository;

import com.slick.social_spark.model.ContentDraft;
import com.slick.social_spark.model.DraftStatus;
import com.slick.social_spark.model.SocialPlatform;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentDraftRepository extends JpaRepository<ContentDraft, UUID> {
    List<ContentDraft> findAllBySocialChannelBrandIdOrderByCreatedAtDesc(UUID brandId);
    Optional<ContentDraft> findByIdAndSocialChannelBrandId(UUID id, UUID brandId);
    long countBySocialChannelBrandId(UUID brandId);
    long countBySocialChannelBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID brandId, Instant from, Instant to);
    @EntityGraph(attributePaths = "socialChannel")
    List<ContentDraft> findTop3BySocialChannelBrandIdAndStatusAndApprovedAtNotNullAndSocialChannelPlatformInOrderByApprovedAtDesc(
            UUID brandId, DraftStatus status, Collection<SocialPlatform> platforms);
}
