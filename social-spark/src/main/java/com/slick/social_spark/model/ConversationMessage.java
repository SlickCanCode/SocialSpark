package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversation_messages", indexes = @Index(name = "ix_conversation_messages_activity", columnList = "conversation_id, role, created_at DESC"), uniqueConstraints = {
        @UniqueConstraint(name = "uq_conversation_message_sequence", columnNames = {"conversation_id", "sequence_number"})
})
public class ConversationMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageRole role;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    /** Optional provider model identifier, useful when models change during a conversation. */
    @Column(length = 100)
    private String model;

    /** Optional tool name for TOOL messages; null for ordinary user/assistant messages. */
    @Column(name = "tool_name", length = 120)
    private String toolName;

    @Column(name = "prompt_tokens")
    private Integer promptTokens;

    @Column(name = "completion_tokens")
    private Integer completionTokens;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ConversationMessage() {}

    public ConversationMessage(Conversation conversation, long sequenceNumber, MessageRole role, String content) {
        this.conversation = conversation;
        this.sequenceNumber = sequenceNumber;
        this.role = role;
        this.content = content;
    }

    @PrePersist
    protected void onCreate() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public Conversation getConversation() { return conversation; }
    public long getSequenceNumber() { return sequenceNumber; }
    public MessageRole getRole() { return role; }
    public String getContent() { return content; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public Integer getPromptTokens() { return promptTokens; }
    public void setPromptTokens(Integer promptTokens) { this.promptTokens = promptTokens; }
    public Integer getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(Integer completionTokens) { this.completionTokens = completionTokens; }
    public Instant getCreatedAt() { return createdAt; }
}
