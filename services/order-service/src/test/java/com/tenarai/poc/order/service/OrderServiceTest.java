
package com.tenarai.poc.order.service;

import com.tenarai.poc.order.client.ProductServiceClient;
import com.tenarai.poc.order.dto.request.CreateOrderRequest;
import com.tenarai.poc.order.dto.request.OrderItemRequest;
import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.entity.Order;
import com.tenarai.poc.order.entity.OrderStatus;
import com.tenarai.poc.order.exception.*;
import com.tenarai.poc.order.repository.OrderRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import com.tenarai.poc.order.client.ProductServiceAccess;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @Mock
    private OrderNumberGenerator orderNumberGenerator;

    @Mock
    private ProductServiceAccess productServiceAccess;

    @InjectMocks
    private OrderService orderService;

    private ProductResponse product;

    @BeforeEach
    void setUp() {
        product = new ProductResponse();
        product.setId(1L);
        product.setName("Laptop");
        product.setPrice(new BigDecimal("50000.00"));
        product.setStockQuantity(10);
        product.setActive(true);
    }

    private CreateOrderRequest createRequest(Long productId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(item));

        return request;
    }

    @Test
    void createOrderSuccessfully() {
        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");
        when(productServiceAccess.getProductById(1L)).thenReturn(product);
        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = orderService.createOrder(
                createRequest(1L, 2),
                "customer@example.com"
        );

        assertEquals("customer@example.com", response.getCustomerEmail());
        assertEquals("ORD-TEST123456", response.getOrderNumber());
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(new BigDecimal("100000.00"), response.getTotalAmount());
        assertEquals(1, response.getItems().size());

        verify(orderRepository).saveAndFlush(any(Order.class));
    }

    @Test
    void createOrderCalculatesMultipleProductTotals() {
        ProductResponse secondProduct = new ProductResponse();
        secondProduct.setId(2L);
        secondProduct.setName("Mouse");
        secondProduct.setPrice(new BigDecimal("500.00"));
        secondProduct.setStockQuantity(20);
        secondProduct.setActive(true);

        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(
                createItem(1L, 2),
                createItem(2L, 3)
        ));

        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");
        when(productServiceAccess.getProductById(1L)).thenReturn(product);
        when(productServiceAccess.getProductById(2L)).thenReturn(secondProduct);
        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = orderService.createOrder(request, "customer@example.com");

        assertEquals(new BigDecimal("101500.00"), response.getTotalAmount());
        assertEquals(2, response.getItems().size());
    }

    private OrderItemRequest createItem(Long productId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);
        return item;
    }

    @Test
    void createOrderRejectsDuplicateProducts() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(
                createItem(1L, 1),
                createItem(1L, 2)
        ));

        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");
        when(productServiceAccess.getProductById(1L)).thenReturn(product);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(request, "customer@example.com")
        );

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrderRejectsInactiveProduct() {
        product.setActive(false);

        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");
        when(productServiceAccess.getProductById(1L)).thenReturn(product);

        assertThrows(
                ProductUnavailableException.class,
                () -> orderService.createOrder(
                        createRequest(1L, 1),
                        "customer@example.com"
                )
        );
    }

    @Test
    void createOrderRejectsInsufficientStock() {
        product.setStockQuantity(1);

        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");
        when(productServiceAccess.getProductById(1L)).thenReturn(product);

        assertThrows(
                InsufficientStockException.class,
                () -> orderService.createOrder(
                        createRequest(1L, 2),
                        "customer@example.com"
                )
        );
    }

    @Test
    void createOrderHandlesProductServiceFailure() {
        when(orderNumberGenerator.generate()).thenReturn("ORD-TEST123456");

        when(productServiceAccess.getProductById(1L))
                .thenThrow(new ProductServiceException(
                        "Product Service is temporarily unavailable.",
                        new RuntimeException("Simulated Product Service failure")
                ));

        assertThrows(
                ProductServiceException.class,
                () -> orderService.createOrder(
                        createRequest(1L, 1),
                        "customer@example.com"
                )
        );
    }

    @Test
    void getMyOrdersReturnsCustomerOrders() {
        Order order = new Order();
        order.setOrderNumber("ORD-TEST123456");
        order.setCustomerEmail("customer@example.com");
        order.setTotalAmount(new BigDecimal("100000.00"));
        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.findAllByCustomerEmailOrderByCreatedAtDesc(
                "customer@example.com"
        )).thenReturn(List.of(order));

        var response = orderService.getMyOrders("customer@example.com");

        assertEquals(1, response.size());
        assertEquals("customer@example.com", response.get(0).getCustomerEmail());
    }

    @Test
    void getOrderByIdRejectsAnotherCustomersOrder() {
        when(orderRepository.findByIdAndCustomerEmail(
                1L,
                "another@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.getOrderById(1L, "another@example.com")
        );
    }

    @Test
    void updateOrderStatusSuccessfully() {
        Order order = new Order();
        order.setOrderNumber("ORD-TEST123456");
        order.setCustomerEmail("customer@example.com");
        order.setTotalAmount(new BigDecimal("100000.00"));
        order.setStatus(OrderStatus.PENDING);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = orderService.updateOrderStatus(
                1L,
                OrderStatus.CONFIRMED
        );

        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
    }

    @Test
    void updateOrderStatusRejectsInvalidTransition() {
        Order order = new Order();
        order.setStatus(OrderStatus.CONFIRMED);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderStatusTransitionException.class,
                () -> orderService.updateOrderStatus(1L, OrderStatus.DELIVERED)
        );

        verify(orderRepository, never()).save(any(Order.class));
    }
}
