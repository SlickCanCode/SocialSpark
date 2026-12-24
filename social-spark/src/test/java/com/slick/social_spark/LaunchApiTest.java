package com.slick.social_spark;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "socialspark.groq.api-key=", "GOOGLE_CLIENT_ID=", "GOOGLE_CLIENT_SECRET="
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class LaunchApiTest {
    private static final String AUTH = "/api/v1/auth";
    private static final String BRAND = "/api/v1/brand";
    private static final String DASHBOARD = "/api/v1/dashboard";
    private static final String PASSWORD = "test-password-only-123";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @Test
    void emailSessionRotatesRevokesAndSignsOut() throws Exception {
        mvc.perform(get(DASHBOARD)).andExpect(status().isUnauthorized());
        mvc.perform(get(AUTH + "/providers")).andExpect(status().isOk())
                .andExpect(jsonPath("$.google").value(false));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("GOOGLE_SIGN_IN_UNAVAILABLE"));
        mvc.perform(post(AUTH + "/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"test@example.com","password":"test-password-only-123"}
                        """))
                .andExpect(status().isForbidden());

        String email = newEmail();
        BrowserCsrf csrf = csrf();
        MvcResult signup = register(email, csrf);
        mvc.perform(get(AUTH + "/me").cookie(cookie(signup, "SS_JWT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        MvcResult login = mvc.perform(withCsrf(post(AUTH + "/login"), csrf)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn();
        Cookie oldRefresh = cookie(login, "SS_REFRESH");
        Cookie staleAccess = new Cookie("SS_JWT", "expired-or-invalid-test-cookie");
        MvcResult refreshed = mvc.perform(withCsrf(post(AUTH + "/refresh"), csrf, oldRefresh, staleAccess))
                .andExpect(status().isOk()).andReturn();
        Cookie rotated = cookie(refreshed, "SS_REFRESH");
        assertThat(rotated.getValue()).isNotEqualTo(oldRefresh.getValue());
        mvc.perform(withCsrf(post(AUTH + "/refresh"), csrf, oldRefresh))
                .andExpect(status().isUnauthorized());
        mvc.perform(withCsrf(post(AUTH + "/refresh"), csrf, rotated))
                .andExpect(status().isUnauthorized());

        MvcResult logout = mvc.perform(withCsrf(post(AUTH + "/logout"), csrf, cookie(signup, "SS_REFRESH")))
                .andExpect(status().isNoContent()).andReturn();
        assertThat(cookie(logout, "SS_JWT").getMaxAge()).isZero();
        assertThat(cookie(logout, "SS_REFRESH").getMaxAge()).isZero();
        mvc.perform(withCsrf(post(AUTH + "/refresh"), csrf, cookie(signup, "SS_REFRESH")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onboardingReplacementsAndDashboardRemainScopedToTheSignedInBrand() throws Exception {
        BrowserCsrf csrf = csrf();
        Cookie first = cookie(register(newEmail(), csrf), "SS_JWT");
        Cookie second = cookie(register(newEmail(), csrf), "SS_JWT");
        mvc.perform(withCsrf(put(BRAND + "/strategy"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contentTypes":[{"name":"Education","pillars":["Tips"]}]}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pillars[0].name").value("Tips"));
        mvc.perform(withCsrf(put(BRAND + "/channels"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"channels":[{"platform":"OTHER","handle":"Substack"},{"platform":"OTHER","handle":"Snapchat"}]}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(withCsrf(put(BRAND + "/channels"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"channels":[{"platform":"OTHER","handle":"Substack"},{"handle":"invalid"}]}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(get(BRAND + "/channels").cookie(first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(withCsrf(put(BRAND + "/channels"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"channels":[{"platform":"OTHER","handle":"Substack"}]}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(withCsrf(put(BRAND + "/strategy"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contentTypes":[]}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pillars.length()").value(0));

        mvc.perform(withCsrf(post(BRAND + "/ideas"), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Launch idea","body":"Only this brand can see it"}
                        """))
                .andExpect(status().isCreated());
        MvcResult snapshot = mvc.perform(get(DASHBOARD).cookie(first).param("timeZone", "Africa/Lagos"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hello.newIdeas").value(1))
                .andExpect(jsonPath("$.hello.lastJournalDays").value(org.hamcrest.Matchers.nullValue()))
                .andReturn();
        mvc.perform(get(DASHBOARD).cookie(first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hello.newIdeas").value(1));
        String cutoff = json.readTree(snapshot.getResponse().getContentAsByteArray()).get("viewedThrough").asString();
        mvc.perform(withCsrf(post(DASHBOARD + "/seen"), csrf, first).param("viewedThrough", cutoff))
                .andExpect(status().isNoContent());
        mvc.perform(get(DASHBOARD).cookie(first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hello.newIdeas").value(0));
        mvc.perform(get(DASHBOARD).cookie(second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totals.ideas").value(0))
                .andExpect(jsonPath("$.ideas.length()").value(0));
    }

    @Test
    void journalPersistsEditedVoiceTextAndKeepsEntriesPrivate() throws Exception {
        BrowserCsrf csrf = csrf();
        Cookie first = cookie(register(newEmail(), csrf), "SS_JWT");
        Cookie second = cookie(register(newEmail(), csrf), "SS_JWT");
        String path = BRAND + "/journal-entries";

        mvc.perform(withCsrf(post(path), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"occurredAt":"2026-01-01T10:00:00Z","body":"A typed entry"}
                        """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.source").value("TEXT"));
        MvcResult voice = mvc.perform(withCsrf(post(path), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"occurredAt":"2026-01-02T10:00:00Z","body":"Transcript reviewed before save","source":"VOICE"}
                        """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.source").value("VOICE")).andReturn();
        String id = json.readTree(voice.getResponse().getContentAsByteArray()).get("id").asString();
        mvc.perform(withCsrf(put(path + "/" + id), csrf, first).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"occurredAt":"2026-01-02T10:00:00Z","body":"Corrected transcript"}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.source").value("VOICE"));
        mvc.perform(get(path).cookie(first)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("Corrected transcript"))
                .andExpect(jsonPath("$[1].source").value("TEXT"));
        mvc.perform(get(path).cookie(second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        var audio = new MockMultipartFile("audio", "journal.webm", "audio/webm",
                new byte[]{0x1a, 0x45, (byte) 0xdf, (byte) 0xa3});
        mvc.perform(withCsrf(multipart(path + "/transcribe").file(audio), csrf))
                .andExpect(status().isUnauthorized());
        mvc.perform(withCsrf(multipart(path + "/transcribe").file(audio), csrf, first))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(get(path).cookie(first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    private BrowserCsrf csrf() throws Exception {
        MvcResult result = mvc.perform(get(AUTH + "/csrf")).andExpect(status().isOk()).andReturn();
        var payload = json.readTree(result.getResponse().getContentAsByteArray());
        return new BrowserCsrf(cookie(result, "XSRF-TOKEN"), payload.get("headerName").asString(),
                payload.get("token").asString());
    }

    private MvcResult register(String email, BrowserCsrf csrf) throws Exception {
        return mvc.perform(withCsrf(post(AUTH + "/register"), csrf).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Launch check","email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD)))
                .andExpect(status().isCreated()).andReturn();
    }

    private static <T extends AbstractMockHttpServletRequestBuilder<T>> T withCsrf(
            T request, BrowserCsrf csrf, Cookie... cookies) {
        request.cookie(csrf.cookie()).header(csrf.header(), csrf.token());
        if (cookies.length > 0) request.cookie(cookies);
        return request;
    }

    private static Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as(name + " response cookie").isNotNull();
        return cookie;
    }

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private record BrowserCsrf(Cookie cookie, String header, String token) {}
}
