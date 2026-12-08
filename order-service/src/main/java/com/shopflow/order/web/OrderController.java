package com.shopflow.order.web;

import com.shopflow.order.domain.OrderStatus;
import com.shopflow.order.dto.CreateOrderRequest;
import com.shopflow.order.dto.OrderResponse;
import com.shopflow.order.dto.UpdateOrderRequest;
import com.shopflow.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse created = OrderResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/v1/orders/" + created.id())).body(created);   // 201 + Location
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable long id) { return OrderResponse.from(service.get(id)); }

    @GetMapping
    public List<OrderResponse> list(@RequestParam(required = false) OrderStatus status) {
        return service.list(status).stream().map(OrderResponse::from).toList();
    }

    @PutMapping("/{id}")
    public OrderResponse update(@PathVariable long id, @Valid @RequestBody UpdateOrderRequest request) {
        return OrderResponse.from(service.updateCustomer(id, request.customerName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable long id) {
        service.cancel(id);
        return ResponseEntity.noContent().build();                                                      // 204
    }
}
