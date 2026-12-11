
package com.boutique.product.controller;

import com.boutique.product.entity.Product;
import com.boutique.product.service.ProductService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Ajouter un produit
    @PostMapping
    public ResponseEntity<Product> createProduct(
            @Valid @RequestBody Product product) {

        Product savedProduct = productService.createProduct(product);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(savedProduct);
    }

    // Afficher tous les produits
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    // Afficher un produit par ID
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productService.getProductById(id)
        );
    }

    // Modifier un produit
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody Product product) {

        return ResponseEntity.ok(
                productService.updateProduct(id, product)
        );
    }

    // Supprimer un produit
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }

    // Réserver le stock
    @PutMapping("/{id}/reserve")
    public ResponseEntity<String> reserveStock(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        productService.reserveStock(id, quantity);

        return ResponseEntity.ok("Stock réservé avec succès");
    }

    // Libérer le stock
    @PutMapping("/{id}/release")
    public ResponseEntity<String> releaseStock(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        productService.releaseStock(id, quantity);

        return ResponseEntity.ok("Stock libéré avec succès");
    }
}
