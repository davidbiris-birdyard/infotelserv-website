package ro.infotelserv.website.quote;

import java.time.Duration;
import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component 
public class QuoteRetentionJob {
    private final QuoteRequestRepository quoteRequestRepository;
    private static final Logger logger = LoggerFactory.getLogger(QuoteRetentionJob.class);
    private static final Duration RETENTION = Duration.ofDays(365);

    public QuoteRetentionJob(QuoteRequestRepository quoteRequestRepository)
    {
        this.quoteRequestRepository = quoteRequestRepository;
    }

    @Scheduled (cron = "0 30 3 * * *")
    @Transactional 
    public void deleteRequestsOlderThanOneYear()
    {
        int deleted = quoteRequestRepository.deleteCreatedBefore(Instant.now().minus(RETENTION));

        if(deleted > 0)
        {
            logger.info("Deleted {} messages older than 1 year.", deleted);
        }
    }
}
