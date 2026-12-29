package com.example.gateway;

import com.example.gateway.domain.DeliveryStatus;
import com.example.gateway.domain.Payment;
import com.example.gateway.domain.PaymentStatus;
import com.example.gateway.domain.WebhookDelivery;
import com.example.gateway.dto.CreatePaymentRequest;
import com.example.gateway.repository.WebhookDeliveryRepository;
import com.example.gateway.service.HmacSigner;
import com.example.gateway.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "webhook.default-target-url=http://localhost:59999/unreachable",
        "spring.task.scheduling.enabled=false"
})
class PaymentGatewayApplicationTests {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private WebhookDeliveryRepository deliveryRepository;

    @Test
    void hmacSignerGeneratesDeterministicSha256Hex() {
        String sig1 = HmacSigner.sign("{\"hello\":\"world\"}", "secret");
        String sig2 = HmacSigner.sign("{\"hello\":\"world\"}", "secret");

        assertThat(sig1).startsWith("sha256=").isEqualTo(sig2);
        assertThat(sig1).isNotEqualTo(HmacSigner.sign("{\"hello\":\"world\"}", "other"));
    }

    @Test
    void approvingPaymentCreatesWebhookDeliveryAndSchedulesRetryWhenUnreachable() {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setExternalReference("ord_test123");
        request.setAmount(new BigDecimal("149.90"));
        request.setPaymentMethod("PIX");

        Payment created = paymentService.createPayment(request);
        assertThat(created.getStatus()).isEqualTo(PaymentStatus.PENDING);

        Payment approved = paymentService.transitionAndNotify(
                created.getId(), PaymentStatus.APPROVED, "payment.approved");
        assertThat(approved.getStatus()).isEqualTo(PaymentStatus.APPROVED);

        List<WebhookDelivery> deliveries = deliveryRepository.findAllByOrderByCreatedAtDesc();
        assertThat(deliveries).isNotEmpty();
        WebhookDelivery latest = deliveries.get(0);
        assertThat(latest.getEventType()).isEqualTo("payment.approved");
        assertThat(latest.getStatus()).isEqualTo(DeliveryStatus.RETRYING);
        assertThat(latest.getAttemptCount()).isEqualTo(1);
    }
}
