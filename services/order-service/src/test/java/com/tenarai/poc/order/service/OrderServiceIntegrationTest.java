
package com.tenarai.poc.order.service;

import com.tenarai.poc.order.client.ProductServiceAccess;
import com.tenarai.poc.order.client.ProductServiceClient;
import com.tenarai.poc.order.dto.request.CreateOrderRequest;
import com.tenarai.poc.order.dto.request.OrderItemRequest;
import com.tenarai.poc.order.dto.request.StockReservationRequest;
import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.entity.Order;
import com.tenarai.poc.order.entity.OrderStatus;
import com.tenarai.poc.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:order-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import(OrderService.class)
class OrderServiceIntegrationTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @MockitoBean
    private ProductServiceClient productServiceClient;

    @MockitoBean
    private ProductServiceAccess productServiceAccess;

    @MockitoBean
    private OrderNumberGenerator orderNumberGenerator;

    @Test
    void shouldCreateAndPersistOrderWithItems() {

        ProductResponse product = createProduct(
                1L, "Laptop", "50000.00", 10
        );

        when(orderNumberGenerator.generate())
                .thenReturn("ORD-INTEGRATION001");

        when(productServiceAccess.getProductById(1L))
                .thenReturn(product);

        Order orderResponse = null;

        var response = orderService.createOrder(
                createRequest(
                        createItem(1L, 2)
                ),
                "customer@example.com"
        );

        assertThat(response.getOrderNumber())
                .isEqualTo("ORD-INTEGRATION001");

        assertThat(response.getCustomerEmail())
                .isEqualTo("customer@example.com");

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.PENDING);

        assertThat(response.getTotalAmount())
                .isEqualByComparingTo("100000.00");

        assertThat(response.getItems()).hasSize(1);

        var savedOrder = orderRepository
                .findByOrderNumber("ORD-INTEGRATION001")
                .orElseThrow();

        assertThat(savedOrder.getId()).isNotNull();
        assertThat(savedOrder.getCreatedAt()).isNotNull();
        assertThat(savedOrder.getUpdatedAt()).isNotNull();

        assertThat(savedOrder.getItems()).hasSize(1);

        var savedItem = savedOrder.getItems().get(0);

        assertThat(savedItem.getProductId()).isEqualTo(1L);
        assertThat(savedItem.getProductName()).isEqualTo("Laptop");
        assertThat(savedItem.getUnitPrice())
                .isEqualByComparingTo("50000.00");
        assertThat(savedItem.getQuantity()).isEqualTo(2);
        assertThat(savedItem.getSubtotal())
                .isEqualByComparingTo("100000.00");

        verify(productServiceClient).reserveStock(
                eq(1L),
                any(StockReservationRequest.class)
        );

        verify(productServiceClient, never()).releaseStock(
                anyLong(),
                any(StockReservationRequest.class)
        );
    }

    @Test
    void shouldCompensatePreviousReservationWhenLaterReservationFails() {

        ProductResponse laptop = createProduct(
                1L, "Laptop", "50000.00", 10
        );

        ProductResponse mouse = createProduct(
                2L, "Mouse", "500.00", 20
        );

        when(orderNumberGenerator.generate())
                .thenReturn("ORD-INTEGRATION002");

        when(productServiceAccess.getProductById(1L))
                .thenReturn(laptop);

        when(productServiceAccess.getProductById(2L))
                .thenReturn(mouse);

        // First reservation succeeds; second reservation fails.
        doThrow(new RuntimeException("Simulated reservation failure"))
                .when(productServiceClient)
                .reserveStock(
                        eq(2L),
                        any(StockReservationRequest.class)
                );

        CreateOrderRequest request = createRequest(
                createItem(1L, 2),
                createItem(2L, 3)
        );

        assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(
                        request,
                        "customer@example.com"
                )
        );

        // First product reservation must be compensated.
        verify(productServiceClient).reserveStock(
                eq(1L),
                any(StockReservationRequest.class)
        );

        verify(productServiceClient).reserveStock(
                eq(2L),
                any(StockReservationRequest.class)
        );

        verify(productServiceClient).releaseStock(
                eq(1L),
                any(StockReservationRequest.class)
        );

        // Failed reservation is not recorded as successful.
        verify(productServiceClient, never()).releaseStock(
                eq(2L),
                any(StockReservationRequest.class)
        );

        // The failed order must not be persisted.
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void shouldNotPersistOrderWhenProductIsUnavailable() {

        ProductResponse product = createProduct(
                1L, "Laptop", "50000.00", 10
        );

        product.setActive(false);

        when(orderNumberGenerator.generate())
                .thenReturn("ORD-INTEGRATION003");

        when(productServiceAccess.getProductById(1L))
                .thenReturn(product);

        assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(
                        createRequest(createItem(1L, 1)),
                        "customer@example.com"
                )
        );

        assertThat(orderRepository.count()).isZero();

        verify(productServiceClient, never()).reserveStock(
                anyLong(),
                any(StockReservationRequest.class)
        );
    }

    private ProductResponse createProduct(
            Long id,
            String name,
            String price,
            int stockQuantity
    ) {
        ProductResponse product = new ProductResponse();

        product.setId(id);
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setStockQuantity(stockQuantity);
        product.setActive(true);

        return product;
    }

    private OrderItemRequest createItem(Long productId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();

        item.setProductId(productId);
        item.setQuantity(quantity);

        return item;
    }

    private CreateOrderRequest createRequest(
            OrderItemRequest... items
    ) {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(items));

        return request;
    }
}
