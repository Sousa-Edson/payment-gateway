package com.example.gateway.controller;

import com.example.gateway.domain.WebhookDelivery;
import com.example.gateway.domain.WebhookSubscription;
import com.example.gateway.dto.CreateSubscriptionRequest;
import com.example.gateway.repository.WebhookDeliveryRepository;
import com.example.gateway.repository.WebhookSubscriptionRepository;
import com.example.gateway.service.WebhookDispatcherService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookAdminController {

    private final WebhookSubscriptionRepository subscriptionRepository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final WebhookDispatcherService dispatcherService;

    public WebhookAdminController(WebhookSubscriptionRepository subscriptionRepository,
                                  WebhookDeliveryRepository deliveryRepository,
                                  WebhookDispatcherService dispatcherService) {
        this.subscriptionRepository = subscriptionRepository;
        this.deliveryRepository = deliveryRepository;
        this.dispatcherService = dispatcherService;
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public WebhookSubscription createSubscription(@Valid @RequestBody CreateSubscriptionRequest request) {
        return subscriptionRepository.save(new WebhookSubscription(
                request.getTargetUrl(),
                request.getSecret(),
                request.getEvents()
        ));
    }

    @GetMapping("/subscriptions")
    public List<WebhookSubscription> listSubscriptions() {
        return subscriptionRepository.findAll();
    }

    @GetMapping("/deliveries")
    public List<WebhookDelivery> listDeliveries() {
        return deliveryRepository.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/deliveries/{id}/retry")
    public WebhookDelivery retryDelivery(@PathVariable Long id) {
        return dispatcherService.manualRetry(id);
    }
}
