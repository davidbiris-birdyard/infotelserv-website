package ro.infotelserv.website.quote;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class QuoteService
{
    private final QuoteRequestRepository quoteRequestRepository;
    private final TurnstileClient turnstileClient;
    private final IpHasher ipHasher;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final QuoteRateLimiter rateLimiter;
    private final TransactionTemplate transactionTemplate;

    public QuoteService(QuoteRequestRepository quoteRequestRepository, TurnstileClient turnstileClient, IpHasher ipHasher, ApplicationEventPublisher applicationEventPublisher, QuoteRateLimiter rateLimiter, TransactionTemplate transactionTemplate)
    {
        this.quoteRequestRepository = quoteRequestRepository;
        this.turnstileClient = turnstileClient;
        this.ipHasher = ipHasher;
        this.applicationEventPublisher = applicationEventPublisher;
        this.rateLimiter = rateLimiter;
        this.transactionTemplate = transactionTemplate;
    }

    // Not @Transactional: the Turnstile call can take up to 10 s, and a transaction around it
    // would hold a pooled database connection the whole time. Only the save is transactional.
    public void accept(QuoteForm quoteForm, String clientIp)
    {
        if(quoteForm.website() != null && !quoteForm.website().isBlank())
        {
            return;
        }

        if (!turnstileClient.verify(quoteForm.turnstileToken(), clientIp)) {
            throw new TurnstileFailedException("Turnstile verification failed");
        }

        // Only verified messages count against the site-wide budget, so unverified junk can't exhaust it.
        rateLimiter.checkSiteWide();

        QuoteRequest quoteRequest = new QuoteRequest(
            quoteForm.services(),
            quoteForm.name(),
            quoteForm.phone(),
            quoteForm.email(),
            quoteForm.city(),
            quoteForm.company(),
            quoteForm.timeline(),
            quoteForm.message(),
            ipHasher.hash(clientIp)
        );

        transactionTemplate.executeWithoutResult(status -> {
            var saved = quoteRequestRepository.save(quoteRequest);
            // Published inside the transaction: the notification listener runs after commit.
            applicationEventPublisher.publishEvent(new QuoteRequestSaved(saved.getId()));
        });
    }
}
