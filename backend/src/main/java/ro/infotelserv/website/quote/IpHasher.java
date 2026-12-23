package ro.infotelserv.website.quote;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

@Component
public class IpHasher {
    private final String ipSalt;

    public IpHasher(QuoteProperties quoteProperties) {
        this.ipSalt = quoteProperties.ipSalt();
    }

    public String hash(String ip) {
       try{
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashed = digest.digest((ip + ipSalt).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hashed);
       }
       catch (NoSuchAlgorithmException e){
        throw new IllegalStateException("SHA-256 not available", e);
       }
    }
}
