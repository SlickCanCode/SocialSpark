package com.slick.social_spark.repository;

import com.slick.social_spark.model.SocialChannel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialChannelRepository extends JpaRepository<SocialChannel, UUID> {
    List<SocialChannel> findAllByBrandIdOrderByPlatform(UUID brandId);
    Optional<SocialChannel> findByIdAndBrandId(UUID id, UUID brandId);
    long countByBrandId(UUID brandId);
}
