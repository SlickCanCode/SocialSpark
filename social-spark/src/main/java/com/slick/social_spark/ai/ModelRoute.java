package com.slick.social_spark.ai;

import java.net.URI;

public record ModelRoute(URI baseUrl, String model, String apiKey, boolean jsonMode, int maxOutputTokens) {
    @Override
    public String toString() {
        return "ModelRoute[model=" + model + "]";
    }
}
