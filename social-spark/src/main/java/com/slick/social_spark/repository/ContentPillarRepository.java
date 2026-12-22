package com.slick.social_spark.repository;

import com.slick.social_spark.model.ContentPillar;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentPillarRepository extends JpaRepository<ContentPillar, UUID> {
    List<ContentPillar> findAllByBrandIdOrderByName(UUID brandId);
    Optional<ContentPillar> findByIdAndBrandId(UUID id, UUID brandId);
    long countByBrandId(UUID brandId);
}
