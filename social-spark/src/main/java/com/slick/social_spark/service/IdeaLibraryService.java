package com.slick.social_spark.service;

import com.slick.social_spark.api.ideas.IdeaDtos.Idea;
import com.slick.social_spark.api.ideas.IdeaDtos.Source;
import com.slick.social_spark.exception.ApplicationException;
import com.slick.social_spark.exception.BrandNotFoundException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class IdeaLibraryService {
    private final BrandRepository brands;
    private final BrainstormIdeaRepository ideas;
    private final BrainstormIdeaSourceRepository sources;
    private final IdeaSuggestionRepository suggestions;
    private final JournalEntryRepository journals;
    private final ConversationRepository conversations;
    private final ObjectMapper json;

    public IdeaLibraryService(BrandRepository brands, BrainstormIdeaRepository ideas, BrainstormIdeaSourceRepository sources,
            IdeaSuggestionRepository suggestions, JournalEntryRepository journals, ConversationRepository conversations,
            ObjectMapper json) {
        this.brands = brands;
        this.ideas = ideas;
        this.sources = sources;
        this.suggestions = suggestions;
        this.journals = journals;
        this.conversations = conversations;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<Idea> list(UUID brandId) {
        if (!brands.existsById(brandId)) throw new BrandNotFoundException(brandId);
        List<BrainstormIdea> saved = ideas.findByBrandIdAndStatusNotOrderByCreatedAtDescIdDesc(brandId, IdeaStatus.ARCHIVED);
        if (saved.isEmpty()) return List.of();
        var byIdea = sources.findAllWithTargetsByIdeaIds(saved.stream().map(BrainstormIdea::getId).toList())
                .stream().collect(Collectors.groupingBy(source -> source.getBrainstormIdea().getId()));
        return saved.stream().map(idea -> toIdea(idea, byIdea.getOrDefault(idea.getId(), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public String previousTitle(UUID brandId, UUID afterId) {
        if (afterId == null) return null;
        return suggestions.findByIdAndBrandIdAndExpiresAtAfter(afterId, brandId, Instant.now())
                .map(suggestion -> readSuggestion(suggestion).title()).orElse(null);
    }

    @Transactional
    public void stage(UUID brandId, List<Idea> generated) {
        Instant expiresAt = Instant.now().plus(Duration.ofHours(24));
        suggestions.saveAll(generated.stream()
                .map(idea -> new IdeaSuggestion(idea.id(), brandId, json.writeValueAsString(idea), expiresAt))
                .toList());
    }

    @Transactional
    public Idea save(UUID brandId, UUID id) {
        IdeaSuggestion suggestion = suggestions.findLockedByIdAndBrandId(id, brandId).orElseThrow(IdeaLibraryService::expired);
        if (!suggestion.getExpiresAt().isAfter(Instant.now())) throw expired();
        BrainstormIdea existing = suggestion.getSavedIdea();
        if (existing != null) return toIdea(existing, List.copyOf(existing.getSources()));

        Brand brand = brands.findById(brandId).orElseThrow(() -> new BrandNotFoundException(brandId));
        Idea generated = readSuggestion(suggestion);
        BrainstormIdea idea = new BrainstormIdea(brand, generated.title(), generated.angle());
        for (Source source : generated.sources()) {
            BrainstormIdeaSource reference = switch (source.kind()) {
                case "journal" -> journals.findByIdAndBrandId(source.id(), brandId)
                        .map(entry -> BrainstormIdeaSource.fromJournalEntry(idea, entry)).orElse(null);
                case "brainstorm" -> conversations.findByIdAndBrandId(source.id(), brandId)
                        .map(conversation -> BrainstormIdeaSource.fromConversation(idea, conversation)).orElse(null);
                case "brand" -> BrainstormIdeaSource.fromBrandContext(idea, json.writeValueAsString(source));
                default -> throw new IllegalStateException("Unknown stored idea source type.");
            };
            if (reference == null) {
                throw new ApplicationException(HttpStatus.CONFLICT, "IDEA_SOURCE_REMOVED",
                        "A source for this idea was removed. Generate a new idea to save.");
            }
            reference.setSnapshot(source.title(), source.excerpt());
            idea.addSource(reference);
        }
        ideas.save(idea);
        suggestion.markSaved(idea);
        return toIdea(idea, List.copyOf(idea.getSources()));
    }

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void clearExpiredSuggestions() {
        suggestions.deleteExpired(Instant.now());
    }

    private Idea readSuggestion(IdeaSuggestion suggestion) {
        try {
            return json.readValue(suggestion.getPayload(), Idea.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored suggestion could not be read.");
        }
    }

    private static Idea toIdea(BrainstormIdea idea, List<BrainstormIdeaSource> rawSources) {
        List<Source> attribution = rawSources.stream().map(IdeaLibraryService::toSource)
                .sorted(Comparator.comparing(Source::kind).reversed().thenComparing(Source::title).thenComparing(Source::id))
                .toList();
        return new Idea(idea.getId(), idea.getTitle(), idea.getBody(), attribution);
    }

    private static Source toSource(BrainstormIdeaSource source) {
        return switch (source.getSourceType()) {
            case JOURNAL_ENTRY -> {
                JournalEntry entry = source.getJournalEntry();
                yield new Source(entry.getId(), "journal",
                        IdeaContextService.titleOr(source.getTitleSnapshot(), IdeaContextService.titleOr(entry.getTitle(), "Journal entry")),
                        source.getExcerptSnapshot() == null ? IdeaContextService.clipped(entry.getBody(), 360) : source.getExcerptSnapshot());
            }
            case CONVERSATION -> new Source(source.getConversation().getId(), "brainstorm",
                    IdeaContextService.titleOr(source.getTitleSnapshot(),
                            IdeaContextService.titleOr(source.getConversation().getTitle(), "Brainstorm conversation")),
                    source.getExcerptSnapshot() == null ? "" : source.getExcerptSnapshot());
            case BRAND_CONTEXT -> new Source(source.getId(), "brand",
                    IdeaContextService.titleOr(source.getTitleSnapshot(), "Your brand setup"),
                    source.getExcerptSnapshot() == null ? "" : source.getExcerptSnapshot());
        };
    }

    private static ApplicationException expired() {
        return new ApplicationException(HttpStatus.NOT_FOUND, "IDEA_SUGGESTION_EXPIRED",
                "This suggestion is unavailable. Generate another idea to save.");
    }
}
