package com.example.gateway.config;

import com.example.gateway.domain.WebhookSubscription;
import com.example.gateway.repository.WebhookSubscriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedDefaultSubscription(
            WebhookSubscriptionRepository repository,
            @Value("${webhook.default-target-url}") String defaultTargetUrl,
            @Value("${webhook.default-secret}") String defaultSecret) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new WebhookSubscription(
                        defaultTargetUrl,
                        defaultSecret,
                        "payment.approved,payment.failed,payment.refunded"
                ));
            }
        };
    }
}
