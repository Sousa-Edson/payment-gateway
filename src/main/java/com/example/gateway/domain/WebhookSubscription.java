package com.example.gateway.domain;

import javax.persistence.*;
import java.time.Instant;
import java.util.Arrays;

@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String targetUrl;

    @Column(nullable = false)
    private String secret;

    @Column(nullable = false)
    private String events;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private Instant createdAt;

    protected WebhookSubscription() {
    }

    public WebhookSubscription(String targetUrl, String secret, String events) {
        this.targetUrl = targetUrl;
        this.secret = secret;
        this.events = events;
        this.active = true;
        this.createdAt = Instant.now();
    }

    public boolean subscribesTo(String eventType) {
        if (!active) {
            return false;
        }
        return Arrays.stream(events.split(","))
                .map(String::trim)
                .anyMatch(e -> "*".equals(e) || e.equalsIgnoreCase(eventType));
    }

    public Long getId() { return id; }
    public String getTargetUrl() { return targetUrl; }
    public String getSecret() { return secret; }
    public String getEvents() { return events; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
}
