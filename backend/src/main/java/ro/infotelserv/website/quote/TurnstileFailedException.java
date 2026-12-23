package ro.infotelserv.website.quote;

public class TurnstileFailedException extends RuntimeException
{
    public TurnstileFailedException(String message)
    {
        super(message);
    }   

    public TurnstileFailedException(String message, Throwable cause)
    {
        super(message, cause);
    }    
}
