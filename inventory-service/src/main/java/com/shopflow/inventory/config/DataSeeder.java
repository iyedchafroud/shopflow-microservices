package com.shopflow.inventory.config;

import com.shopflow.inventory.model.ProductEntity;
import com.shopflow.inventory.repo.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Seed data (only if the database is empty, since it is persisted on a volume). */
@Component
public class DataSeeder implements CommandLineRunner {
    private final ProductRepository repo;
    public DataSeeder(ProductRepository repo) { this.repo = repo; }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        repo.save(new ProductEntity("Laptop", 129900, 10));
        repo.save(new ProductEntity("Smartphone", 79900, 25));
        repo.save(new ProductEntity("Headphones", 5900, 50));
        repo.save(new ProductEntity("Keyboard (out of stock)", 8900, 0));
    }
}
