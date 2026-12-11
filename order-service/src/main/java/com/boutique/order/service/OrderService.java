package com.boutique.order.service;

import com.boutique.order.client.CustomerClient;
import com.boutique.order.client.ProductClient;
import com.boutique.order.dto.OrderRequest;
import com.boutique.order.dto.ProductResponse;
import com.boutique.order.entity.Order;
import com.boutique.order.entity.OrderStatus;
import com.boutique.order.repository.OrderRepository;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Orchestration de la création d'une commande (saga simplifiée, par compensation).
 *
 * Remarque : volontairement SANS @Transactional global. Une transaction locale ne couvre pas
 * les appels HTTP vers les autres services ; chaque étape est donc enregistrée séparément et
 * les échecs sont compensés explicitement.
 *
 *  1. vérifier le client            (customer-service)
 *  2. vérifier le produit/le stock  (product-service)
 *  3. enregistrer la commande en PENDING
 *  4. réserver le stock             (product-service, mise à jour atomique)
 *  5. passer la commande en CONFIRMED
 *     - si 4 échoue            -> commande CANCELLED, aucune confirmation
 *     - si 5 échoue (après 4)  -> compensation : libération du stock
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final CustomerClient customerClient;
    private final ProductClient productClient;

    public OrderService(OrderRepository orderRepository,
                        CustomerClient customerClient,
                        ProductClient productClient) {
        this.orderRepository = orderRepository;
        this.customerClient = customerClient;
        this.productClient = productClient;
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Commande introuvable : " + id));
    }

    public Order createOrder(OrderRequest request) {

        // 1. Vérification du client
        try {
            customerClient.getCustomerById(request.getCustomerId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Client introuvable : " + request.getCustomerId());
        } catch (RuntimeException e) {
            log.error("customer-service injoignable", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "customer-service indisponible, commande refusée");
        }

        // 2. Vérification du produit et pré-contrôle du stock
        ProductResponse product;
        try {
            product = productClient.getProductById(request.getProductId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Produit introuvable : " + request.getProductId());
        } catch (RuntimeException e) {
            log.error("product-service injoignable", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "product-service indisponible, commande refusée");
        }
        if (product.getStock() == null || product.getStock() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuffisant");
        }

        // 3. Enregistrement en PENDING (trace de la tentative)
        Order order = new Order();
        order.setCustomerId(request.getCustomerId());
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setTotalPrice(product.getPrice() * request.getQuantity());
        order.setStatus(OrderStatus.PENDING);
        order = orderRepository.save(order);

        // 4. Réservation atomique du stock (le contrôle définitif est fait côté product-service)
        try {
            productClient.reserveStock(request.getProductId(), request.getQuantity());
        } catch (FeignException.Conflict e) {
            markCancelled(order, "Stock insuffisant");
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuffisant");
        } catch (FeignException.NotFound e) {
            markCancelled(order, "Produit introuvable");
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable");
        } catch (RuntimeException e) {
            log.error("Échec de la réservation de stock", e);
            markCancelled(order, "Réservation du stock impossible (product-service indisponible)");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Réservation du stock impossible, commande non confirmée");
        }

        // 5. Confirmation ; en cas d'échec, compensation (libération du stock)
        try {
            order.setStatus(OrderStatus.CONFIRMED);
            return orderRepository.save(order);
        } catch (RuntimeException e) {
            log.error("Échec de la confirmation, compensation du stock", e);
            compensateStock(request.getProductId(), request.getQuantity());
            markCancelled(order, "Échec de l'enregistrement de la confirmation");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Commande non confirmée : stock restitué");
        }
    }

    /** Annulation d'une commande CONFIRMED : le stock est d'abord restitué, puis le statut mis à jour. */
    public Order cancelOrder(Long id) {
        Order order = getOrderById(id);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une commande CONFIRMED peut être annulée (statut actuel : " + order.getStatus() + ")");
        }
        try {
            productClient.releaseStock(order.getProductId(), order.getQuantity());
        } catch (RuntimeException e) {
            log.error("Échec de la libération du stock", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Annulation impossible : product-service indisponible");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setFailureReason("Annulée par le client");
        return orderRepository.save(order);
    }

    private void markCancelled(Order order, String reason) {
        try {
            order.setStatus(OrderStatus.CANCELLED);
            order.setFailureReason(reason);
            orderRepository.save(order);
        } catch (RuntimeException e) {
            log.error("Impossible d'enregistrer l'annulation de la commande {}", order.getId(), e);
        }
    }

    private void compensateStock(Long productId, Integer quantity) {
        try {
            productClient.releaseStock(productId, quantity);
        } catch (RuntimeException e) {
            // Cas résiduel : nécessite une reprise (job de réconciliation / outbox)
            log.error("COMPENSATION ÉCHOUÉE : stock produit {} (quantité {}) à restituer manuellement",
                    productId, quantity, e);
        }
    }
}
