package com.slick.social_spark.repository;

import com.slick.social_spark.model.DashboardKnowledgeSnapshot;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashboardKnowledgeSnapshotRepository extends JpaRepository<DashboardKnowledgeSnapshot, UUID> {
    Optional<DashboardKnowledgeSnapshot> findFirstByBrandIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
            UUID brandId, LocalDate date);
    Optional<DashboardKnowledgeSnapshot> findByBrandIdAndSnapshotDate(UUID brandId, LocalDate date);
}
