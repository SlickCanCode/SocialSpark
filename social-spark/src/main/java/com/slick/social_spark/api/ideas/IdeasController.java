package com.slick.social_spark.api.ideas;

import com.slick.social_spark.api.ideas.IdeaDtos.GenerateRequest;
import com.slick.social_spark.api.ideas.IdeaDtos.Idea;
import com.slick.social_spark.api.ideas.IdeaDtos.SaveRequest;
import com.slick.social_spark.service.IdeaGenerationService;
import com.slick.social_spark.service.IdeaLibraryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/brand/ideas")
public class IdeasController {
    private final IdeaGenerationService generation;
    private final IdeaLibraryService library;

    public IdeasController(IdeaGenerationService generation, IdeaLibraryService library) {
        this.generation = generation;
        this.library = library;
    }

    @GetMapping("/library")
    public List<Idea> list(@AuthenticationPrincipal Jwt jwt) {
        return library.list(UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/generate")
    public List<Idea> generate(@AuthenticationPrincipal Jwt jwt, @RequestBody GenerateRequest request) {
        return generation.generate(UUID.fromString(jwt.getSubject()), request);
    }

    @PostMapping("/save")
    public Idea save(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SaveRequest request) {
        return library.save(UUID.fromString(jwt.getSubject()), request.id());
    }
}
