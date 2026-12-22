package com.slick.social_spark.repository;

import com.slick.social_spark.model.Conversation;
import com.slick.social_spark.model.MessageRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    Slice<Conversation> findAllByBrandIdAndArchivedAtIsNullOrderByUpdatedAtDescIdDesc(UUID brandId, Pageable pageable);
    Slice<Conversation> findAllByBrandIdAndArchivedAtIsNotNullOrderByUpdatedAtDescIdDesc(UUID brandId, Pageable pageable);
    @Query("""
            select c from Conversation c where c.brand.id = :brandId and c.archivedAt is null
            and exists (select m.id from ConversationMessage m where m.conversation = c and m.role = :role
                and trim(m.content) <> '')
            order by c.updatedAt desc, c.id desc
            """)
    List<Conversation> findRecentForIdeas(@Param("brandId") UUID brandId, @Param("role") MessageRole role, Pageable pageable);

    Optional<Conversation> findByIdAndBrandId(UUID id, UUID brandId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.id = :conversationId and c.brand.id = :brandId")
    Optional<Conversation> findByIdAndBrandIdForMessageAppend(@Param("conversationId") UUID conversationId, @Param("brandId") UUID brandId);
}
