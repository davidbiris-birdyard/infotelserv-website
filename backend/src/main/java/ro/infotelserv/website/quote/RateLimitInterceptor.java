package ro.infotelserv.website.quote;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final QuoteRateLimiter rateLimiter;

    public RateLimitInterceptor(QuoteRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if("POST".equals(request.getMethod()))
        {
            rateLimiter.checkClient(request.getRemoteAddr());
        }
        return true;
    }
    
}
