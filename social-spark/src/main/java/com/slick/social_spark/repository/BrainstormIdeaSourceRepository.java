package com.slick.social_spark.repository;

import com.slick.social_spark.model.BrainstormIdeaSource;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrainstormIdeaSourceRepository extends JpaRepository<BrainstormIdeaSource, UUID> {
    @Query("""
            select s from BrainstormIdeaSource s
            left join fetch s.journalEntry
            left join fetch s.conversation
            where s.brainstormIdea.id in :ideaIds
            """)
    List<BrainstormIdeaSource> findAllWithTargetsByIdeaIds(@Param("ideaIds") Collection<UUID> ideaIds);
}
