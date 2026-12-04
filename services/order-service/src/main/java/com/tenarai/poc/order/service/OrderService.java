package com.tenarai.poc.order.service;

import com.tenarai.poc.order.client.ProductServiceAccess;
import com.tenarai.poc.order.client.ProductServiceClient;
import com.tenarai.poc.order.dto.request.CreateOrderRequest;
import com.tenarai.poc.order.dto.request.OrderItemRequest;
import com.tenarai.poc.order.dto.response.OrderItemResponse;
import com.tenarai.poc.order.dto.response.OrderResponse;
import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.entity.Order;
import com.tenarai.poc.order.entity.OrderItem;
import com.tenarai.poc.order.entity.OrderStatus;
import com.tenarai.poc.order.exception.*;
import com.tenarai.poc.order.repository.OrderRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tenarai.poc.order.dto.request.StockReservationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.LinkedHashMap;
import java.util.Map;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductServiceClient productServiceClient;
    private final OrderNumberGenerator orderNumberGenerator;
    private final ProductServiceAccess productServiceAccess;
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    public OrderService(
            OrderRepository orderRepository,
            ProductServiceClient productServiceClient,
            OrderNumberGenerator orderNumberGenerator,
            ProductServiceAccess productServiceAccess
    ) {
        this.orderRepository = orderRepository;
        this.productServiceClient = productServiceClient;
        this.orderNumberGenerator = orderNumberGenerator;
        this.productServiceAccess = productServiceAccess;
    }

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String customerEmail
    ) {
        log.info(
                "Creating order for customer: {}",
                customerEmail
        );

        Order order = new Order();
        order.setOrderNumber(orderNumberGenerator.generate());
        order.setCustomerEmail(customerEmail);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        Set<Long> productIds = new HashSet<>();

        // Keep validated products and quantities for the reservation stage.
        Map<Long, Integer> requestedQuantities = new LinkedHashMap<>();

        // Stage 1: Validate all products and prepare order items.
        for (OrderItemRequest itemRequest : request.getItems()) {

            Long productId = itemRequest.getProductId();
            Integer quantity = itemRequest.getQuantity();

            if (!productIds.add(productId)) {
                throw new IllegalArgumentException(
                        "Duplicate product ID: " + productId
                );
            }

            ProductResponse product = getProduct(productId);

            if (product.getActive() == null || !product.getActive()) {
                throw new ProductUnavailableException(
                        "Product is not available: " + productId
                );
            }

            if (product.getStockQuantity() == null
                    || product.getStockQuantity() < quantity) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + productId
                );
            }

            if (product.getPrice() == null
                    || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ProductUnavailableException(
                        "Product has an invalid price: " + productId
                );
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(quantity));

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setQuantity(quantity);
            orderItem.setSubtotal(subtotal);

            order.addItem(orderItem);
            totalAmount = totalAmount.add(subtotal);

            requestedQuantities.put(productId, quantity);
        }

        order.setTotalAmount(totalAmount);

        // Tracks only reservations that Product Service confirmed.
        Map<Long, Integer> reservedQuantities = new LinkedHashMap<>();

        try {
            // Stage 2: Reserve stock in Product Service.
            for (Map.Entry<Long, Integer> entry :
                    requestedQuantities.entrySet()) {

                Long productId = entry.getKey();
                Integer quantity = entry.getValue();

                reserveStock(productId, quantity);

                // Record only after a successful remote reservation.
                reservedQuantities.put(productId, quantity);
            }

            // Flush now so database persistence errors occur before returning.
            Order savedOrder = orderRepository.saveAndFlush(order);

            log.info(
                    "Order created successfully. Order number: {}",
                    savedOrder.getOrderNumber()
            );
            return mapToResponse(savedOrder);

        } catch (RuntimeException exception) {

            // Product DB is independent of Order DB, so compensate explicitly.
            releaseReservedStock(reservedQuantities);

            throw exception;
        }
    }

    private ProductResponse getProduct(Long productId) {
        try {
            return productServiceAccess.getProductById(productId);
        } catch (FeignException.NotFound exception) {
            throw new ProductUnavailableException(
                    "Product not found: " + productId
            );
        } catch (FeignException exception) {
            throw new ProductServiceException(
                    "Unable to retrieve product details. Please try again later.",
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String customerEmail) {

        return orderRepository
                .findAllByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(
            Long orderId,
            String customerEmail
    ) {

        Order order = orderRepository
                .findByIdAndCustomerEmail(orderId, customerEmail)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(
            String orderNumber,
            String customerEmail
    ) {

        Order order = orderRepository
                .findByOrderNumberAndCustomerEmail(
                        orderNumber,
                        customerEmail
                )
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found: " + orderNumber
                        )
                );

        return mapToResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus
    ) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found: " + orderId
                        )
                );

        if (!isValidStatusTransition(order.getStatus(), newStatus)) {
            throw new InvalidOrderStatusTransitionException(
                    "Cannot change order status from "
                            + order.getStatus() + " to " + newStatus
            );
        }

        order.setStatus(newStatus);

        Order updatedOrder = orderRepository.save(order);

        return mapToResponse(updatedOrder);
    }

    private boolean isValidStatusTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ) {

        return switch (currentStatus) {
            case PENDING ->
                    newStatus == OrderStatus.CONFIRMED
                            || newStatus == OrderStatus.CANCELLED;

            case CONFIRMED ->
                    newStatus == OrderStatus.PROCESSING
                            || newStatus == OrderStatus.CANCELLED;

            case PROCESSING ->
                    newStatus == OrderStatus.SHIPPED
                            || newStatus == OrderStatus.CANCELLED;

            case SHIPPED ->
                    newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };
    }

    private void reserveStock(Long productId, int quantity) {
        try {
            productServiceClient.reserveStock(
                    productId,
                    new StockReservationRequest(quantity)
            );

        } catch (FeignException.Conflict exception) {
            throw new InsufficientStockException(
                    "Insufficient stock for product: " + productId
            );

        } catch (FeignException.NotFound exception) {
            throw new ProductUnavailableException(
                    "Product not found or unavailable: " + productId
            );

        } catch (FeignException exception) {
            throw new ProductServiceException(
                    "Unable to reserve product stock. Please try again later.",
                    exception
            );
        }
    }

    private void releaseReservedStock(
            Map<Long, Integer> reservedQuantities
    ) {
        for (Map.Entry<Long, Integer> entry :
                reservedQuantities.entrySet()) {

            try {
                productServiceClient.releaseStock(
                        entry.getKey(),
                        new StockReservationRequest(entry.getValue())
                );

            } catch (RuntimeException exception) {
                // Preserve the original order failure and log compensation failure.
                log.error(
                        "Failed to release reserved stock for product ID: {}",
                        entry.getKey(),
                        exception
                );
            }
        }
    }

    private OrderResponse mapToResponse(Order order) {

        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getSubtotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerEmail(),
                order.getTotalAmount(),
                order.getStatus(),
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}