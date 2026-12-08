package com.shopflow.order.web;

import com.shopflow.order.client.InventoryClient;
import com.shopflow.order.dto.ProductResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final InventoryClient inventory;
    public ProductController(InventoryClient inventory) { this.inventory = inventory; }

    /** Exposes over REST the catalog obtained through gRPC server-streaming. */
    @GetMapping
    public List<ProductResponse> list(@RequestParam(defaultValue = "false") boolean onlyInStock) {
        return inventory.listProducts(onlyInStock);
    }
}
