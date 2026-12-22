package com.slick.social_spark.repository;

import com.slick.social_spark.model.ContentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentTypeRepository extends JpaRepository<ContentType, UUID> {
    List<ContentType> findAllByBrandIdOrderByName(UUID brandId);
    Optional<ContentType> findByIdAndBrandId(UUID id, UUID brandId);
    long countByBrandId(UUID brandId);
}
