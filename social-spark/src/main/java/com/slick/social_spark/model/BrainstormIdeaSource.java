package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "brainstorm_idea_sources", indexes = {
        @Index(name = "ix_brainstorm_idea_sources_idea", columnList = "brainstorm_idea_id"),
        @Index(name = "ix_brainstorm_idea_sources_journal", columnList = "journal_entry_id"),
        @Index(name = "ix_brainstorm_idea_sources_conversation", columnList = "conversation_id")
})
public class BrainstormIdeaSource {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brainstorm_idea_id", nullable = false)
    private BrainstormIdea brainstormIdea;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 24)
    private BrainstormIdeaSourceType sourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_entry_id")
    private JournalEntry journalEntry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    private Conversation conversation;

    @Column(name = "brand_context_snapshot", columnDefinition = "text")
    private String brandContextSnapshot;

    @Column(name = "title_snapshot", length = 200)
    private String titleSnapshot;

    @Column(name = "excerpt_snapshot", columnDefinition = "text")
    private String excerptSnapshot;

    protected BrainstormIdeaSource() {}

    private BrainstormIdeaSource(BrainstormIdea idea, BrainstormIdeaSourceType sourceType,
                                 JournalEntry journalEntry, Conversation conversation, String brandContextSnapshot) {
        this.brainstormIdea = idea;
        this.sourceType = sourceType;
        this.journalEntry = journalEntry;
        this.conversation = conversation;
        this.brandContextSnapshot = brandContextSnapshot;
    }

    public static BrainstormIdeaSource fromJournalEntry(BrainstormIdea idea, JournalEntry entry) {
        return new BrainstormIdeaSource(idea, BrainstormIdeaSourceType.JOURNAL_ENTRY, entry, null, null);
    }

    public static BrainstormIdeaSource fromConversation(BrainstormIdea idea, Conversation conversation) {
        return new BrainstormIdeaSource(idea, BrainstormIdeaSourceType.CONVERSATION, null, conversation, null);
    }

    /** Snapshot should be a JSON document containing the brand context used to generate this idea. */
    public static BrainstormIdeaSource fromBrandContext(BrainstormIdea idea, String snapshot) {
        return new BrainstormIdeaSource(idea, BrainstormIdeaSourceType.BRAND_CONTEXT, null, null, snapshot);
    }

    public void setSnapshot(String title, String excerpt) {
        this.titleSnapshot = title;
        this.excerptSnapshot = excerpt;
    }

    public String getTitleSnapshot() { return titleSnapshot; }
    public String getExcerptSnapshot() { return excerptSnapshot; }
    public UUID getId() { return id; }
    public BrainstormIdea getBrainstormIdea() { return brainstormIdea; }
    public BrainstormIdeaSourceType getSourceType() { return sourceType; }
    public JournalEntry getJournalEntry() { return journalEntry; }
    public Conversation getConversation() { return conversation; }
    public String getBrandContextSnapshot() { return brandContextSnapshot; }
}
