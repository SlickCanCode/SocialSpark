package com.slick.social_spark.repository;

import com.slick.social_spark.model.BrainstormIdea;
import com.slick.social_spark.model.IdeaStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrainstormIdeaRepository extends JpaRepository<BrainstormIdea, UUID> {
    List<BrainstormIdea> findAllByBrandIdOrderByCreatedAtDesc(UUID brandId);
    List<BrainstormIdea> findByBrandIdAndStatusNotOrderByCreatedAtDescIdDesc(UUID brandId, IdeaStatus excludedStatus);
    List<BrainstormIdea> findTop3ByBrandIdAndStatusNotOrderByCreatedAtDesc(UUID brandId, IdeaStatus excludedStatus);
    Optional<BrainstormIdea> findByIdAndBrandId(UUID id, UUID brandId);
    long countByBrandId(UUID brandId);
    long countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID brandId, Instant from, Instant to);
    long countByBrandIdAndCreatedAtLessThan(UUID brandId, Instant to);
}
