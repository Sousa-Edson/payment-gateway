package com.example.gateway.dto;

import javax.validation.constraints.NotBlank;

public class CreateSubscriptionRequest {

    @NotBlank
    private String targetUrl;

    @NotBlank
    private String secret;

    @NotBlank
    private String events;

    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public String getEvents() { return events; }
    public void setEvents(String events) { this.events = events; }
}
