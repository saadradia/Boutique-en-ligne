
package com.boutique.product.service;

import com.boutique.product.entity.Product;
import com.boutique.product.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Ajouter un produit
    public Product createProduct(Product product) {
        product.setId(null);
        return productRepository.save(product);
    }

    // Afficher tous les produits
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // Rechercher un produit par son ID
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produit introuvable : " + id
                ));
    }

    // Modifier un produit
    public Product updateProduct(Long id, Product product) {

        Product existingProduct = getProductById(id);

        existingProduct.setName(product.getName());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setStock(product.getStock());

        return productRepository.save(existingProduct);
    }

    // Supprimer un produit
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        productRepository.delete(product);
    }

    // Réserver une quantité de stock
    @Transactional
    public void reserveStock(Long id, Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La quantité doit être positive"
            );
        }

        int updatedRows = productRepository.reserveStock(id, quantity);

        if (updatedRows == 0) {
            if (!productRepository.existsById(id)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produit introuvable"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock insuffisant"
            );
        }
    }

    // Libérer une quantité de stock
    @Transactional
    public void releaseStock(Long id, Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La quantité doit être positive"
            );
        }

        int updatedRows = productRepository.releaseStock(id, quantity);

        if (updatedRows == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produit introuvable"
            );
        }
    }
}
