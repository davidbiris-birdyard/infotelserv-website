package ro.infotelserv.website.quote;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.HttpStatus;


@RestController 
@RequestMapping ("/api/quote")
public class QuoteController {
    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) 
    {
        this.quoteService = quoteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void accept(@Valid @RequestBody QuoteForm quoteForm, HttpServletRequest request)
    {
        quoteService.accept(quoteForm, request.getRemoteAddr());
    }
}
