package ro.infotelserv.website.quote;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

public class IpHasherTest {
    @Test 
    public void ipHasherTest()
    {
        QuoteProperties quotePropertiesA = new QuoteProperties("salt-a", "x", List.of("y"));
        QuoteProperties otherQuotePropertiesA = new QuoteProperties("salt-a", "x", List.of("y"));
        QuoteProperties quotePropertiesB = new QuoteProperties("salt-b", "x", List.of("y"));
        IpHasher ipHasherA = new IpHasher(quotePropertiesA);
        IpHasher otherIpHasherA = new IpHasher(otherQuotePropertiesA);
        IpHasher ipHasherB = new IpHasher(quotePropertiesB);

        String hashA = ipHasherA.hash("blabla");
        String otherHashA = otherIpHasherA.hash("blabla");
        String hashB = ipHasherB.hash("blabla");

        assertThat(hashA.equals(otherHashA))
        .isTrue();
        assertThat(!hashA.equals(hashB))
        .isTrue();
        assertThat(hashA).hasSize(64).matches("[0-9a-f]+");
    }
}
