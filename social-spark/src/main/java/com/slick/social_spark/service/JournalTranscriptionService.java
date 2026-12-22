package com.slick.social_spark.service;

import com.slick.social_spark.exception.ApplicationException;
import com.slick.social_spark.exception.BrandNotFoundException;
import com.slick.social_spark.repository.BrandRepository;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class JournalTranscriptionService {
    private static final int MAX_AUDIO_BYTES = 8 * 1024 * 1024;
    private static final int REQUESTS_PER_MINUTE = 6;
    private static final long WINDOW_NANOS = Duration.ofMinutes(1).toNanos();

    private final BrandRepository brands;
    private final RestClient groq;
    private final String apiKey;
    private final ConcurrentMap<UUID, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public JournalTranscriptionService(BrandRepository brands, RestClient.Builder builder,
            @Value("${socialspark.groq.api-key}") String apiKey) {
        this(brands, createClient(builder), apiKey);
    }

    JournalTranscriptionService(BrandRepository brands, RestClient groq, String apiKey) {
        this.brands = brands;
        this.groq = groq;
        this.apiKey = apiKey;
    }

    private static RestClient createClient(RestClient.Builder builder) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(30));
        return builder.clone().baseUrl("https://api.groq.com/openai/v1").requestFactory(factory).build();
    }

    public String transcribe(UUID brandId, MultipartFile audio) {
        if (apiKey.isBlank()) {
            throw failure(HttpStatus.SERVICE_UNAVAILABLE, "TRANSCRIPTION_UNAVAILABLE", "Voice transcription is not configured.");
        }
        if (!brands.existsById(brandId)) throw new BrandNotFoundException(brandId);
        if (audio.isEmpty()) {
            throw failure(HttpStatus.BAD_REQUEST, "EMPTY_AUDIO", "Record a voice note before transcribing.");
        }
        if (audio.getSize() > MAX_AUDIO_BYTES) {
            throw failure(HttpStatus.PAYLOAD_TOO_LARGE, "AUDIO_TOO_LARGE", "This recording exceeds 8 MB. Try a shorter clip.");
        }
        String mime = audio.getContentType() == null ? "" : audio.getContentType().split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        byte[] bytes;
        try {
            bytes = audio.getBytes();
        } catch (IOException exception) {
            throw failure(HttpStatus.BAD_REQUEST, "INVALID_AUDIO", "This recording could not be read. Try recording again.");
        }
        String filename = recordingFilename(mime, bytes);
        takeRequestSlot(brandId);

        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() { return filename; }
        });
        form.add("model", "whisper-large-v3");
        form.add("response_format", "json");

        Transcription response;
        try {
            response = groq.post().uri("/audio/transcriptions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(Transcription.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 429) {
                throw failure(HttpStatus.TOO_MANY_REQUESTS, "TRANSCRIPTION_LIMIT", "Voice transcription is busy. Try again in a moment.");
            }
            if (exception.getStatusCode().value() == 400 || exception.getStatusCode().value() == 422) {
                throw failure(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_AUDIO", "This recording could not be transcribed. Try a new recording.");
            }
            throw failure(HttpStatus.BAD_GATEWAY, "TRANSCRIPTION_FAILED", "Voice transcription failed. Try again.");
        } catch (ResourceAccessException exception) {
            throw failure(HttpStatus.SERVICE_UNAVAILABLE, "TRANSCRIPTION_UNAVAILABLE", "Could not reach voice transcription. Try again.");
        } catch (RestClientException exception) {
            throw failure(HttpStatus.BAD_GATEWAY, "TRANSCRIPTION_FAILED", "Voice transcription failed. Try again.");
        }
        if (response == null || response.text() == null || response.text().isBlank()) {
            throw failure(HttpStatus.UNPROCESSABLE_ENTITY, "NO_SPEECH", "No words were detected. Try recording again.");
        }
        return response.text().strip();
    }

    private static String recordingFilename(String mime, byte[] bytes) {
        if ("audio/webm".equals(mime) && bytes.length >= 4 && bytes[0] == 0x1a
                && bytes[1] == 0x45 && bytes[2] == (byte) 0xdf && bytes[3] == (byte) 0xa3) {
            return "journal.webm";
        }
        if ("audio/mp4".equals(mime) && bytes.length >= 8 && bytes[4] == 'f'
                && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p') {
            return "journal.m4a";
        }
        throw failure(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_AUDIO_FORMAT", "This recording format is unsupported. Try another browser or type your entry.");
    }

    private void takeRequestSlot(UUID brandId) {
        long now = System.nanoTime();
        windows.compute(brandId, (id, window) -> {
            if (window == null || now - window.startedAt() >= WINDOW_NANOS) return new Window(now, 1);
            if (window.requests() >= REQUESTS_PER_MINUTE) {
                throw failure(HttpStatus.TOO_MANY_REQUESTS, "TRANSCRIPTION_LIMIT", "Too many recent recordings. Try again in a minute.");
            }
            return new Window(window.startedAt(), window.requests() + 1);
        });
    }

    @Scheduled(fixedDelay = 60_000)
    void removeExpiredWindows() {
        long now = System.nanoTime();
        windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt() >= WINDOW_NANOS);
    }

    private static ApplicationException failure(HttpStatus status, String code, String message) {
        return new ApplicationException(status, code, message);
    }

    private record Transcription(String text) {}
    private record Window(long startedAt, int requests) {}
}
