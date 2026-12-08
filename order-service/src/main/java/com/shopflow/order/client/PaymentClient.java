package com.shopflow.order.client;

import com.shopflow.order.exception.BusinessException;
import com.shopflow.order.exception.ServiceUnavailableException;
import com.shopflow.order.soap.gen.ProcessPaymentRequest;
import com.shopflow.order.soap.gen.ProcessPaymentResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.math.BigDecimal;

/**
 * SOAP client (WebServiceTemplate) for payment-service.
 * Retry with exponential backoff (safe: payment is idempotent per orderId),
 * then circuit breaker, then FALLBACK -> PENDING status (the order is accepted, the payment will be replayed).
 */
@Component
public class PaymentClient {
    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);
    private final WebServiceTemplate template;

    public PaymentClient(WebServiceTemplate paymentWebServiceTemplate) { this.template = paymentWebServiceTemplate; }

    @CircuitBreaker(name = "payment")
    @Retry(name = "payment", fallbackMethod = "chargeFallback")
    public PaymentResult charge(long orderId, BigDecimal amount, String cardNumber) {
        ProcessPaymentRequest req = new ProcessPaymentRequest();
        req.setOrderId(orderId);
        req.setAmount(amount);
        req.setCardNumber(cardNumber);
        try {
            ProcessPaymentResponse r = (ProcessPaymentResponse) template.marshalSendAndReceive(req);
            return new PaymentResult(r.getPaymentId(), r.getStatus());
        } catch (SoapFaultClientException e) {                       // SOAP Fault = business error on the partner side
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "Payment rejected (SOAP Fault): " + e.getFaultStringOrReason());
        } catch (WebServiceClientException e) {                      // timeout, connection refused...
            throw new ServiceUnavailableException("payment-service unavailable", e);
        }
    }

    @SuppressWarnings("unused")
    public PaymentResult chargeFallback(long orderId, BigDecimal amount, String cardNumber, Throwable t) {
        if (t instanceof BusinessException b) throw b;
        log.warn("Payment fallback for order {} -> PENDING ({})", orderId, t.toString());
        return new PaymentResult(null, "PENDING");
    }
}
