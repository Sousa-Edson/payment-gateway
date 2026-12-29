package com.example.gateway.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class WebhookEventPayload {

    private String eventId;
    private String eventType;
    private Instant occurredAt;
    private String paymentId;
    private String externalReference;
    private BigDecimal amount;
    private String paymentMethod;
    private String status;

    public WebhookEventPayload(String eventId, String eventType, Instant occurredAt,
                               String paymentId, String externalReference, BigDecimal amount,
                               String paymentMethod, String status) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.paymentId = paymentId;
        this.externalReference = externalReference;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.status = status;
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getPaymentId() { return paymentId; }
    public String getExternalReference() { return externalReference; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getStatus() { return status; }
}
