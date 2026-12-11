package com.boutique.order.client;

import com.boutique.order.dto.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "product-service")
public interface ProductClient {

    @GetMapping("/products/{id}")
    ProductResponse getProductById(@PathVariable("id") Long id);

    @PutMapping("/products/{id}/reserve")
    void reserveStock(@PathVariable("id") Long id,
                      @RequestParam("quantity") Integer quantity);

    @PutMapping("/products/{id}/release")
    void releaseStock(@PathVariable("id") Long id,
                      @RequestParam("quantity") Integer quantity);

    // Sert à démontrer la répartition de charge (renvoie l'instance qui a répondu)
    @GetMapping("/products/instance")
    Map<String, String> instanceInfo();
}
