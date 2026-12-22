package com.slick.social_spark.repository;

import com.slick.social_spark.model.IdeaSuggestion;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface IdeaSuggestionRepository extends JpaRepository<IdeaSuggestion, UUID> {
    Optional<IdeaSuggestion> findByIdAndBrandIdAndExpiresAtAfter(UUID id, UUID brandId, Instant expiresAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<IdeaSuggestion> findLockedByIdAndBrandId(UUID id, UUID brandId);

    @Modifying
    @Query("delete from IdeaSuggestion s where s.expiresAt <= :now")
    void deleteExpired(Instant now);
}
