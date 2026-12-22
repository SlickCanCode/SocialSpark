package com.slick.social_spark.service;

import com.slick.social_spark.exception.BrandNotFoundException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdeaContextService {
    private static final List<MessageRole> ROLES = List.of(MessageRole.USER, MessageRole.ASSISTANT);
    private final BrandRepository brands;
    private final JournalEntryRepository journals;
    private final ConversationRepository conversations;
    private final ConversationMessageRepository messages;

    public IdeaContextService(BrandRepository brands, JournalEntryRepository journals,
            ConversationRepository conversations, ConversationMessageRepository messages) {
        this.brands = brands;
        this.journals = journals;
        this.conversations = conversations;
        this.messages = messages;
    }

    @Transactional(readOnly = true)
    public List<ContextSource> load(UUID brandId, int count) {
        Brand brand = brands.findById(brandId).orElseThrow(() -> new BrandNotFoundException(brandId));
        List<ContextSource> sources = new ArrayList<>();
        journals.findByBrandIdOrderByOccurredAtDescIdDesc(brandId, PageRequest.of(0, count == 1 ? 4 : 8))
                .stream().filter(entry -> !entry.getBody().isBlank())
                .forEach(entry -> sources.add(new ContextSource(entry.getId(), "journal",
                        titleOr(entry.getTitle(), "Journal entry · " + entry.getOccurredAt().toString().substring(0, 10)),
                        clipped(entry.getBody(), 1800))));
        for (Conversation conversation : conversations.findRecentForIdeas(brandId, MessageRole.USER,
                PageRequest.of(0, count == 1 ? 2 : 4))) {
            var recent = messages.findAllByConversationIdAndConversationBrandIdAndRoleInOrderBySequenceNumberDesc(
                    conversation.getId(), brandId, ROLES, PageRequest.of(0, 8)).getContent();
            String transcript = String.join("\n", recent.reversed().stream()
                    .filter(message -> !message.getContent().isBlank())
                    .map(message -> (message.getRole() == MessageRole.USER ? "Creator: " : "Assistant: ")
                            + clipped(message.getContent(), 400)).toList());
            if (!transcript.isBlank()) {
                sources.add(new ContextSource(conversation.getId(), "brainstorm",
                        titleOr(conversation.getTitle(), "Brainstorm conversation"), transcript));
            }
        }
        List<String> setup = new ArrayList<>();
        setup.add(brand.getName());
        addDetail(setup, "About", brand.getDescription());
        addDetail(setup, "Audience", brand.getTargetAudience());
        addDetail(setup, "Topics", String.join(", ", brand.getNiches()));
        addDetail(setup, "Goals", String.join(", ", brand.getGoals()));
        addDetail(setup, "Challenges", String.join(", ", brand.getChallenges()));
        sources.add(new ContextSource(brandId, "brand", "Your brand setup", clipped(String.join("\n", setup), 1800)));
        return List.copyOf(sources);
    }

    private static void addDetail(List<String> setup, String label, String detail) {
        if (detail != null && !detail.isBlank()) setup.add(label + ": " + clipped(detail, 300));
    }

    static String titleOr(String title, String fallback) {
        return title == null || title.isBlank() ? fallback : clipped(title, 200);
    }

    static String clipped(String text, int length) {
        String stripped = text.strip();
        if (stripped.length() <= length) return stripped;
        int end = length - 1;
        if (Character.isHighSurrogate(stripped.charAt(end - 1))) end--;
        return stripped.substring(0, end).stripTrailing() + "…";
    }

    public record ContextSource(UUID id, String kind, String title, String text) {}
}
