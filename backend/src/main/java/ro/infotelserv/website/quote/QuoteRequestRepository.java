package ro.infotelserv.website.quote;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface QuoteRequestRepository extends JpaRepository<QuoteRequest, Long> {
    List<QuoteRequest> findByNotifiedAtIsNullAndNotifyAttemptsLessThan(int maxAttempts);
    @Modifying
    @Query("delete from QuoteRequest m where m.createdAt < :cutoff")
    int deleteCreatedBefore(Instant cutoff);
}