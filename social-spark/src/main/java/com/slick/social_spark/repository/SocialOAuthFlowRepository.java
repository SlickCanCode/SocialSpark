package com.slick.social_spark.repository;

import com.slick.social_spark.model.SocialOAuthFlow;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SocialOAuthFlowRepository extends JpaRepository<SocialOAuthFlow, UUID> {
    Optional<SocialOAuthFlow> findByStateHash(String stateHash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from SocialOAuthFlow f where f.stateHash = :stateHash")
    Optional<SocialOAuthFlow> findByStateHashForUpdate(@Param("stateHash") String stateHash);
    Optional<SocialOAuthFlow> findByIdAndBrandId(UUID id, UUID brandId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from SocialOAuthFlow f where f.id = :id")
    Optional<SocialOAuthFlow> findByIdForUpdate(@Param("id") UUID id);
    void deleteByExpiresAtBefore(java.time.Instant instant);
}
