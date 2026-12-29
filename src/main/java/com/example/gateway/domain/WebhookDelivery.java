package com.example.gateway.domain;

import javax.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "webhook_deliveries")
public class WebhookDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private Long subscriptionId;

    @Column(nullable = false)
    private String targetUrl;

    @Lob
    @Column(nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus status;

    @Column(nullable = false)
    private int attemptCount;

    @Column(nullable = false)
    private int maxAttempts;

    private Instant nextRetryAt;
    private Integer lastHttpStatus;

    @Column(length = 1000)
    private String lastError;

    private Instant deliveredAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected WebhookDelivery() {
    }

    public WebhookDelivery(String eventId, String eventType, Long subscriptionId,
                           String targetUrl, String payload, int maxAttempts) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.subscriptionId = subscriptionId;
        this.targetUrl = targetUrl;
        this.payload = payload;
        this.status = DeliveryStatus.PENDING;
        this.attemptCount = 0;
        this.maxAttempts = maxAttempts;
        this.createdAt = Instant.now();
    }

    public void markDelivered(int httpStatus) {
        this.attemptCount++;
        this.lastHttpStatus = httpStatus;
        this.lastError = null;
        this.status = DeliveryStatus.DELIVERED;
        this.nextRetryAt = null;
        this.deliveredAt = Instant.now();
    }

    public void markFailedAttempt(Integer httpStatus, String error, long backoffSeconds) {
        this.attemptCount++;
        this.lastHttpStatus = httpStatus;
        this.lastError = error != null && error.length() > 950 ? error.substring(0, 950) : error;
        if (this.attemptCount >= this.maxAttempts) {
            this.status = DeliveryStatus.DEAD_LETTER;
            this.nextRetryAt = null;
        } else {
            this.status = DeliveryStatus.RETRYING;
            this.nextRetryAt = Instant.now().plusSeconds(backoffSeconds);
        }
    }

    public void resetForManualRetry() {
        this.status = DeliveryStatus.PENDING;
        this.attemptCount = 0;
        this.nextRetryAt = Instant.now();
        this.lastError = null;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public Long getSubscriptionId() { return subscriptionId; }
    public String getTargetUrl() { return targetUrl; }
    public String getPayload() { return payload; }
    public DeliveryStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public int getMaxAttempts() { return maxAttempts; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public Integer getLastHttpStatus() { return lastHttpStatus; }
    public String getLastError() { return lastError; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getCreatedAt() { return createdAt; }
}
