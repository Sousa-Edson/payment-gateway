package com.example.gateway.service;

import com.example.gateway.domain.Payment;
import com.example.gateway.domain.PaymentStatus;
import com.example.gateway.dto.CreatePaymentRequest;
import com.example.gateway.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final WebhookDispatcherService webhookDispatcherService;

    public PaymentService(PaymentRepository paymentRepository,
                          WebhookDispatcherService webhookDispatcherService) {
        this.paymentRepository = paymentRepository;
        this.webhookDispatcherService = webhookDispatcherService;
    }

    @Transactional
    public Payment createPayment(CreatePaymentRequest request) {
        Payment payment = new Payment(
                request.getExternalReference(),
                request.getAmount(),
                request.getPaymentMethod()
        );
        return paymentRepository.save(payment);
    }

    public List<Payment> findAll() {
        return paymentRepository.findAll();
    }

    public Payment findById(String id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pagamento não encontrado: " + id));
    }

    @Transactional
    public Payment transitionAndNotify(String paymentId, PaymentStatus targetStatus, String eventType) {
        Payment payment = findById(paymentId);
        payment.updateStatus(targetStatus);
        paymentRepository.save(payment);
        webhookDispatcherService.dispatchPaymentEvent(eventType, payment);
        return payment;
    }
}
