package ro.infotelserv.website.quote;

public class TurnstileUnavailableException extends RuntimeException
{
    public TurnstileUnavailableException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
