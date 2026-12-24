package ro.infotelserv.website.quote;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ResendQuoteMailerTest {
    private Builder builder;
    private MockRestServiceServer server;
    private ResendProperties resendProperties;
    private QuoteProperties quoteProperties;
    private ResendQuoteMailer resendQuoteMailer;
    private QuoteRequest quoteRequest;

    @BeforeEach 
    public void setup(){
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        resendProperties = new ResendProperties(true, "test-key", "https://api.resend.com");
        quoteProperties = new QuoteProperties("salt", "noreply@company.test", List.of("dorel@company.test", "iarina@company.test"));
        resendQuoteMailer = new ResendQuoteMailer(builder, resendProperties, quoteProperties);
        quoteRequest = new QuoteRequest(List.of(ServiceType.GARAGE_DOOR, ServiceType.AUTOMATIC_GATE), "Joe", "0745 000 000", "joe@example.com", "Zalău", "JoesCompany", Timeline.EXPLORING, "Poartă de 4 m", "hasshh");
    }

    @Test 
    public void testRequestShape()
    {
        server.expect(requestTo("https://api.resend.com/emails"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("Authorization", "Bearer test-key"))
        .andExpect(jsonPath("$.from").value("Infotel Serv <noreply@company.test>"))
        .andExpect(jsonPath("$.to[0]").value("dorel@company.test"))
        .andExpect(jsonPath("$.to[1]").value("iarina@company.test"))
        .andExpect(jsonPath("$.reply_to").value("joe@example.com"))
        .andExpect(jsonPath("$.subject").value(not(containsString("Joe"))))
        .andExpect(jsonPath("$.text").value(containsString("Telefon: 0745 000 000")))
        .andExpect(jsonPath("$.text").value(containsString("Localitatea lucrării: Zalău")))
        .andExpect(jsonPath("$.text").value(containsString("Firmă: JoesCompany")))
        .andExpect(jsonPath("$.text").value(containsString("Are nevoie de: Poartă automată, Ușă de garaj")))
        .andExpect(jsonPath("$.text").value(containsString("Când să înceapă: Doar se informează")))
        .andExpect(jsonPath("$.text").value(containsString("Poartă de 4 m")))
        .andRespond(withSuccess("{\"id\":\"abc\"}", MediaType.APPLICATION_JSON));

        resendQuoteMailer.send(quoteRequest);

        server.verify();
    }

    @Test
    public void testRequest_retryUsesTheSameIdempotencyKey()
    {
        ReflectionTestUtils.setField(quoteRequest, "id", 7L);
        ReflectionTestUtils.setField(quoteRequest, "createdAt", Instant.ofEpochSecond(1_800_000_000L, 123_456_789));
        String key = "quote-request/7/1800000000";

        server.expect(ExpectedCount.twice(), requestTo("https://api.resend.com/emails"))
        .andExpect(header("Idempotency-Key", key))
        .andRespond(withSuccess("{\"id\":\"abc\"}", MediaType.APPLICATION_JSON));

        resendQuoteMailer.send(quoteRequest);
        // The database keeps microseconds, so a request loaded for a retry has a slightly different time.
        ReflectionTestUtils.setField(quoteRequest, "createdAt", Instant.ofEpochSecond(1_800_000_000L, 123_456_000));
        resendQuoteMailer.send(quoteRequest);

        server.verify();
    }

    @Test
    public void testRequest_optionalFieldsLeftEmpty()
    {
        QuoteRequest minimalRequest = new QuoteRequest(null, "Joe", "0745 000 000", "joe@example.com", "Zalău", null, Timeline.ASAP, null, "hasshh");

        server.expect(requestTo("https://api.resend.com/emails"))
        .andExpect(jsonPath("$.text").value(containsString("Firmă: -\nAre nevoie de: -\n")))
        .andExpect(jsonPath("$.text").value(containsString("Despre proiect:\n-\n")))
        .andRespond(withSuccess("{\"id\":\"abc\"}", MediaType.APPLICATION_JSON));

        resendQuoteMailer.send(minimalRequest);

        server.verify();
    }

    @Test 
    public void testRequest_mailUnauthorized()
    {
        server.expect(requestTo("https://api.resend.com/emails"))
        .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> resendQuoteMailer.send(quoteRequest)).isInstanceOf(MailDeliveryException.class);
    }

    @Test 
    public void testRequest_guard()
    {
        assertThatThrownBy(() -> 
        new ResendQuoteMailer(builder, 
            new ResendProperties(true, "", "https://api.resend.com"),
            quoteProperties))
        .isInstanceOf(IllegalStateException.class);
    }
}
