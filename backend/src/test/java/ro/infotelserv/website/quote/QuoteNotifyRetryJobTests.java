package ro.infotelserv.website.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import ro.infotelserv.website.IntegrationTest;

public class QuoteNotifyRetryJobTests extends IntegrationTest{
    @Autowired 
    private QuoteRequestRepository quoteRequestRepository;
    @Autowired 
    private QuoteNotifyRetryJob quoteNotifyRetryJob;

    @BeforeEach 
    public void deleteAll(){
        quoteRequestRepository.deleteAll();
    }

    @Test 
    public void testRetry_Delivers()
    {
        QuoteRequest quoteRequest = new QuoteRequest(List.of(ServiceType.GARAGE_DOOR), "Joe", "0745 000 000", "joe@company.com", "Zalău", "JoesCompany", Timeline.EXPLORING, "hey", "hashh");

        quoteRequest.incrementNotifyAttempts();
        
        quoteRequestRepository.save(quoteRequest);

        quoteNotifyRetryJob.retryUnsent();

        verify(quoteMailer).send(any());

        assertThat(quoteRequestRepository.findAll().getFirst().getNotifiedAt()).isNotNull();
    }

    @Test 
    public void testRetry_givesUpAfterTen()
    {
        QuoteRequest quoteRequest = new QuoteRequest(List.of(ServiceType.GARAGE_DOOR), "Joe", "0745 000 000", "joe@company.com", "Zalău", "JoesCompany", Timeline.EXPLORING, "hey", "hashh");

        for(int i = 0; i<10; i++)
        {
            quoteRequest.incrementNotifyAttempts();
        }
        
        quoteRequestRepository.save(quoteRequest);

        quoteNotifyRetryJob.retryUnsent();

        verify(quoteMailer, never()).send(any());

        assertThat(quoteRequestRepository.findAll().getFirst().getNotifiedAt()).isNull();

    }
}
