package com.slick.social_spark.ai;

import com.slick.social_spark.exception.ApplicationException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ModelRouter {
    private static final String GROQ_URL = "https://api.groq.com/openai/v1";

    private final Map<String, ChatModelProvider> providers;
    private final String ideasProvider;
    private final ModelRoute ideasRoute;

    public ModelRouter(List<ChatModelProvider> providers,
            @Value("${socialspark.ai.ideas.provider}") String ideasProvider,
            @Value("${socialspark.ai.ideas.base-url}") String baseUrl,
            @Value("${socialspark.ai.ideas.model}") String model,
            @Value("${socialspark.ai.ideas.api-key}") String apiKey,
            @Value("${socialspark.ai.ideas.json-mode}") boolean jsonMode,
            @Value("${socialspark.groq.api-key}") String groqKey) {
        this.providers = providers.stream().collect(Collectors.toUnmodifiableMap(ChatModelProvider::id, Function.identity()));
        this.ideasProvider = ideasProvider.strip();
        String endpoint = baseUrl.strip().replaceFirst("/+$", "");
        String key = apiKey.isBlank() && GROQ_URL.equals(endpoint) && "openai-compatible".equals(this.ideasProvider)
                ? groqKey : apiKey;
        this.ideasRoute = new ModelRoute(URI.create(endpoint), model.strip(), key.strip(), jsonMode, 4096);
    }

    public String generateIdeas(String systemPrompt, String userPrompt) {
        ChatModelProvider provider = providers.get(ideasProvider);
        if (provider == null || ideasRoute.model().isBlank()) {
            throw new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, "IDEAS_UNAVAILABLE",
                    "Idea generation is unavailable. Try again later.");
        }
        return provider.complete(ideasRoute, systemPrompt, userPrompt);
    }
}
