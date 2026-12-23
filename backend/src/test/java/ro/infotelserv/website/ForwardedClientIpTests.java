package ro.infotelserv.website;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import ro.infotelserv.website.quote.QuoteMailer;
import ro.infotelserv.website.quote.QuoteRequestRepository;
import ro.infotelserv.website.quote.QuoteRateLimiter;
import ro.infotelserv.website.quote.IpHasher;
import ro.infotelserv.website.quote.TurnstileClient;

/**
 * Runs the real embedded Tomcat, because MockMvc skips its RemoteIpValve: these tests prove what
 * client IP the rate limiter, Turnstile and the stored IP hash see behind a reverse proxy
 * ({@code server.forward-headers-strategy: native}).
 *
 * <p>The test client always connects from 127.0.0.1, which Tomcat trusts as a proxy by default
 * (private and loopback ranges, where Caddy sits in production). The nested class narrows the
 * trusted list so that 127.0.0.1 behaves like an untrusted visitor.
 */
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "management.server.port=0")
class ForwardedClientIpTests {

    private static final String PROXY_PEER = "127.0.0.1";
    private static final String VISITOR = "203.0.113.9";
    private static final String OTHER_VISITOR = "203.0.113.10";
    private static final String SPOOFED = "198.51.100.66";

    private static final String BODY = """
        {"name":"John Doe","phone":"0745 000 000","email":"john.doe@example.com","city":"Zalău",
         "timeline":"ASAP","consent":true,"turnstileToken":"token"}""";

    @LocalServerPort
    private int port;

    @Autowired
    private QuoteRequestRepository quoteRequestRepository;

    @Autowired
    private QuoteRateLimiter quoteRateLimiter;

    @Autowired
    private IpHasher ipHasher;

    @MockitoBean
    private TurnstileClient turnstileClient;

    @MockitoBean
    private QuoteMailer quoteMailer;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() {
        quoteRequestRepository.deleteAll();
        quoteRateLimiter.reset();
        when(turnstileClient.verify(anyString(), anyString())).thenReturn(true);
    }

    int post(String xForwardedFor) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://" + PROXY_PEER + ":" + port + "/api/quote"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(BODY));
        if (xForwardedFor != null) {
            request.header("X-Forwarded-For", xForwardedFor);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    void assertBackendSaw(String clientIp) {
        verify(turnstileClient).verify("token", clientIp);
        assertThat(quoteRequestRepository.findAll()).singleElement()
            .satisfies(message -> assertThat(message.getIpHash()).isEqualTo(ipHasher.hash(clientIp)));
    }

    @Test
    void proxyForwardsTheVisitorsIp() throws Exception {
        assertThat(post(VISITOR)).isEqualTo(202);

        assertBackendSaw(VISITOR);
    }

    @Test
    void addressSpoofedByTheVisitorIsIgnored() throws Exception {
        // The visitor sends its own X-Forwarded-For; the proxy appends the real address after it.
        // Tomcat reads from the right and stops at the first untrusted address: the real visitor.
        assertThat(post(SPOOFED + ", " + VISITOR)).isEqualTo(202);

        assertBackendSaw(VISITOR);
    }

    @Test
    void eachVisitorBehindTheProxyGetsTheirOwnRateLimit() throws Exception {
        // Without the forwarded IP every visitor would share the proxy's single bucket.
        for (int i = 0; i < 5; i++) {
            assertThat(post(VISITOR)).isEqualTo(202);
        }
        assertThat(post(VISITOR)).isEqualTo(429);
        assertThat(post(OTHER_VISITOR)).isEqualTo(202);
    }

    @Test
    void directConnectionWithoutHeaderUsesThePeerAddress() throws Exception {
        assertThat(post(null)).isEqualTo(202);

        assertBackendSaw(PROXY_PEER);
    }

    @Nested
    @TestPropertySource(properties = "server.tomcat.remoteip.internal-proxies=192.0.2.1/32")
    class WhenTheConnectionIsNotFromATrustedProxy {

        @Test
        void forwardedHeaderIsIgnored() throws Exception {
            // A visitor reaching the backend directly cannot choose its own IP.
            assertThat(post(VISITOR)).isEqualTo(202);

            assertBackendSaw(PROXY_PEER);
        }
    }
}
