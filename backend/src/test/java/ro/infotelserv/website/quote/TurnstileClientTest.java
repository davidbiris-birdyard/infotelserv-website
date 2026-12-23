package ro.infotelserv.website.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
class TurnstileClientTest {

    private static final String SITEVERIFY = "https://challenges.cloudflare.com/turnstile/v0/siteverify";
    private static final String TOKEN = "token-that-must-never-be-logged";
    private static final String CLIENT_IP = "203.0.113.7";

    private MockRestServiceServer server;
    private TurnstileClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TurnstileClient(builder, new TurnstileProperties("real-secret", false));
    }

    @Test
    void sendsSecretTokenAndClientIp() {
        server.expect(requestTo(SITEVERIFY))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.secret").value("real-secret"))
            .andExpect(jsonPath("$.response").value(TOKEN))
            .andExpect(jsonPath("$.remoteip").value(CLIENT_IP))
            .andRespond(withSuccess("{\"success\":true,\"error-codes\":[]}", MediaType.APPLICATION_JSON));

        assertThat(client.verify(TOKEN, CLIENT_IP)).isTrue();
        server.verify();
    }

    @Test
    void rejectedTokenLogsErrorCodesButNotTokenOrIp(CapturedOutput output) {
        server.expect(requestTo(SITEVERIFY))
            .andRespond(withSuccess("{\"success\":false,\"error-codes\":[\"timeout-or-duplicate\"]}", MediaType.APPLICATION_JSON));

        assertThat(client.verify(TOKEN, CLIENT_IP)).isFalse();
        assertThat(output).contains("WARN").contains("Turnstile rejected a token: [timeout-or-duplicate]");
        assertThat(output).doesNotContain(TOKEN).doesNotContain(CLIENT_IP);
    }

    @Test
    void wrongSecretIsLoggedAsAnError(CapturedOutput output) {
        server.expect(requestTo(SITEVERIFY))
            .andRespond(withSuccess("{\"success\":false,\"error-codes\":[\"invalid-input-secret\"]}", MediaType.APPLICATION_JSON));

        assertThat(client.verify(TOKEN, CLIENT_IP)).isFalse();
        assertThat(output).contains("ERROR").contains("check TURNSTILE_SECRET").contains("invalid-input-secret");
    }

    @Test
    void emptyResponseIsARejection() {
        server.expect(requestTo(SITEVERIFY)).andRespond(withSuccess());

        assertThat(client.verify(TOKEN, CLIENT_IP)).isFalse();
    }

    @Test
    void cloudflareOutageIsReportedAsUnavailable() {
        server.expect(requestTo(SITEVERIFY)).andRespond(withServerError());

        assertThatThrownBy(() -> client.verify(TOKEN, CLIENT_IP)).isInstanceOf(TurnstileUnavailableException.class);
    }
}
