package ro.infotelserv.website.quote;

import java.util.regex.Pattern;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

/**
 * @param secret          the Turnstile secret key; required
 * @param allowTestSecret whether Cloudflare's test secrets are accepted; true only in the dev profile
 */
@Validated
@ConfigurationProperties("turnstile")
public record TurnstileProperties(
    @NotBlank(message = "must be set (TURNSTILE_SECRET)")
    String secret,
    boolean allowTestSecret
) {
    // Cloudflare's documented dummy secrets: 1x… always passes, 2x… always fails, 3x… reports a spent token.
    private static final Pattern TEST_SECRET = Pattern.compile("^[123]x0{31}AA$");

    // Validated as the "secretAllowed" property: a test secret outside dev would accept every token.
    @AssertTrue(message = "Cloudflare test secrets are only allowed in the dev profile")
    public boolean isSecretAllowed() {
        return allowTestSecret || secret == null || !TEST_SECRET.matcher(secret).matches();
    }
}
