package ro.infotelserv.website;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import ro.infotelserv.website.common.DatabaseProperties;
import ro.infotelserv.website.quote.QuoteProperties;
import ro.infotelserv.website.quote.TurnstileProperties;

/**
 * Production must fail closed: outside the dev profile, every secret comes from the environment
 * and a missing or unsafe value stops startup. These tests load the real application.yaml and
 * application-dev.yaml and supply settings under their environment-variable names.
 */
class RequiredSettingsTests {

    private static final String CLOUDFLARE_TEST_SECRET = "1x0000000000000000000000000000000AA";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withInitializer(new ConfigDataApplicationContextInitializer())
        .withUserConfiguration(SettingsConfig.class);

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({DatabaseProperties.class, TurnstileProperties.class, QuoteProperties.class})
    static class SettingsConfig {
    }

    private static Map<String, String> productionSettings() {
        Map<String, String> settings = new LinkedHashMap<>();
        settings.put("DB_URL", "jdbc:postgresql://db.internal:5432/site");
        settings.put("DB_USER", "site_app");
        settings.put("DB_PASSWORD", "a-long-random-production-password");
        settings.put("TURNSTILE_SECRET", "0x4AAAAAAAproductionSecretValue");
        settings.put("CONTACT_IP_SALT", "0123456789abcdef0123456789abcdef");
        settings.put("CONTACT_FROM", "noreply@infotelserv.example");
        settings.put("CONTACT_NOTIFY_TO", "dorel@infotelserv.example,iarina@infotelserv.example");
        return settings;
    }

    private static String[] asPropertyValues(Map<String, String> settings) {
        return settings.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toArray(String[]::new);
    }

    private static String failureMessages(Throwable failure) {
        List<String> messages = new ArrayList<>();
        for (Throwable t = failure; t != null; t = t.getCause()) {
            messages.add(String.valueOf(t.getMessage()));
        }
        return String.join("\n", messages);
    }

    @Test
    void startsWhenEverySettingIsSupplied() {
        runner.withPropertyValues(asPropertyValues(productionSettings())).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(TurnstileProperties.class).secret()).isEqualTo("0x4AAAAAAAproductionSecretValue");
            assertThat(context.getBean(DatabaseProperties.class).password()).isEqualTo("a-long-random-production-password");
            assertThat(context.getBean(QuoteProperties.class).notifyTo())
                .containsExactly("dorel@infotelserv.example", "iarina@infotelserv.example");
            assertThat(context.getEnvironment().getProperty("resend.enabled")).isEqualTo("true");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "DB_URL", "DB_USER", "DB_PASSWORD",
        "TURNSTILE_SECRET", "CONTACT_IP_SALT", "CONTACT_FROM", "CONTACT_NOTIFY_TO"})
    void refusesToStartWhenASettingIsMissing(String missing) {
        Map<String, String> settings = productionSettings();
        settings.remove(missing);

        runner.withPropertyValues(asPropertyValues(settings)).run(context -> {
            assertThat(context).hasFailed();
            assertThat(failureMessages(context.getStartupFailure())).contains(missing);
        });
    }

    @Test
    void refusesCloudflareTestSecretOutsideDev() {
        Map<String, String> settings = productionSettings();
        settings.put("TURNSTILE_SECRET", CLOUDFLARE_TEST_SECRET);

        runner.withPropertyValues(asPropertyValues(settings)).run(context -> {
            assertThat(context).hasFailed();
            assertThat(failureMessages(context.getStartupFailure()))
                .contains("Cloudflare test secrets are only allowed in the dev profile");
        });
    }

    @Test
    void refusesShortIpSalt() {
        Map<String, String> settings = productionSettings();
        settings.put("CONTACT_IP_SALT", "dev-only-salt");

        runner.withPropertyValues(asPropertyValues(settings)).run(context -> {
            assertThat(context).hasFailed();
            assertThat(failureMessages(context.getStartupFailure())).contains("at least 32 characters");
        });
    }

    @Test
    void refusesInvalidNotificationAddress() {
        Map<String, String> settings = productionSettings();
        settings.put("CONTACT_NOTIFY_TO", "dorel@infotelserv.example,not-an-email");

        runner.withPropertyValues(asPropertyValues(settings)).run(context -> assertThat(context).hasFailed());
    }

    @Test
    void devProfileSuppliesEverySettingAndOnlyLogsEmails() {
        runner.withPropertyValues("spring.profiles.active=dev").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(TurnstileProperties.class).secret()).isEqualTo(CLOUDFLARE_TEST_SECRET);
            assertThat(context.getBean(DatabaseProperties.class).url()).isEqualTo("jdbc:postgresql://localhost:5433/site");
            assertThat(context.getEnvironment().getProperty("resend.enabled")).isEqualTo("false");
        });
    }
}
