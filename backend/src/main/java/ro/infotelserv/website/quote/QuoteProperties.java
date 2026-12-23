package ro.infotelserv.website.quote;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * @param ipSalt      secret salt for pseudonymising client IPs; a short or public salt makes the hashes reversible
 * @param fromAddress sender of notification emails
 * @param notifyTo    inboxes that receive notification emails; comma-separated in the environment variable
 */
@Validated
@ConfigurationProperties("quote")
public record QuoteProperties(
    @NotBlank(message = "must be set (CONTACT_IP_SALT)")
    @Size(min = 32, message = "must be at least 32 characters (CONTACT_IP_SALT)")
    String ipSalt,
    @NotBlank(message = "must be set (CONTACT_FROM)")
    @Email
    String fromAddress,
    @NotEmpty(message = "must be set (CONTACT_NOTIFY_TO)")
    List<@NotBlank @Email String> notifyTo
) {
}
