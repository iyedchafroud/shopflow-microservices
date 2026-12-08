package com.shopflow.payment.service;

import com.shopflow.payment.model.PaymentEntity;
import com.shopflow.payment.repo.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class PaymentService {

    /** Becomes a SOAP Fault (Client faultcode) with the message as faultstring. */
    @SoapFault(faultCode = FaultCode.CLIENT)
    public static class InvalidPaymentException extends RuntimeException {
        public InvalidPaymentException(String m) { super(m); }
    }

    @SoapFault(faultCode = FaultCode.CLIENT)
    public static class PaymentNotFoundException extends RuntimeException {
        public PaymentNotFoundException(String id) { super("Payment " + id + " not found"); }
    }

    private final PaymentRepository repo;
    public PaymentService(PaymentRepository repo) { this.repo = repo; }

    /** Idempotent per orderId: a client-side retry never charges twice. */
    @Transactional
    public PaymentEntity process(long orderId, BigDecimal amount, String cardNumber) {
        if (amount == null || amount.signum() <= 0) throw new InvalidPaymentException("amount must be > 0");
        if (cardNumber == null || !cardNumber.matches("\\d{16}")) throw new InvalidPaymentException("card number must have 16 digits");
        return repo.findByOrderId(orderId).orElseGet(() -> repo.save(new PaymentEntity(
                UUID.randomUUID().toString(), orderId, amount,
                cardNumber.endsWith("0000") ? "DECLINED" : "APPROVED")));   // simulation rule
    }

    @Transactional(readOnly = true)
    public PaymentEntity get(String paymentId) {
        return repo.findById(paymentId).orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }
}
