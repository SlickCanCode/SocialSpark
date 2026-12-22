package com.slick.social_spark.ai;

import com.slick.social_spark.exception.ApplicationException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Component
public class OpenAiCompatibleChatProvider implements ChatModelProvider {
    private final RestClient client;

    public OpenAiCompatibleChatProvider(RestClient.Builder builder) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(35));
        this.client = builder.clone().requestFactory(factory).build();
    }

    @Override
    public String id() {
        return "openai-compatible";
    }

    @Override
    public String complete(ModelRoute route, String systemPrompt, String userPrompt) {
        URI baseUrl = route.baseUrl();
        if (route.apiKey().isBlank() || baseUrl.getHost() == null
                || baseUrl.getQuery() != null || baseUrl.getFragment() != null || baseUrl.getUserInfo() != null
                || !("https".equals(baseUrl.getScheme()) || isLocalHttp(baseUrl))) {
            throw unavailable();
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", route.model());
        request.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)));
        request.put("max_completion_tokens", route.maxOutputTokens());
        if (route.jsonMode()) request.put("response_format", Map.of("type", "json_object"));

        try {
            JsonNode response = client.post().uri(URI.create(baseUrl + "/chat/completions"))
                    .headers(headers -> headers.setBearerAuth(route.apiKey()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request).retrieve().body(JsonNode.class);
            if (response != null) {
                JsonNode choice = response.path("choices").path(0);
                JsonNode content = choice.path("message").path("content");
                if (content.isString() && !content.asText().isBlank() && !"length".equals(choice.path("finish_reason").asText())) {
                    return content.asText();
                }
            }
            throw invalidResponse();
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            if (status == 429) {
                throw new ApplicationException(HttpStatus.TOO_MANY_REQUESTS, "IDEAS_PROVIDER_LIMIT",
                        "Idea generation is busy. Try again in a moment.");
            }
            if (status == 401 || status == 403 || status >= 500) throw unavailable();
            throw invalidResponse();
        } catch (ResourceAccessException exception) {
            throw unavailable();
        } catch (RestClientException exception) {
            throw invalidResponse();
        }
    }

    private static boolean isLocalHttp(URI uri) {
        return "http".equals(uri.getScheme()) && List.of("localhost", "127.0.0.1", "[::1]").contains(uri.getHost());
    }

    private static ApplicationException unavailable() {
        return new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, "IDEAS_UNAVAILABLE",
                "Idea generation is unavailable. Try again later.");
    }

    private static ApplicationException invalidResponse() {
        return new ApplicationException(HttpStatus.BAD_GATEWAY, "IDEAS_PROVIDER_FAILED",
                "Ideas couldn’t be generated. Try again.");
    }
}
