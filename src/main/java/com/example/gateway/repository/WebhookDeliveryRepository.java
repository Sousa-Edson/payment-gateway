package com.example.gateway.repository;

import com.example.gateway.domain.DeliveryStatus;
import com.example.gateway.domain.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {
    List<WebhookDelivery> findByStatusAndNextRetryAtBefore(DeliveryStatus status, Instant now);
    List<WebhookDelivery> findAllByOrderByCreatedAtDesc();
}
