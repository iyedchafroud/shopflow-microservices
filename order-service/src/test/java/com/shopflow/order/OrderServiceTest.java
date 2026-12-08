package com.shopflow.order;

import com.shopflow.order.client.InventoryClient;
import com.shopflow.order.client.PaymentClient;
import com.shopflow.order.client.PaymentResult;
import com.shopflow.order.client.ReservedItem;
import com.shopflow.order.domain.Order;
import com.shopflow.order.domain.OrderStatus;
import com.shopflow.order.dto.CreateOrderRequest;
import com.shopflow.order.exception.BusinessException;
import com.shopflow.order.repo.OrderRepository;
import com.shopflow.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock OrderRepository repo;
    @Mock InventoryClient inventory;
    @Mock PaymentClient payment;
    OrderService service;
    final CreateOrderRequest request = new CreateOrderRequest("Alice", 1L, 2, "4111111111111111");

    @BeforeEach void setUp() {
        service = new OrderService(repo, inventory, payment);
        lenient().when(repo.save(any(Order.class))).thenAnswer(i -> {
            Order o = i.getArgument(0);
            if (o.getId() == null) o.setId(1L);
            return o;
        });
        lenient().when(inventory.reserve(1L, 2)).thenReturn(new ReservedItem(1L, "Laptop", 1000, 8));
    }

    @Test void approvedPaymentConfirmsOrderAndComputesTotal() {
        when(payment.charge(eq(1L), any(), anyString())).thenReturn(new PaymentResult("p1", "APPROVED"));
        Order o = service.create(request);
        assertEquals(OrderStatus.CONFIRMED, o.getStatus());
        assertEquals(new BigDecimal("20.00"), o.getTotalAmount());
    }
    @Test void declinedPaymentReleasesStock() {
        when(payment.charge(eq(1L), any(), anyString())).thenReturn(new PaymentResult("p1", "DECLINED"));
        assertEquals(OrderStatus.PAYMENT_DECLINED, service.create(request).getStatus());
        verify(inventory).release(1L, 2);
    }
    @Test void paymentFallbackLeavesOrderPending() {
        when(payment.charge(eq(1L), any(), anyString())).thenReturn(new PaymentResult(null, "PENDING"));
        assertEquals(OrderStatus.PENDING_PAYMENT, service.create(request).getStatus());
        verify(inventory, never()).release(anyLong(), anyInt());
    }
    @Test void soapFaultReleasesStockAndPropagates() {
        when(payment.charge(eq(1L), any(), anyString())).thenThrow(new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "fault"));
        assertThrows(BusinessException.class, () -> service.create(request));
        verify(inventory).release(1L, 2);
    }
    @Test void cancelReleasesStock() {
        Order o = new Order(); o.setId(5L); o.setProductId(1L); o.setQuantity(2); o.setStatus(OrderStatus.CONFIRMED);
        when(repo.findById(5L)).thenReturn(Optional.of(o));
        service.cancel(5L);
        assertEquals(OrderStatus.CANCELLED, o.getStatus());
        verify(inventory).release(1L, 2);
    }
    @Test void unknownOrderIsNotFound() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(BusinessException.class, () -> service.get(9L)).getStatus());
    }
}
