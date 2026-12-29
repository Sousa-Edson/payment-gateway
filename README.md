# payment-gateway

Simulador de Gateway de Pagamentos emissor de Webhooks (Spring Boot 2.7 + Java 11).

## Como executar
```powershell
mvn spring-boot:run
```
- **Porta:** `8082`
- **Console H2:** `http://localhost:8082/h2-console` (`jdbc:h2:mem:gatewaydb`, user `sa`, sem senha)

## Endpoints principais
- `POST /api/payments` — Cria cobrança (`PENDING`)
- `POST /api/payments/{id}/approve` — Aprova pagamento e dispara webhook `payment.approved`
- `POST /api/payments/{id}/fail` — Recusa pagamento e dispara webhook `payment.failed`
- `POST /api/payments/{id}/refund` — Estorna pagamento e dispara webhook `payment.refunded`
- `GET /api/webhooks/subscriptions` / `POST /api/webhooks/subscriptions` — Gerencia assinaturas
- `GET /api/webhooks/deliveries` — Lista entregas, tentativas e erros
- `POST /api/webhooks/deliveries/{id}/retry` — Reenvio manual
