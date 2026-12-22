package com.slick.social_spark.repository;

import com.slick.social_spark.model.ConversationMessage;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, UUID> {
    Slice<ConversationMessage> findAllByConversationIdAndConversationBrandIdOrderBySequenceNumberDesc(
            UUID conversationId, UUID brandId, Pageable pageable);
}
