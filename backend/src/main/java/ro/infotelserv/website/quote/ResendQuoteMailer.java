package ro.infotelserv.website.quote;

import org.springframework.http.MediaType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.Builder;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.stream.Collectors;



@Component 
@ConditionalOnProperty(name = "resend.enabled", havingValue = "true")
public class ResendQuoteMailer implements QuoteMailer {
    private final QuoteProperties quoteProperties;
    private final RestClient restClient;

    private record SendEmailRequest(
        String from,
        List<String> to,
        @JsonProperty("reply_to") String replyTo,
        String subject,
        String text) {}

    private record SendEmailResponse(String id) {}

    public ResendQuoteMailer(Builder builder, ResendProperties resendProperties, QuoteProperties quoteProperties)
    {   
        if(resendProperties.apiKey() == null || resendProperties.apiKey().isEmpty())
        {
            throw new IllegalStateException(
                "RESEND_API_KEY must be set while notification emails are enabled "
                + "(RESEND_ENABLED=false only logs them, for development)");
        }

        restClient = builder.baseUrl(resendProperties.baseUrl()).defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + resendProperties.apiKey()).build();
        this.quoteProperties = quoteProperties;
    }

    @Override
    public void send(QuoteRequest quoteRequest) {
        try
        {
            restClient
            .post()
            .uri("/emails")
            .contentType(MediaType.APPLICATION_JSON)
            .header("Idempotency-Key", idempotencyKey(quoteRequest))
            .body(
                new SendEmailRequest(
                "Infotel Serv <%s>".formatted(quoteProperties.fromAddress()),
                quoteProperties.notifyTo(),
                quoteRequest.getEmail(),
                // No personal data in the subject: it shows in notifications and mail logs.
                "Cerere de ofertă nr. " + quoteRequest.getId(),
                """
                Nume: %s
                Telefon: %s
                Email: %s
                Localitatea lucrării: %s
                Firmă: %s
                Are nevoie de: %s
                Când să înceapă: %s

                Despre proiect:
                %s
                """
                .formatted(
                    quoteRequest.getName(),
                    quoteRequest.getPhone(),
                    quoteRequest.getEmail(),
                    quoteRequest.getCity(),
                    orDash(quoteRequest.getCompany()),
                    orDash(quoteRequest.getServices().stream().map(ServiceType::getLabel).collect(Collectors.joining(", "))),
                    quoteRequest.getTimeline().getLabel(),
                    orDash(quoteRequest.getMessage()))))
            .retrieve()
            .body(SendEmailResponse.class);
        }
        catch(RestClientException e)
        {
            throw new MailDeliveryException("Resend rejected message " + quoteRequest.getId(), e);
        }
    }

    // Resend sends one email per key within 24 hours, so a retry after a timeout can't deliver twice.
    // The time keeps keys apart when ids start again from 1 in a new database.
    private static String idempotencyKey(QuoteRequest quoteRequest) {
        return "quote-request/%d/%d".formatted(quoteRequest.getId(), quoteRequest.getCreatedAt().getEpochSecond());
    }

    private static String orDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
