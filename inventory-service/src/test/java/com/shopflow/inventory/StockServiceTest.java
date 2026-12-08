package com.shopflow.inventory;

import com.shopflow.inventory.model.ProductEntity;
import com.shopflow.inventory.repo.ProductRepository;
import com.shopflow.inventory.service.StockService;
import com.shopflow.inventory.service.StockService.InsufficientStockException;
import com.shopflow.inventory.service.StockService.ProductNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {
    @Mock ProductRepository repo;
    @InjectMocks StockService service;

    @Test void reserveDecreasesStock() {
        when(repo.findForUpdate(1L)).thenReturn(Optional.of(new ProductEntity("Laptop", 100, 10)));
        assertEquals(7, service.reserve(1L, 3).getStock());
    }
    @Test void reserveFailsWhenStockInsufficient() {
        when(repo.findForUpdate(1L)).thenReturn(Optional.of(new ProductEntity("Laptop", 100, 2)));
        assertThrows(InsufficientStockException.class, () -> service.reserve(1L, 3));
    }
    @Test void reserveFailsWhenProductUnknown() {
        when(repo.findForUpdate(9L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> service.reserve(9L, 1));
    }
    @Test void releaseIncreasesStock() {
        when(repo.findForUpdate(1L)).thenReturn(Optional.of(new ProductEntity("Laptop", 100, 2)));
        assertEquals(5, service.release(1L, 3).getStock());
    }
    @Test void rejectsNonPositiveQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.reserve(1L, 0));
    }
}
