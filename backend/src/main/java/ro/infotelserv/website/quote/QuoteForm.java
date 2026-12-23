package ro.infotelserv.website.quote;

import java.util.Set;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The body of {@code POST /api/quote}.
 *
 * @param services optional: null and empty both mean the customer ticked nothing
 * @param consent  must be true; nothing is stored without it
 * @param website  honeypot: hidden on the site, so only bots fill it
 */
public record QuoteForm(
    Set<@NotNull ServiceType> services,
    @NotBlank
    @Size (max = 255)
    String name,
    @NotBlank
    @Size (max = 32)
    @Pattern (regexp = "^[+(]?[0-9][0-9 ()./-]{5,}$", message = "must be a phone number")
    String phone,
    @NotBlank
    @Email 
    @Size (max = 255)
    @Pattern (regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "must be a plain email address")
    String email,
    @NotBlank
    @Size (max = 255)
    String city,
    @Size (max = 255)
    String company,
    @NotNull
    Timeline timeline,
    @Size (max = 5000)
    String message,
    @NotNull
    @AssertTrue
    Boolean consent,
    @NotBlank
    @Size (max = 2048)
    String turnstileToken,
    @Size (max = 255)
    String website
) {
}
