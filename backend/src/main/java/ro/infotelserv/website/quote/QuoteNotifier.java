package ro.infotelserv.website.quote;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component 
public class QuoteNotifier {
    private final QuoteRequestRepository quoteRequestRepository;
    private final QuoteMailer quoteMailer;
    private static final Logger logger = LoggerFactory.getLogger(QuoteNotifier.class);

    public QuoteNotifier(QuoteRequestRepository quoteRequestRepository, QuoteMailer quoteMailer)
    {
        this.quoteRequestRepository = quoteRequestRepository;
        this.quoteMailer = quoteMailer;
    }

    @Transactional 
    public void notify(long id)
    {
        Optional<QuoteRequest> optQuoteRequest = quoteRequestRepository.findById(id);
        if(optQuoteRequest.isEmpty())
        {
            return;
        }

        QuoteRequest message = optQuoteRequest.get();
        if(message.getNotifiedAt() != null)
        {
            return;
        }


        try
        {
            quoteMailer.send(message);
            message.markNotified();
        }
        catch (MailDeliveryException e)
        {
            message.incrementNotifyAttempts();
            String reason = "unknown";
            if(e.getCause() instanceof RestClientResponseException r)
            {
                reason = r.getStatusCode().toString();
            }
            else if(e.getCause() != null)
            {
                reason = e.getCause().getClass().getSimpleName();
            }
            
            logger.warn("Message {} was not delivered, attempt {}, reason {}", id, message.getNotifyAttempts(), reason);
        }
    }
}
