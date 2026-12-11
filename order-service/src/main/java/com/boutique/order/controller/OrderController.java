package com.boutique.order.controller;

import com.boutique.order.client.ProductClient;
import com.boutique.order.dto.OrderRequest;
import com.boutique.order.entity.Order;
import com.boutique.order.service.OrderService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ProductClient productClient;

    public OrderController(OrderService orderService, ProductClient productClient) {
        this.orderService = orderService;
        this.productClient = productClient;
    }

    @PostMapping
    public ResponseEntity<Order> createOrder(@Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    // Annulation d'une commande confirmée : le stock est restitué
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Order> cancelOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    // Démonstration Spring Cloud LoadBalancer : N appels -> instances de product-service sollicitées
    @GetMapping("/lb-test")
    public ResponseEntity<List<Map<String, String>>> loadBalancerTest(
            @RequestParam(defaultValue = "6") int calls) {
        List<Map<String, String>> result = new java.util.ArrayList<>();
        for (int i = 1; i <= Math.min(calls, 50); i++) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("appel", String.valueOf(i));
            row.putAll(productClient.instanceInfo());
            result.add(row);
        }
        return ResponseEntity.ok(result);
    }
}
