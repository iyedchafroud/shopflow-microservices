package com.shopflow.order.service;

import com.shopflow.order.client.InventoryClient;
import com.shopflow.order.client.PaymentClient;
import com.shopflow.order.client.PaymentResult;
import com.shopflow.order.client.ReservedItem;
import com.shopflow.order.domain.Order;
import com.shopflow.order.domain.OrderStatus;
import com.shopflow.order.dto.CreateOrderRequest;
import com.shopflow.order.exception.BusinessException;
import com.shopflow.order.repo.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Orchestration: gRPC (stock reservation) then SOAP (payment). No DB transaction is held during remote calls. */
@Service
public class OrderService {
    private final OrderRepository repo;
    private final InventoryClient inventory;
    private final PaymentClient payment;

    public OrderService(OrderRepository repo, InventoryClient inventory, PaymentClient payment) {
        this.repo = repo; this.inventory = inventory; this.payment = payment;
    }

    public Order create(CreateOrderRequest r) {
        ReservedItem item = inventory.reserve(r.productId(), r.quantity());                 // appel 1 : gRPC
        BigDecimal total = BigDecimal.valueOf(item.unitPriceCents(), 2).multiply(BigDecimal.valueOf(r.quantity()));

        Order o = new Order();
        o.setCustomerName(r.customerName());
        o.setProductId(r.productId());
        o.setQuantity(r.quantity());
        o.setTotalAmount(total);
        o.setStatus(OrderStatus.CREATED);
        o = repo.save(o);

        PaymentResult pay;
        try {
            pay = payment.charge(o.getId(), total, r.cardNumber());                         // appel 2 : SOAP
        } catch (BusinessException e) {                                                     // SOAP Fault: compensate
            o.setStatus(OrderStatus.PAYMENT_DECLINED);
            repo.save(o);
            inventory.release(o.getProductId(), o.getQuantity());
            throw e;
        }
        switch (pay.status()) {
            case "APPROVED" -> { o.setStatus(OrderStatus.CONFIRMED); o.setPaymentId(pay.paymentId()); }
            case "DECLINED" -> {
                o.setStatus(OrderStatus.PAYMENT_DECLINED);
                o.setPaymentId(pay.paymentId());
                inventory.release(o.getProductId(), o.getQuantity());
            }
            default -> o.setStatus(OrderStatus.PENDING_PAYMENT);                            // fallback: payment unavailable
        }
        return repo.save(o);
    }

    public Order get(long id) {
        return repo.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Order " + id + " not found"));
    }

    public List<Order> list(OrderStatus status) { return status == null ? repo.findAll() : repo.findByStatus(status); }

    public Order updateCustomer(long id, String customerName) {
        Order o = get(id);
        o.setCustomerName(customerName);
        return repo.save(o);
    }

    public void cancel(long id) {
        Order o = get(id);
        if (o.getStatus() == OrderStatus.CANCELLED || o.getStatus() == OrderStatus.PAYMENT_DECLINED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Order " + id + " is already " + o.getStatus());
        }
        inventory.release(o.getProductId(), o.getQuantity());
        o.setStatus(OrderStatus.CANCELLED);
        repo.save(o);
    }
}
