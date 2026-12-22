package com.slick.social_spark.repository;

import com.slick.social_spark.model.SocialAccount;
import com.slick.social_spark.model.SocialPlatform;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialAccountRepository extends JpaRepository<SocialAccount, UUID> {
    List<SocialAccount> findAllByBrandIdOrderByPlatformAscDisplayNameAsc(UUID brandId);
    Optional<SocialAccount> findByBrandIdAndPlatformAndExternalAccountId(UUID brandId, SocialPlatform platform, String externalAccountId);
    boolean existsByAuthorizationId(UUID authorizationId);
}
