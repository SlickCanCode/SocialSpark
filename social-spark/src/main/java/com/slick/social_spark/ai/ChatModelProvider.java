package com.slick.social_spark.ai;

/** Adapter for a chat provider. Feature code depends on the router rather than provider APIs. */
public interface ChatModelProvider {
    String id();

    String complete(ModelRoute route, String systemPrompt, String userPrompt);
}
