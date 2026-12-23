package ro.infotelserv.website.quote;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component 
public class QuoteRequestSavedListener {
    private final QuoteNotifier quoteNotifier;
    
    public QuoteRequestSavedListener(QuoteNotifier quoteNotifier)
    {
        this.quoteNotifier = quoteNotifier;
    }

    @Async 
    @TransactionalEventListener (phase = TransactionPhase.AFTER_COMMIT)
    public void sendNotify(QuoteRequestSaved event)
    {
        quoteNotifier.notify(event.id());
    }
}
