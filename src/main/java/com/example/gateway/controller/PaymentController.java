package com.example.gateway.controller;

import com.example.gateway.domain.Payment;
import com.example.gateway.domain.PaymentStatus;
import com.example.gateway.dto.CreatePaymentRequest;
import com.example.gateway.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment create(@Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.createPayment(request);
    }

    @GetMapping
    public List<Payment> list() {
        return paymentService.findAll();
    }

    @GetMapping("/{id}")
    public Payment getById(@PathVariable String id) {
        return paymentService.findById(id);
    }

    @PostMapping("/{id}/approve")
    public Payment approve(@PathVariable String id) {
        return paymentService.transitionAndNotify(id, PaymentStatus.APPROVED, "payment.approved");
    }

    @PostMapping("/{id}/fail")
    public Payment fail(@PathVariable String id) {
        return paymentService.transitionAndNotify(id, PaymentStatus.FAILED, "payment.failed");
    }

    @PostMapping("/{id}/refund")
    public Payment refund(@PathVariable String id) {
        return paymentService.transitionAndNotify(id, PaymentStatus.REFUNDED, "payment.refunded");
    }
}
