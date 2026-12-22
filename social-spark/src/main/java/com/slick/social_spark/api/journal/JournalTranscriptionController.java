package com.slick.social_spark.api.journal;

import com.slick.social_spark.service.JournalTranscriptionService;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class JournalTranscriptionController {
    private final JournalTranscriptionService transcription;

    public JournalTranscriptionController(JournalTranscriptionService transcription) {
        this.transcription = transcription;
    }

    @PostMapping(path = "/api/v1/brand/journal-entries/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Transcript transcribe(@AuthenticationPrincipal Jwt jwt, @RequestPart("audio") MultipartFile audio) {
        return new Transcript(transcription.transcribe(UUID.fromString(jwt.getSubject()), audio));
    }

    public record Transcript(String text) {}
}
