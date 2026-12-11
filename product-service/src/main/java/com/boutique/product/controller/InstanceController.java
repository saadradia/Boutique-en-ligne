
package com.boutique.product.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Indique quelle instance a répondu : sert à démontrer Spring Cloud LoadBalancer. */
@RestController
@RequestMapping("/products")
public class InstanceController {

    @Value("${spring.application.name}")
    private String appName;

    @Value("${server.port}")
    private String port;

    @GetMapping("/instance")
    public Map<String, String> instance() {
        return Map.of("service", appName, "port", port);
    }
}
