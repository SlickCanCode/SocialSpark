package com.slick.social_spark.repository;

import com.slick.social_spark.model.Brand;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface DashboardActivityRepository extends Repository<Brand, UUID> {
    @Query(value = """
            SELECT DISTINCT CAST(EXTRACT(YEAR FROM local_time) * 10000
                + EXTRACT(MONTH FROM local_time) * 100 + EXTRACT(DAY FROM local_time) AS INTEGER)
            FROM (
                SELECT
                (activity_at + (CAST(:offsetSeconds AS INTEGER) * INTERVAL '1' SECOND)) AT TIME ZONE CAST(:zone AS VARCHAR) AS local_time
                FROM (
            SELECT j.created_at AS activity_at FROM journal_entries j
            WHERE j.brand_id = :brandId AND j.created_at < :to
            UNION ALL
            SELECT j.updated_at FROM journal_entries j
            WHERE j.brand_id = :brandId AND j.updated_at < :to
                AND j.updated_at <> j.created_at
            UNION ALL
            SELECT i.created_at FROM brainstorm_ideas i
            WHERE i.brand_id = :brandId AND i.created_at < :to
            UNION ALL
            SELECT i.updated_at FROM brainstorm_ideas i
            WHERE i.brand_id = :brandId AND i.updated_at < :to
                AND i.updated_at <> i.created_at
            UNION ALL
            SELECT l.occurred_at FROM brand_login_activities l
            WHERE l.brand_id = :brandId AND l.occurred_at < :to
            UNION ALL
            SELECT d.created_at FROM content_drafts d JOIN social_channels c ON c.id = d.social_channel_id
            WHERE c.brand_id = :brandId AND d.created_at < :to
            UNION ALL
            SELECT d.updated_at FROM content_drafts d JOIN social_channels c ON c.id = d.social_channel_id
            WHERE c.brand_id = :brandId AND d.updated_at < :to
                AND d.updated_at <> d.created_at
            UNION ALL
            SELECT m.created_at FROM conversation_messages m JOIN conversations c ON c.id = m.conversation_id
            WHERE c.brand_id = :brandId AND m.role = 'USER' AND m.created_at < :to
                ) activity
            ) localized_activity
            """, nativeQuery = true)
    List<Integer> findActivityDayKeys(@Param("brandId") UUID brandId, @Param("to") Instant to,
            @Param("zone") String zone, @Param("offsetSeconds") int offsetSeconds);
}
