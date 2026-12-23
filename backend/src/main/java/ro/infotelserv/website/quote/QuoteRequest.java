package ro.infotelserv.website.quote;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "quote_request")
public class QuoteRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Stored as a Postgres text array of the enum names.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private List<ServiceType> services;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String phone;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false)
    private String city;
    private String company;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Timeline timeline;
    private String message;
    @Column(nullable = false)
    private String ipHash;
    private Instant createdAt;
    private Instant notifiedAt;
    private int notifyAttempts;

    protected QuoteRequest() {}

    public QuoteRequest(
        Collection<ServiceType> services,
        String name,
        String phone,
        String email,
        String city,
        String company,
        Timeline timeline,
        String message,
        String ipHash
    )
    {
        this.services = services == null ? List.of() : services.stream().sorted().toList();
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.city = city;
        this.company = company;
        this.timeline = timeline;
        this.message = message;
        this.ipHash = ipHash;

        this.createdAt = Instant.now();
        this.notifyAttempts = 0;
    }

    public void markNotified()
    {
        this.notifiedAt = Instant.now();
    }

    public void incrementNotifyAttempts()
    {
        this.notifyAttempts++;
    }

    public Long getId() {
        return id;
    }

    public List<ServiceType> getServices() {
        return services;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getCity() {
        return city;
    }

    public String getCompany() {
        return company;
    }

    public Timeline getTimeline() {
        return timeline;
    }

    public String getMessage() {
        return message;
    }

    public String getIpHash() {
        return ipHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getNotifiedAt() {
        return notifiedAt;
    }

    public int getNotifyAttempts() {
        return notifyAttempts;
    }
}
