package com.slick.social_spark.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import com.slick.social_spark.exception.ApplicationException;
import com.slick.social_spark.repository.BrandRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class JournalTranscriptionServiceTest {
    private final UUID brandId = UUID.randomUUID();
    private final BrandRepository brands = mock(BrandRepository.class);
    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://groq.example");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final JournalTranscriptionService service = new JournalTranscriptionService(brands, builder.build(), "test-key");
    private final MockMultipartFile audio = new MockMultipartFile("audio", "original.webm", "audio/webm;codecs=opus",
            new byte[]{0x1a, 0x45, (byte) 0xdf, (byte) 0xa3, 0x00});

    @Test
    void sendsBrowserAudioToTheTranscriptionModelAndReturnsItsText() {
        when(brands.existsById(brandId)).thenReturn(true);
        server.expect(requestTo("https://groq.example/audio/transcriptions"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().string(containsString("filename=\"journal.webm\"")))
                .andExpect(content().string(containsString("whisper-large-v3")))
                .andRespond(withSuccess("{\"text\":\"My original wording.\"}", MediaType.APPLICATION_JSON));

        assertThat(service.transcribe(brandId, audio)).isEqualTo("My original wording.");
        server.verify();
    }

    @Test
    void rejectsUnsupportedAudioAndReportsProviderLimits() {
        when(brands.existsById(brandId)).thenReturn(true);
        var invalid = new MockMultipartFile("audio", "wrong.webm", "audio/webm", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> service.transcribe(brandId, invalid))
                .isInstanceOfSatisfying(ApplicationException.class, error ->
                        assertThat(error.getCode()).isEqualTo("INVALID_AUDIO_FORMAT"));

        server.expect(requestTo("https://groq.example/audio/transcriptions")).andRespond(withTooManyRequests());
        assertThatThrownBy(() -> service.transcribe(brandId, audio))
                .isInstanceOfSatisfying(ApplicationException.class, error ->
                        assertThat(error.getCode()).isEqualTo("TRANSCRIPTION_LIMIT"));
        server.verify();
    }
}
