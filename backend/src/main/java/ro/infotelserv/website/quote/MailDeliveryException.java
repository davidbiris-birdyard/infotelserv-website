package ro.infotelserv.website.quote;

public class MailDeliveryException extends RuntimeException {
    public MailDeliveryException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
