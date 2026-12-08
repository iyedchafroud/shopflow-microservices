package com.shopflow.payment.endpoint;

import com.shopflow.payment.model.PaymentEntity;
import com.shopflow.payment.service.PaymentService;
import com.shopflow.payment.soap.gen.GetPaymentStatusRequest;
import com.shopflow.payment.soap.gen.GetPaymentStatusResponse;
import com.shopflow.payment.soap.gen.ProcessPaymentRequest;
import com.shopflow.payment.soap.gen.ProcessPaymentResponse;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class PaymentEndpoint {
    private static final String NS = "http://shopflow.example.com/payments";
    private final PaymentService service;

    public PaymentEndpoint(PaymentService service) { this.service = service; }

    @PayloadRoot(namespace = NS, localPart = "ProcessPaymentRequest")
    @ResponsePayload
    public ProcessPaymentResponse processPayment(@RequestPayload ProcessPaymentRequest request) {
        PaymentEntity p = service.process(request.getOrderId(), request.getAmount(), request.getCardNumber());
        ProcessPaymentResponse r = new ProcessPaymentResponse();
        r.setPaymentId(p.getId());
        r.setStatus(p.getStatus());
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "GetPaymentStatusRequest")
    @ResponsePayload
    public GetPaymentStatusResponse getPaymentStatus(@RequestPayload GetPaymentStatusRequest request) {
        PaymentEntity p = service.get(request.getPaymentId());
        GetPaymentStatusResponse r = new GetPaymentStatusResponse();
        r.setPaymentId(p.getId());
        r.setOrderId(p.getOrderId());
        r.setStatus(p.getStatus());
        return r;
    }
}
