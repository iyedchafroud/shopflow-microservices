package com.shopflow.payment;

import com.shopflow.payment.model.PaymentEntity;
import com.shopflow.payment.repo.PaymentRepository;
import com.shopflow.payment.service.PaymentService;
import com.shopflow.payment.service.PaymentService.InvalidPaymentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock PaymentRepository repo;
    @InjectMocks PaymentService service;

    @Test void approvesNormalCard() {
        when(repo.findByOrderId(1L)).thenReturn(Optional.empty());
        when(repo.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("APPROVED", service.process(1L, BigDecimal.TEN, "4111111111111111").getStatus());
    }
    @Test void declinesCardEndingWith0000() {
        when(repo.findByOrderId(2L)).thenReturn(Optional.empty());
        when(repo.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("DECLINED", service.process(2L, BigDecimal.TEN, "4111111111110000").getStatus());
    }
    @Test void isIdempotentPerOrder() {
        PaymentEntity existing = new PaymentEntity("p1", 3L, BigDecimal.TEN, "APPROVED");
        when(repo.findByOrderId(3L)).thenReturn(Optional.of(existing));
        assertSame(existing, service.process(3L, BigDecimal.TEN, "4111111111111111"));
        verify(repo, never()).save(any());
    }
    @Test void rejectsInvalidAmount() {
        assertThrows(InvalidPaymentException.class, () -> service.process(4L, BigDecimal.ZERO, "4111111111111111"));
    }
}
