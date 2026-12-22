package com.slick.social_spark.repository;

import com.slick.social_spark.model.JournalEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    List<JournalEntry> findAllByBrandIdOrderByOccurredAtDesc(UUID brandId);
    List<JournalEntry> findByBrandIdOrderByOccurredAtDescIdDesc(UUID brandId, Pageable pageable);
    Optional<JournalEntry> findByIdAndBrandId(UUID id, UUID brandId);
    Optional<JournalEntry> findFirstByBrandIdOrderByCreatedAtDesc(UUID brandId);
    long countByBrandId(UUID brandId);
    long countByBrandIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(UUID brandId, Instant from, Instant to);
}
