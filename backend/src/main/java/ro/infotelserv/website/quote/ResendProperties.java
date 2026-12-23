package ro.infotelserv.website.quote;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("resend")
public record ResendProperties(boolean enabled, String apiKey, String baseUrl) {

}
