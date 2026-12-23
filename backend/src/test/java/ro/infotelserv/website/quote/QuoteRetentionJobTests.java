package ro.infotelserv.website.quote;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import ro.infotelserv.website.IntegrationTest;

public class QuoteRetentionJobTests extends IntegrationTest{
    @Autowired 
    private QuoteRequestRepository quoteRequestRepository;
    @Autowired 
    private QuoteRetentionJob quoteRetentionJob;
    @Autowired 
    private JdbcClient jdbcClient;

    @BeforeEach 
    public void deleteAll(){
        quoteRequestRepository.deleteAll();
    }

    @Test 
    public void test()
    {      
        QuoteRequest quoteRequest = new QuoteRequest(List.of(ServiceType.GARAGE_DOOR), "Joe", "0745 000 000", "joe@company.com", "Zalău", "JoesCompany", Timeline.EXPLORING, "hey", "hashh");
        QuoteRequest otherQuoteRequest = new QuoteRequest(List.of(ServiceType.GARAGE_DOOR), "Joe", "0745 000 000", "joe@company.com", "Zalău", "JoesCompany", Timeline.EXPLORING, "hey", "hashh");
        var saved = quoteRequestRepository.save(quoteRequest);
        var otherSaved = quoteRequestRepository.save(otherQuoteRequest);
        assertThat(quoteRequestRepository.count())
        .isEqualTo(2);
        jdbcClient.sql("update quote_request set created_at = now() - interval '400 days' where id = ?").param(saved.getId()).update();

        quoteRetentionJob.deleteRequestsOlderThanOneYear();
        assertThat(quoteRequestRepository.count())
                .isEqualTo(1);
        assertThat(quoteRequestRepository.findAll().getFirst().getId())
                .isEqualTo(otherSaved.getId());
    }
}
