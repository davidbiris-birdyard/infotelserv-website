package ro.infotelserv.website.quote;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;

/**
 * Two limits on the quote form:
 * <ul>
 *   <li>Per client IP, checked before the request body is read ({@link RateLimitInterceptor}).</li>
 *   <li>Site-wide, a backstop on how many messages are stored and emailed. Only messages that
 *       passed the Turnstile check count ({@link QuoteService}), so draining it costs an attacker
 *       a solved challenge per message, and junk requests cannot lock real visitors out.</li>
 * </ul>
 */
@Component
public class QuoteRateLimiter
{
    private static final Logger logger = LoggerFactory.getLogger(QuoteRateLimiter.class);

    static final int PER_CLIENT_CAPACITY = 5;
    static final Duration PER_CLIENT_PERIOD = Duration.ofMinutes(10);
    static final int SITE_WIDE_CAPACITY = 100;
    static final Duration SITE_WIDE_PERIOD = Duration.ofHours(1);

    private final Cache<String, Bucket> clientBuckets;
    private final Bucket siteWideBucket;
    private final AtomicBoolean siteWideExhausted = new AtomicBoolean(false);

    public QuoteRateLimiter()
    {
        this.clientBuckets = Caffeine.newBuilder()
                .expireAfterAccess(PER_CLIENT_PERIOD)
                .maximumSize(100_000)
                .build();

        this.siteWideBucket = Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(SITE_WIDE_CAPACITY).refillGreedy(SITE_WIDE_CAPACITY, SITE_WIDE_PERIOD).build())
                .build();
    }

    /** Counts every request from one client IP, whatever it contains. */
    public void checkClient(String clientIp)
    {
        Bucket bucket = clientBuckets.get(clientIp, key -> newClientBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed())
        {
            throw new RateLimitExceededException(retryAfterSeconds(probe));
        }
    }

    /** Counts one verified message against the site-wide budget. */
    public void checkSiteWide()
    {
        ConsumptionProbe probe = siteWideBucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed())
        {
            siteWideExhausted.set(false);
            return;
        }
        if (siteWideExhausted.compareAndSet(false, true))
        {
            logger.warn("Site-wide quote request limit of {} messages per {} reached; rejecting verified messages until it refills",
                SITE_WIDE_CAPACITY, SITE_WIDE_PERIOD);
        }
        throw new RateLimitExceededException(retryAfterSeconds(probe));
    }

    private static Bucket newClientBucket()
    {
        return Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(PER_CLIENT_CAPACITY).refillGreedy(PER_CLIENT_CAPACITY, PER_CLIENT_PERIOD).build())
                .build();
    }

    private static long retryAfterSeconds(ConsumptionProbe probe)
    {
        return Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds());
    }

    public void reset()
    {
        clientBuckets.invalidateAll();
        siteWideBucket.reset();
        siteWideExhausted.set(false);
    }
}
