package ro.infotelserv.website.quote;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component 
public class QuoteNotifyRetryJob {
    private final QuoteRequestRepository quoteRequestRepository;
    private final QuoteNotifier quoteNotifier;
    private static final Logger logger = LoggerFactory.getLogger(QuoteNotifyRetryJob.class);

    public QuoteNotifyRetryJob(QuoteRequestRepository quoteRequestRepository, QuoteNotifier quoteNotifier)
    {
        this.quoteRequestRepository = quoteRequestRepository;
        this.quoteNotifier = quoteNotifier;
    }

    @Scheduled (fixedDelay =  5, timeUnit = TimeUnit.MINUTES, initialDelay = 1)
    public void retryUnsent()
    {
        List<QuoteRequest> messages = quoteRequestRepository.findByNotifiedAtIsNullAndNotifyAttemptsLessThan(10);

        for(QuoteRequest message : messages)
        {
            quoteNotifier.notify(message.getId());
        }

        if(messages.size() > 0)
        {
            logger.info("Retried {} unsent quote requests", messages.size());
        }
    }
}
