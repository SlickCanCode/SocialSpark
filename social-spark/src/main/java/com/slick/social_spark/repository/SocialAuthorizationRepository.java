package com.slick.social_spark.repository;

import com.slick.social_spark.model.SocialAuthorization;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialAuthorizationRepository extends JpaRepository<SocialAuthorization, UUID> {
    List<SocialAuthorization> findAllByBrandId(UUID brandId);
}
