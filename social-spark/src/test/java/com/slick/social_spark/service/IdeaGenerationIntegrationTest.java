package com.slick.social_spark.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.slick.social_spark.api.ideas.IdeaDtos.GenerateRequest;
import com.slick.social_spark.api.ideas.IdeaDtos.Source;
import com.slick.social_spark.exception.ApplicationException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("dev")
class IdeaGenerationIntegrationTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final AtomicReference<String> RESPONSE = new AtomicReference<>();
    private static final AtomicReference<JsonNode> REQUEST = new AtomicReference<>();
    private static final AtomicReference<String> AUTH = new AtomicReference<>();
    private static HttpServer provider;

    @Autowired private IdeaGenerationService generation;
    @Autowired private IdeaLibraryService library;
    @Autowired private IdeaContextService context;
    @Autowired private BrandRepository brands;
    @Autowired private JournalEntryRepository journals;
    @Autowired private ConversationRepository conversations;
    @Autowired private ConversationMessageRepository messages;

    @DynamicPropertySource
    static void setRoute(DynamicPropertyRegistry properties) throws IOException {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        provider.createContext("/test/v1/chat/completions", exchange -> {
            try (exchange) {
                REQUEST.set(JSON.readTree(exchange.getRequestBody()));
                AUTH.set(exchange.getRequestHeaders().getFirst("Authorization"));
                byte[] payload = JSON.writeValueAsBytes(Map.of("choices", List.of(
                        Map.of("message", Map.of("content", RESPONSE.get()), "finish_reason", "stop"))));
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, payload.length);
                exchange.getResponseBody().write(payload);
            }
        });
        provider.start();
        properties.add("socialspark.ai.ideas.provider", () -> "openai-compatible");
        properties.add("socialspark.ai.ideas.base-url", () -> "http://127.0.0.1:" + provider.getAddress().getPort() + "/test/v1");
        properties.add("socialspark.ai.ideas.model", () -> "test-gateway/model");
        properties.add("socialspark.ai.ideas.api-key", () -> "test-key");
    }

    @AfterAll
    static void stopProvider() {
        if (provider != null) provider.stop(0);
    }

    @Test
    void usesBrandSetupWhenEmptyAndRejectsUnknownAttribution() {
        Brand brand = brand("Teaching freelancers");
        RESPONSE.set("""
                {"ideas":[{"title":"A first-client checklist","angle":"Identify one step a freelancer can take before a kickoff.","sourceKeys":["s1"]}]}
                """);

        var idea = generation.generate(brand.getId(), new GenerateRequest(1, null)).getFirst();
        assertThat(idea.sources()).extracting(Source::kind).containsExactly("brand");
        assertThat(idea.sources().getFirst().excerpt()).contains("About: Teaching freelancers");
        assertThat(REQUEST.get().path("model").asString()).isEqualTo("test-gateway/model");
        assertThat(REQUEST.get().path("response_format").path("type").asString()).isEqualTo("json_object");
        assertThat(AUTH).hasValue("Bearer test-key");

        RESPONSE.set("""
                {"ideas":[{"title":"Another angle","angle":"A different lesson.","sourceKeys":["unknown-source"]}]}
                """);
        assertThatThrownBy(() -> generation.generate(brand.getId(), new GenerateRequest(1, idea.id())))
                .isInstanceOfSatisfying(ApplicationException.class, error ->
                        assertThat(error.getCode()).isEqualTo("INVALID_IDEA_RESPONSE"));
        var prompt = JSON.readTree(REQUEST.get().path("messages").path(1).path("content").asString());
        assertThat(prompt.path("recentIdeaToAvoid").asString()).isEqualTo(idea.title());
    }

    @Test
    void savesGroundedBatchWithDurableSourcesAndOnlyWithinOwningBrand() {
        Brand brand = brand("Practical lessons for designers");
        Brand outsider = brand("private unrelated creator");
        var journal = journals.saveAndFlush(new JournalEntry(brand, Instant.now(), "Project handoff", "I labeled versions after a handoff."));
        journals.saveAndFlush(new JournalEntry(outsider, Instant.now(), "Private journal", "Separate workspace"));
        addConversation(brand, "Handoff brainstorm", "Show the smallest change that saves a review.");
        addConversation(outsider, "Private conversation", "Do not include this.");
        RESPONSE.set("""
                {"ideas":[
                  {"title":"One label saved a review","angle":"Show how a version label reduced uncertainty.","sourceKeys":["s1","s2"]},
                  {"title":"Make feedback actionable","angle":"Explain how to ask for one decision when sharing a draft.","sourceKeys":["s2"]},
                  {"title":"Handoff details that matter","angle":"Name one thing to include in the handoff note.","sourceKeys":["s1"]}
                ]}
                """);

        var batch = generation.generate(brand.getId(), new GenerateRequest(3, null));
        var prompt = JSON.readTree(REQUEST.get().path("messages").path(1).path("content").asString());
        assertThat(prompt.path("sources").size()).isEqualTo(3);
        assertThat(prompt.toString()).contains("Show the smallest change").doesNotContain("Private journal", "Private conversation", "internal note");
        assertThat(batch).hasSize(3);
        assertThat(library.list(brand.getId())).isEmpty();
        assertThatThrownBy(() -> library.save(outsider.getId(), batch.getFirst().id()))
                .isInstanceOfSatisfying(ApplicationException.class, error ->
                        assertThat(error.getCode()).isEqualTo("IDEA_SUGGESTION_EXPIRED"));

        var saved = library.save(brand.getId(), batch.getFirst().id());
        assertThat(saved.sources()).extracting(Source::kind).containsExactly("journal", "brainstorm");
        assertThat(library.save(brand.getId(), batch.getFirst().id())).isEqualTo(saved);
        journal.setBody("Later edit");
        journals.saveAndFlush(journal);
        assertThat(library.list(brand.getId())).containsExactly(saved);
        assertThat(library.list(outsider.getId())).isEmpty();
    }

    @Test
    void usesEitherActivityTypeAndExpandsContextForBatches() {
        Brand journalOnly = brand("Journal creator");
        for (int i = 0; i < 9; i++) {
            journals.save(new JournalEntry(journalOnly, Instant.now().minusSeconds(i), "Journal " + i, "A concrete note"));
        }
        assertThat(context.load(journalOnly.getId(), 1)).hasSize(5).noneMatch(source -> source.kind().equals("brainstorm"));
        assertThat(context.load(journalOnly.getId(), 3)).hasSize(9);

        Brand conversationOnly = brand("Brainstorm creator");
        for (int i = 0; i < 5; i++) addConversation(conversationOnly, "Discussion " + i, "My first idea");
        assertThat(context.load(conversationOnly.getId(), 1)).hasSize(3).noneMatch(source -> source.kind().equals("journal"));
        assertThat(context.load(conversationOnly.getId(), 3)).hasSize(5);
    }

    private void addConversation(Brand brand, String title, String text) {
        Conversation conversation = conversations.saveAndFlush(new Conversation(brand, title));
        messages.saveAll(List.of(
                new ConversationMessage(conversation, 0, MessageRole.USER, text),
                new ConversationMessage(conversation, 1, MessageRole.SYSTEM, "internal note")));
    }

    private Brand brand(String description) {
        Brand brand = new Brand("Demo Creator", description);
        brand.setEmail(UUID.randomUUID() + "@example.test");
        return brands.saveAndFlush(brand);
    }
}
