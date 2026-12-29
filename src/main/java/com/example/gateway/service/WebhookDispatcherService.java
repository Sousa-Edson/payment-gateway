package com.example.gateway.service;

import com.example.gateway.domain.DeliveryStatus;
import com.example.gateway.domain.Payment;
import com.example.gateway.domain.WebhookDelivery;
import com.example.gateway.domain.WebhookSubscription;
import com.example.gateway.dto.WebhookEventPayload;
import com.example.gateway.repository.WebhookDeliveryRepository;
import com.example.gateway.repository.WebhookSubscriptionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WebhookDispatcherService {

    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcherService.class);

    private final WebhookSubscriptionRepository subscriptionRepository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final int maxAttempts;
    private final long baseDelaySeconds;

    public WebhookDispatcherService(
            WebhookSubscriptionRepository subscriptionRepository,
            WebhookDeliveryRepository deliveryRepository,
            ObjectMapper objectMapper,
            @Value("${webhook.retry.max-attempts:4}") int maxAttempts,
            @Value("${webhook.retry.base-delay-seconds:5}") long baseDelaySeconds) {
        this.subscriptionRepository = subscriptionRepository;
        this.deliveryRepository = deliveryRepository;
        this.objectMapper = objectMapper;
        this.maxAttempts = maxAttempts;
        this.baseDelaySeconds = baseDelaySeconds;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
    }

    public void dispatchPaymentEvent(String eventType, Payment payment) {
        List<WebhookSubscription> subscriptions = subscriptionRepository.findByActiveTrue();
        for (WebhookSubscription sub : subscriptions) {
            if (!sub.subscribesTo(eventType)) {
                continue;
            }
            String eventId = "evt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            WebhookEventPayload eventPayload = new WebhookEventPayload(
                    eventId,
                    eventType,
                    Instant.now(),
                    payment.getId(),
                    payment.getExternalReference(),
                    payment.getAmount(),
                    payment.getPaymentMethod(),
                    payment.getStatus().name()
            );
            String jsonPayload = serialize(eventPayload);
            WebhookDelivery delivery = deliveryRepository.save(new WebhookDelivery(
                    eventId,
                    eventType,
                    sub.getId(),
                    sub.getTargetUrl(),
                    jsonPayload,
                    maxAttempts
            ));
            attemptDelivery(delivery, sub.getSecret());
        }
    }

    @Scheduled(fixedDelayString = "${webhook.retry.poll-interval-ms:3000}")
    @Transactional
    public void processRetries() {
        List<WebhookDelivery> dueDeliveries = deliveryRepository
                .findByStatusAndNextRetryAtBefore(DeliveryStatus.RETRYING, Instant.now());

        for (WebhookDelivery delivery : dueDeliveries) {
            WebhookSubscription sub = subscriptionRepository.findById(delivery.getSubscriptionId()).orElse(null);
            if (sub == null || !sub.isActive()) {
                delivery.markFailedAttempt(null, "Assinatura inativa ou removida", 0);
                deliveryRepository.save(delivery);
                continue;
            }
            attemptDelivery(delivery, sub.getSecret());
        }
    }

    @Transactional
    public WebhookDelivery manualRetry(Long deliveryId) {
        WebhookDelivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("Entrega não encontrada: " + deliveryId));
        WebhookSubscription sub = subscriptionRepository.findById(delivery.getSubscriptionId())
                .orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada: " + delivery.getSubscriptionId()));

        delivery.resetForManualRetry();
        attemptDelivery(delivery, sub.getSecret());
        return delivery;
    }

    private void attemptDelivery(WebhookDelivery delivery, String secret) {
        String signature = HmacSigner.sign(delivery.getPayload(), secret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Webhook-Event-Id", delivery.getEventId());
        headers.set("X-Webhook-Event-Type", delivery.getEventType());
        headers.set("X-Webhook-Timestamp", String.valueOf(Instant.now().getEpochSecond()));
        headers.set("X-Webhook-Signature", signature);

        HttpEntity<String> request = new HttpEntity<>(delivery.getPayload(), headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    delivery.getTargetUrl(), request, String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                delivery.markDelivered(response.getStatusCodeValue());
                log.info("Webhook {} ({}) entregue com sucesso para {}",
                        delivery.getEventId(), delivery.getEventType(), delivery.getTargetUrl());
            } else {
                scheduleRetry(delivery, response.getStatusCodeValue(), "Resposta não-2xx");
            }
        } catch (HttpStatusCodeException ex) {
            scheduleRetry(delivery, ex.getRawStatusCode(), ex.getResponseBodyAsString());
        } catch (Exception ex) {
            scheduleRetry(delivery, null, ex.getMessage());
        }
        deliveryRepository.save(delivery);
    }

    private void scheduleRetry(WebhookDelivery delivery, Integer httpStatus, String error) {
        long backoffSeconds = baseDelaySeconds * (long) Math.pow(2, delivery.getAttemptCount());
        delivery.markFailedAttempt(httpStatus, error, backoffSeconds);
        log.warn("Falha ao entregar webhook {} (tentativa {}/{}): status={}, erro={}",
                delivery.getEventId(), delivery.getAttemptCount(), delivery.getMaxAttempts(), httpStatus, error);
    }

    private String serialize(WebhookEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar payload do webhook", e);
        }
    }
}
