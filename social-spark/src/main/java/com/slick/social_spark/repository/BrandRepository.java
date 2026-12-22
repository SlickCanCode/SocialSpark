package com.slick.social_spark.repository;

import com.slick.social_spark.model.Brand;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrandRepository extends JpaRepository<Brand, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Brand b where b.id = :brandId")
    Optional<Brand> lockForDashboardAcknowledgement(@Param("brandId") UUID brandId);

    Optional<Brand> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<Brand> findByGoogleSubject(String googleSubject);
}
