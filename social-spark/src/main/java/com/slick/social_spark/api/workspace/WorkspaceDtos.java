package com.slick.social_spark.api.workspace;

import com.slick.social_spark.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class WorkspaceDtos {
    private WorkspaceDtos() {}
    public record PillarRequest(@NotBlank @Size(max=120) String name, @Size(max=10000) String description) {}
    public record PillarResponse(UUID id, String name, String description, UUID contentTypeId) {
        public static PillarResponse from(ContentPillar p) {
            return new PillarResponse(p.getId(), p.getName(), p.getDescription(),
                    p.getContentType() == null ? null : p.getContentType().getId());
        }
    }
    public record ContentTypeRequest(@NotBlank @Size(max=120) String name, @Size(max=10000) String description,
                                     @Size(max=50) Set<@NotNull UUID> pillarIds) {}
    public record ContentTypeResponse(UUID id, String name, String description, List<UUID> pillarIds) {
        public static ContentTypeResponse from(ContentType type) {
            return new ContentTypeResponse(type.getId(), type.getName(), type.getDescription(),
                    type.getPillars().stream().sorted(Comparator.comparing(ContentPillar::getName)).map(ContentPillar::getId).toList());
        }
    }
    public record StrategyItemRequest(@NotBlank @Size(max=120) String name, @Size(max=10000) String description,
                                      @NotNull @Size(max=50) List<@NotBlank @Size(max=120) String> pillars) {}
    public record ReplaceStrategyRequest(@NotNull @Size(max=50) List<@Valid @NotNull StrategyItemRequest> contentTypes) {}
    public record StrategyResponse(List<ContentTypeResponse> contentTypes, List<PillarResponse> pillars) {}
    public record ChannelRequest(@NotNull SocialPlatform platform, @Size(max=120) String handle) {}
    public record ReplaceChannelsRequest(@NotNull @Size(max=50) List<@Valid @NotNull ChannelRequest> channels) {}
    public record ChannelResponse(UUID id, SocialPlatform platform, String handle) {
        public static ChannelResponse from(SocialChannel c) { return new ChannelResponse(c.getId(), c.getPlatform(), c.getHandle()); }
    }
    public record TemplateRequest(@NotBlank @Size(max=120) String name, @Size(max=10000) String description, @Size(max=20000) String structure) {}
    public record TemplateResponse(UUID id, UUID channelId, String name, String description, String structure) {
        public static TemplateResponse from(PostTemplate t) { return new TemplateResponse(t.getId(), t.getSocialChannel().getId(), t.getName(), t.getDescription(), t.getStructure()); }
    }
    public record IdeaRequest(@NotBlank @Size(max=200) String title, @NotBlank @Size(max=20000) String body,
                              IdeaStatus status) {}
    public record IdeaResponse(UUID id, String title, String body, IdeaStatus status, Instant createdAt, Instant updatedAt) {
        public static IdeaResponse from(BrainstormIdea i) { return new IdeaResponse(i.getId(), i.getTitle(), i.getBody(), i.getStatus(), i.getCreatedAt(), i.getUpdatedAt()); }
    }
    public record JournalEntryRequest(@NotNull Instant occurredAt, @Size(max=200) String title, @NotBlank @Size(max=30000) String body, JournalEntry.Source source) {}
    public record JournalEntryResponse(UUID id, Instant occurredAt, String title, String body, Instant createdAt, Instant updatedAt, JournalEntry.Source source) {
        public static JournalEntryResponse from(JournalEntry e) { return new JournalEntryResponse(e.getId(), e.getOccurredAt(), e.getTitle(), e.getBody(), e.getCreatedAt(), e.getUpdatedAt(), e.getSource()); }
    }
    public record DraftRequest(@NotNull UUID channelId, @Size(max=50) Set<@NotNull UUID> pillarIds,
                               @Size(max=50) Set<@NotNull UUID> contentTypeIds,
                               @NotNull DraftFormat format, @NotNull DraftStatus status,
                               @Size(max=200) String title, @NotBlank @Size(max=50000) String content, Instant scheduledFor) {}
    public record DraftResponse(UUID id, UUID channelId, List<UUID> pillarIds, List<UUID> contentTypeIds,
                                DraftFormat format, DraftStatus status, String title, String content,
                                Instant scheduledFor, Instant createdAt, Instant updatedAt) {
        public static DraftResponse from(ContentDraft d) { return new DraftResponse(d.getId(), d.getSocialChannel().getId(), d.getPillars().stream().sorted(Comparator.comparing(ContentPillar::getName)).map(ContentPillar::getId).toList(), d.getContentTypes().stream().sorted(Comparator.comparing(ContentType::getName)).map(ContentType::getId).toList(), d.getFormat(), d.getStatus(),
                d.getTitle(), d.getContent(), d.getScheduledFor(), d.getCreatedAt(), d.getUpdatedAt()); }
    }
}
