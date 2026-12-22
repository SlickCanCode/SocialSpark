package com.slick.social_spark.repository;

import com.slick.social_spark.model.BrandLoginActivity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrandLoginActivityRepository extends JpaRepository<BrandLoginActivity, UUID> {}
