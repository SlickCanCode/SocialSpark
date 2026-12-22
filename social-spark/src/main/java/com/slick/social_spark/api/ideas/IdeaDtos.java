package com.slick.social_spark.api.ideas;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public final class IdeaDtos {
    private IdeaDtos() {}

    public record GenerateRequest(int count, UUID afterId) {}
    public record SaveRequest(@NotNull UUID id) {}
    public record Idea(UUID id, String title, String angle, List<Source> sources) {}
    public record Source(UUID id, String kind, String title, String excerpt) {}
}
