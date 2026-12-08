package com.shopflow.inventory.model;

import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private long unitPriceCents;
    private int stock;

    protected ProductEntity() {}
    public ProductEntity(String name, long unitPriceCents, int stock) { this.name = name; this.unitPriceCents = unitPriceCents; this.stock = stock; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public long getUnitPriceCents() { return unitPriceCents; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}
