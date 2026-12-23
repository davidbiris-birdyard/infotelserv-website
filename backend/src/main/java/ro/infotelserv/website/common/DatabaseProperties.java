package ro.infotelserv.website.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * Checks that the database settings were supplied, so a missing value stops startup with a
 * clear message instead of a connection error. Spring Boot still configures the DataSource
 * from the same {@code spring.datasource.*} properties.
 */
@Validated
@ConfigurationProperties("spring.datasource")
public record DatabaseProperties(
    @NotBlank(message = "must be set (DB_URL)")
    String url,
    @NotBlank(message = "must be set (DB_USER)")
    String username,
    @NotBlank(message = "must be set (DB_PASSWORD)")
    String password
) {
}
