package ro.infotelserv.website.common;

import java.util.Arrays;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ro.infotelserv.website.quote.QuoteMailer;
import ro.infotelserv.website.quote.QuoteProperties;
import ro.infotelserv.website.quote.TurnstileProperties;

/**
 * Validates the required settings before anything touches the database. Without this, Spring
 * builds the DataSource first: a missing DB_URL surfaces as a generic driver error, and a
 * missing secret is only reported after the database has been connected to and migrated.
 */
@Configuration(proxyBeanMethods = false)
public class RequiredSettingsConfig {

    @Bean
    static BeanFactoryPostProcessor validateRequiredSettingsBeforeDataSource() {
        return beanFactory -> {
            // QuoteMailer: the Resend mailer refuses to start without RESEND_API_KEY.
            String[] settings = Stream.of(DatabaseProperties.class, TurnstileProperties.class, QuoteProperties.class, QuoteMailer.class)
                .flatMap(type -> Arrays.stream(beanFactory.getBeanNamesForType(type, true, false)))
                .toArray(String[]::new);

            for (String dataSource : beanFactory.getBeanNamesForType(DataSource.class, true, false)) {
                BeanDefinition definition = beanFactory.getBeanDefinition(dataSource);
                String[] existing = definition.getDependsOn() == null ? new String[0] : definition.getDependsOn();
                definition.setDependsOn(Stream.concat(Arrays.stream(existing), Arrays.stream(settings)).toArray(String[]::new));
            }
        };
    }
}
