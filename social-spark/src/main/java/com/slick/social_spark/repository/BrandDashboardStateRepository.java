package com.slick.social_spark.repository;

import com.slick.social_spark.model.BrandDashboardState;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrandDashboardStateRepository extends JpaRepository<BrandDashboardState, UUID> {}
