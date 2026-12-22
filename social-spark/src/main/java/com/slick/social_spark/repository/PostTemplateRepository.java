package com.slick.social_spark.repository;

import com.slick.social_spark.model.PostTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostTemplateRepository extends JpaRepository<PostTemplate, UUID> {
    List<PostTemplate> findAllBySocialChannelIdOrderByName(UUID channelId);
    Optional<PostTemplate> findByIdAndSocialChannelId(UUID id, UUID channelId);
}
