package ro.infotelserv.website.quote;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component 
@ConditionalOnProperty(name = "resend.enabled", havingValue = "false", matchIfMissing = true)
public class LogOnlyQuoteMailer implements QuoteMailer{
    private static final Logger logger = LoggerFactory.getLogger(LogOnlyQuoteMailer.class);

    @Override
    public void send(QuoteRequest quoteRequest) {
        logger.info("Quote request {} not emailed. Resend was disabled", quoteRequest.getId());
    }
}
