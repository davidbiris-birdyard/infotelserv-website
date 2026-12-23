package ro.infotelserv.website.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import ro.infotelserv.website.IntegrationTest;
import tools.jackson.databind.ObjectMapper;

public class QuoteControllerTests extends IntegrationTest {
    private static final String DEFAULT_IP = "127.0.0.1";

    @Autowired
    private QuoteRequestRepository quoteRequestRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuoteRateLimiter quoteRateLimiter;

    @Autowired
    private IpHasher ipHasher;

    @BeforeEach
    public void reset() {
        quoteRequestRepository.deleteAll();
        when(turnstileClient.verify(anyString(), anyString())).thenReturn(true);
        quoteRateLimiter.reset();
    }

    @Test
    public void validRequest_isSavedAndNotified() {
        assertThat(post(validBody())).hasStatus(HttpStatus.ACCEPTED);

        QuoteRequest saved = onlySavedRequest();
        assertThat(saved.getServices()).containsExactly(ServiceType.AUTOMATIC_GATE, ServiceType.INTERCOM_ACCESS);
        assertThat(saved.getName()).isEqualTo("Ion Popescu");
        assertThat(saved.getPhone()).isEqualTo("0745 000 000");
        assertThat(saved.getEmail()).isEqualTo("ion.popescu@example.com");
        assertThat(saved.getCity()).isEqualTo("Șimleu Silvaniei");
        assertThat(saved.getCompany()).isEqualTo("Firma Exemplu");
        assertThat(saved.getTimeline()).isEqualTo(Timeline.ASAP);
        assertThat(saved.getMessage()).isEqualTo("Poartă culisantă de 4 m, curte în pantă");
        assertThat(saved.getIpHash()).isEqualTo(ipHasher.hash(DEFAULT_IP));

        verify(quoteMailer, timeout(5000)).send(any(QuoteRequest.class));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
            assertThat(onlySavedRequest().getNotifiedAt()).isNotNull());
    }

    @Test
    public void optionalFields_canBeLeftOut() {
        Map<String, Object> body = validBody();
        body.remove("services");
        body.remove("company");
        body.remove("message");

        assertThat(post(body)).hasStatus(HttpStatus.ACCEPTED);

        QuoteRequest saved = onlySavedRequest();
        assertThat(saved.getServices()).isEmpty();
        assertThat(saved.getCompany()).isNull();
        assertThat(saved.getMessage()).isNull();
    }

    @Test
    public void emptyServices_areAccepted() {
        assertThat(post(validBodyWith("services", List.of()))).hasStatus(HttpStatus.ACCEPTED);

        assertThat(onlySavedRequest().getServices()).isEmpty();
    }

    @Test
    public void everyService_canBeChosen() {
        assertThat(post(validBodyWith("services", ServiceType.values()))).hasStatus(HttpStatus.ACCEPTED);

        assertThat(onlySavedRequest().getServices()).containsExactly(ServiceType.values());
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "phone", "email", "city", "timeline", "consent", "turnstileToken"})
    public void missingRequiredField_isRejected(String field) {
        assertRejected(validBodyWith(field, null), field);
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "phone", "email", "city"})
    public void blankRequiredField_isRejected(String field) {
        assertRejected(validBodyWith(field, "   "), field);
    }

    @Test
    public void withoutConsent_nothingIsStored() {
        assertRejected(validBodyWith("consent", false), "consent");

        verify(turnstileClient, never()).verify(anyString(), anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0745191933", "0745 191 933", "+40 745 191 933", "(0260) 123.456", "0260/123-456"})
    public void usualPhoneFormats_areAccepted(String phone) {
        assertThat(post(validBodyWith("phone", phone))).hasStatus(HttpStatus.ACCEPTED);

        assertThat(onlySavedRequest().getPhone()).isEqualTo(phone);
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "sunați-mă", "0745 191 933 int. 4", "0745191933\nBcc: x", "000000000000000000000000000000000"})
    public void invalidPhone_isRejected(String phone) {
        assertRejected(validBodyWith("phone", phone), "phone");
    }

    @Test
    public void quotedEmail_isRejected() {
        assertRejected(validBodyWith("email", "\"ion popescu\"@example.com"), "email");
    }

    @Test
    public void tooLongMessage_isRejected() {
        assertRejected(validBodyWith("message", "x".repeat(5001)), "message");
    }

    @Test
    public void unknownService_isRejected() {
        assertThat(post(validBodyWith("services", List.of("SPACESHIP"))))
            .hasStatus(HttpStatus.BAD_REQUEST)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);

        assertThat(quoteRequestRepository.count()).isZero();
    }

    @Test
    public void filledHoneypot_isSilentlyDropped() {
        assertThat(post(validBodyWith("website", "http://example.com"))).hasStatus(HttpStatus.ACCEPTED);

        assertThat(quoteRequestRepository.count()).isZero();
        verify(quoteMailer, never()).send(any());
    }

    @Test
    public void tooLongHoneypot_isRejected() {
        assertRejected(validBodyWith("website", "x".repeat(256)), "website");
    }

    @Test
    public void oversizedBody_isRejectedBeforeParsing() {
        assertThat(post(validBodyWith("message", "x".repeat(20_000))))
            .hasStatus(HttpStatus.CONTENT_TOO_LARGE)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);

        verify(turnstileClient, never()).verify(anyString(), anyString());
        assertThat(quoteRequestRepository.count()).isZero();
    }

    @Test
    public void longestAllowedMessage_fitsTheBodyLimit() {
        // Romanian letters take two bytes each.
        assertThat(post(validBodyWith("message", "ș".repeat(5000)))).hasStatus(HttpStatus.ACCEPTED);
    }

    @Test
    public void wrongContentType_isRejected() {
        assertThat(mvc.post().uri("/api/quote").contentType(MediaType.TEXT_PLAIN).content(json(validBody())))
            .hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    public void rejectedTurnstileToken_isNotStored() {
        when(turnstileClient.verify(anyString(), anyString())).thenReturn(false);

        assertThat(post(validBody()))
            .hasStatus(HttpStatus.BAD_REQUEST)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);

        assertThat(quoteRequestRepository.count()).isZero();
    }

    @Test
    public void turnstileCall_runsOutsideTransaction() {
        AtomicReference<Boolean> transactionActiveDuringVerify = new AtomicReference<>();
        when(turnstileClient.verify(anyString(), anyString())).thenAnswer(invocation -> {
            transactionActiveDuringVerify.set(TransactionSynchronizationManager.isActualTransactionActive());
            return true;
        });

        assertThat(post(validBody())).hasStatus(HttpStatus.ACCEPTED);

        // No database connection is held while waiting for Cloudflare...
        assertThat(transactionActiveDuringVerify.get()).isFalse();
        // ...and the save still commits in a transaction: the notification listener only runs after commit.
        assertThat(quoteRequestRepository.count()).isEqualTo(1);
        verify(quoteMailer, timeout(5000)).send(any(QuoteRequest.class));
    }

    @Test
    public void sixthRequest_exceedsTheClientLimit() {
        useUpTheClientLimit();

        assertTooManyRequests(post(validBody()));
    }

    @Test
    public void spoofedForwardedHeader_doesNotResetTheClientLimit() {
        useUpTheClientLimit();

        assertThat(mvc.post().uri("/api/quote").contentType(MediaType.APPLICATION_JSON)
            .header("X-Forwarded-For", "203.0.113.9").content(json(validBody())))
            .hasStatus(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    public void siteWideLimit_isReachedAfterAHundredVerifiedRequests() {
        for (int n = 1; n <= 25; n++) {
            for (int i = 0; i < 4; i++) {
                assertThat(postFrom("10.0.0." + n, validBody())).hasStatus(HttpStatus.ACCEPTED);
            }
        }

        assertTooManyRequests(postFrom("10.0.0.99", validBody()));
        assertThat(quoteRequestRepository.count()).isEqualTo(100);
    }

    @Test
    public void abusiveIps_cannotBlockANewVisitor() {
        // 20 abusive IPs use up their own limits with requests that never pass Turnstile:
        // half send rejected tokens, half fill the honeypot.
        when(turnstileClient.verify(eq("bad-token"), anyString())).thenReturn(false);
        Map<String, Object> badToken = validBodyWith("turnstileToken", "bad-token");
        Map<String, Object> honeypot = validBodyWith("website", "http://example.com");
        for (int n = 1; n <= 20; n++) {
            String ip = "198.51.100." + n;
            boolean useHoneypot = n % 2 == 0;
            for (int i = 0; i < QuoteRateLimiter.PER_CLIENT_CAPACITY; i++) {
                assertThat(postFrom(ip, useHoneypot ? honeypot : badToken))
                    .hasStatus(useHoneypot ? HttpStatus.ACCEPTED : HttpStatus.BAD_REQUEST);
            }
            assertThat(postFrom(ip, badToken)).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
        }

        assertThat(postFrom("203.0.113.50", validBody())).hasStatus(HttpStatus.ACCEPTED);
        assertThat(quoteRequestRepository.count()).isEqualTo(1);
        // The visitor's own IP is what gets passed on to Turnstile.
        verify(turnstileClient).verify("good-token", "203.0.113.50");
    }

    @Test
    public void failedEmail_keepsTheRequestForARetry() {
        doThrow(new MailDeliveryException("rejected", null)).when(quoteMailer).send(any());

        assertThat(post(validBody())).hasStatus(HttpStatus.ACCEPTED);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(onlySavedRequest().getNotifyAttempts()).isEqualTo(1);
            assertThat(onlySavedRequest().getNotifiedAt()).isNull();
        });
    }

    private static Map<String, Object> validBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("services", List.of("INTERCOM_ACCESS", "AUTOMATIC_GATE"));
        body.put("name", "Ion Popescu");
        body.put("phone", "0745 000 000");
        body.put("email", "ion.popescu@example.com");
        body.put("city", "Șimleu Silvaniei");
        body.put("company", "Firma Exemplu");
        body.put("timeline", "ASAP");
        body.put("message", "Poartă culisantă de 4 m, curte în pantă");
        body.put("consent", true);
        body.put("turnstileToken", "good-token");
        return body;
    }

    private static Map<String, Object> validBodyWith(String field, Object value) {
        Map<String, Object> body = validBody();
        body.put(field, value);
        return body;
    }

    private MvcTestResult post(Map<String, Object> body) {
        return postFrom(DEFAULT_IP, body);
    }

    private MvcTestResult postFrom(String ip, Map<String, Object> body) {
        return mvc.post()
            .uri("/api/quote")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(body))
            .with(request -> { request.setRemoteAddr(ip); return request; })
            .exchange();
    }

    private void useUpTheClientLimit() {
        for (int i = 0; i < QuoteRateLimiter.PER_CLIENT_CAPACITY; i++) {
            assertThat(post(validBody())).hasStatus(HttpStatus.ACCEPTED);
        }
    }

    private void assertRejected(Map<String, Object> body, String field) {
        assertThat(post(body))
            .hasStatus(HttpStatus.BAD_REQUEST)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson()
            .extractingPath("$.errors[*].field")
            .asArray()
            .contains(field);

        assertThat(quoteRequestRepository.count()).isZero();
    }

    private static void assertTooManyRequests(MvcTestResult result) {
        assertThat(result)
            .hasStatus(HttpStatus.TOO_MANY_REQUESTS)
            .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
            .headers()
            .containsHeader("Retry-After");
    }

    private QuoteRequest onlySavedRequest() {
        List<QuoteRequest> saved = quoteRequestRepository.findAll();
        assertThat(saved).hasSize(1);
        return saved.getFirst();
    }

    private String json(Map<String, Object> body) {
        return objectMapper.writeValueAsString(body);
    }
}
