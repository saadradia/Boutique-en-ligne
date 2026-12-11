package com.boutique.order.service;

import com.boutique.order.client.CustomerClient;
import com.boutique.order.client.ProductClient;
import com.boutique.order.dto.CustomerResponse;
import com.boutique.order.dto.OrderRequest;
import com.boutique.order.dto.ProductResponse;
import com.boutique.order.entity.Order;
import com.boutique.order.entity.OrderStatus;
import com.boutique.order.repository.OrderRepository;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock CustomerClient customerClient;
    @Mock ProductClient productClient;

    OrderService service;
    OrderRequest request;

    @BeforeEach
    void setUp() {
        service = new OrderService(orderRepository, customerClient, productClient);

        request = new OrderRequest();
        request.setCustomerId(1L);
        request.setProductId(1L);
        request.setQuantity(2);

        ProductResponse product = new ProductResponse();
        product.setId(1L);
        product.setPrice(100.0);
        product.setStock(10);
        when(customerClient.getCustomerById(1L)).thenReturn(new CustomerResponse());
        when(productClient.getProductById(1L)).thenReturn(product);
    }

    private static FeignException.Conflict conflict() {
        Request req = Request.create(Request.HttpMethod.PUT, "/products/1/reserve",
                Map.<String, Collection<String>>of(), null, StandardCharsets.UTF_8, null);
        return new FeignException.Conflict("stock insuffisant", req, null, null);
    }

    @Test
    void commandeConfirmeeQuandToutReussit() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.createOrder(request);

        assertEquals(OrderStatus.CONFIRMED, result.getStatus());
        assertEquals(200.0, result.getTotalPrice());
        verify(productClient).reserveStock(1L, 2);
        verify(productClient, never()).releaseStock(any(), any());
    }

    @Test
    void commandeNonConfirmeeSiReservationRefusee() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(conflict()).when(productClient).reserveStock(1L, 2);

        assertThrows(ResponseStatusException.class, () -> service.createOrder(request));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, atLeastOnce()).save(captor.capture());
        assertEquals(OrderStatus.CANCELLED, captor.getValue().getStatus());
    }

    @Test
    void stockRestitueSiLaConfirmationEchoue() {
        // 1er save (PENDING) OK ; 2e save (CONFIRMED) et suivants -> panne base de données
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(inv -> inv.getArgument(0))
                .thenThrow(new RuntimeException("DB indisponible"));

        assertThrows(ResponseStatusException.class, () -> service.createOrder(request));

        verify(productClient).reserveStock(1L, 2);
        verify(productClient).releaseStock(1L, 2); // compensation
    }

    @Test
    void refusSiClientInjoignable() {
        when(customerClient.getCustomerById(1L)).thenThrow(new RuntimeException("no instance"));

        assertThrows(ResponseStatusException.class, () -> service.createOrder(request));

        verify(productClient, never()).reserveStock(any(), any());
        verify(orderRepository, never()).save(any());
    }
}
