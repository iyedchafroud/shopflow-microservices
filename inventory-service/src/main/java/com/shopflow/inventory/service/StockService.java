package com.shopflow.inventory.service;

import com.shopflow.inventory.model.ProductEntity;
import com.shopflow.inventory.repo.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StockService {

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(long id) { super("Product " + id + " not found"); }
    }
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(long id, int available, int requested) {
            super("Insufficient stock for product " + id + ": available=" + available + ", requested=" + requested);
        }
    }

    private final ProductRepository repo;

    public StockService(ProductRepository repo) { this.repo = repo; }

    @Transactional
    public ProductEntity reserve(long productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
        ProductEntity p = repo.findForUpdate(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        if (p.getStock() < quantity) throw new InsufficientStockException(productId, p.getStock(), quantity);
        p.setStock(p.getStock() - quantity);
        return p;
    }

    @Transactional
    public ProductEntity release(long productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
        ProductEntity p = repo.findForUpdate(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        p.setStock(p.getStock() + quantity);
        return p;
    }

    @Transactional(readOnly = true)
    public List<ProductEntity> list(boolean onlyInStock) {
        return repo.findAll().stream().filter(p -> !onlyInStock || p.getStock() > 0).toList();
    }
}
