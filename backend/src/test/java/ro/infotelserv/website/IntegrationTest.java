package ro.infotelserv.website;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import ro.infotelserv.website.quote.QuoteMailer;
import ro.infotelserv.website.quote.TurnstileClient;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {
    @Autowired
    protected MockMvcTester mvc;
    @MockitoBean 
    protected TurnstileClient turnstileClient;
    @MockitoBean 
    protected QuoteMailer quoteMailer;
}
