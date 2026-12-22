package com.slick.social_spark.repository;

import com.slick.social_spark.model.ConversationMessage;
import com.slick.social_spark.model.MessageRole;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, UUID> {
    Slice<ConversationMessage> findAllByConversationIdAndConversationBrandIdAndRoleInOrderBySequenceNumberDesc(
            UUID conversationId, UUID brandId, Collection<MessageRole> roles, Pageable pageable);

    Slice<ConversationMessage> findAllByConversationIdAndConversationBrandIdOrderBySequenceNumberDesc(
            UUID conversationId, UUID brandId, Pageable pageable);
}
