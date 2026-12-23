package ro.infotelserv.website.quote;

import java.util.List;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class TurnstileClient {
    private final RestClient restClient;
    private final TurnstileProperties turnstileProperties;
    private static final Logger logger = LoggerFactory.getLogger(TurnstileClient.class);

    // Error codes that mean our configuration is wrong: nobody can submit the form until it's fixed.
    private static final Set<String> SECRET_ERRORS = Set.of("missing-input-secret", "invalid-input-secret");

    private record SiteVerifyResponse(boolean success, @JsonProperty ("error-codes") List<String> errorCodes) {}
    // remoteip lets Cloudflare check that the token is redeemed from the IP that solved the challenge.
    private record SiteVerifyRequest(String secret, String response, String remoteip) {}

    public TurnstileClient(RestClient.Builder restClientBuilder, TurnstileProperties turnstileProperties) {
        this.restClient = restClientBuilder.baseUrl("https://challenges.cloudflare.com").build();
        this.turnstileProperties = turnstileProperties;
    }

    public boolean verify(String token, String clientIp)
    {
        SiteVerifyResponse response = null;
        try
        {
            response = restClient
            .post()
            .uri("/turnstile/v0/siteverify")
            .contentType(MediaType.APPLICATION_JSON)
            .body(new SiteVerifyRequest(turnstileProperties.secret(), token, clientIp))
            .retrieve()
            .body(SiteVerifyResponse.class);
        }
        catch(RestClientException e)
        {
            logger.warn("Error verifying Turnstile token", e);
            throw new TurnstileUnavailableException("Turnstile service is unavailable", e);
        }

        if(response == null)
        {
            logger.warn("Turnstile returned an empty response");
            return false;
        }
        if(!response.success())
        {
            // Never log the token or the client IP: only Cloudflare's error codes.
            List<String> codes = response.errorCodes() == null ? List.of() : response.errorCodes();
            if(codes.stream().anyMatch(SECRET_ERRORS::contains))
            {
                logger.error("Turnstile rejected our secret key {}: check TURNSTILE_SECRET; every submission fails until it is fixed", codes);
            }
            else
            {
                logger.warn("Turnstile rejected a token: {}", codes);
            }
            return false;
        }

        return true;
    }
}
