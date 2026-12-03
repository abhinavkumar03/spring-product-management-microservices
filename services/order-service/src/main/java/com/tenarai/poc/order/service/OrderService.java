package com.tenarai.poc.order.service;

import com.tenarai.poc.order.client.ProductServiceClient;
import com.tenarai.poc.order.dto.request.CreateOrderRequest;
import com.tenarai.poc.order.dto.request.OrderItemRequest;
import com.tenarai.poc.order.dto.response.OrderItemResponse;
import com.tenarai.poc.order.dto.response.OrderResponse;
import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.entity.Order;
import com.tenarai.poc.order.entity.OrderItem;
import com.tenarai.poc.order.entity.OrderStatus;
import com.tenarai.poc.order.exception.InsufficientStockException;
import com.tenarai.poc.order.exception.ProductServiceException;
import com.tenarai.poc.order.exception.ProductUnavailableException;
import com.tenarai.poc.order.repository.OrderRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public OrderService(
            OrderRepository orderRepository,
            ProductServiceClient productServiceClient,
            OrderNumberGenerator orderNumberGenerator
    ) {
        this.orderRepository = orderRepository;
        this.productServiceClient = productServiceClient;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String customerEmail
    ) {
        Order order = new Order();
        order.setOrderNumber(orderNumberGenerator.generate());
        order.setCustomerEmail(customerEmail);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        Set<Long> productIds = new HashSet<>();

        for (OrderItemRequest itemRequest : request.getItems()) {

            if (!productIds.add(itemRequest.getProductId())) {
                throw new IllegalArgumentException(
                        "Duplicate product ID: " + itemRequest.getProductId()
                );
            }

            ProductResponse product = getProduct(itemRequest.getProductId());

            if (product.getActive() == null || !product.getActive()) {
                throw new ProductUnavailableException(
                        "Product is not available: " + itemRequest.getProductId()
                );
            }

            if (product.getStockQuantity() == null
                    || product.getStockQuantity() < itemRequest.getQuantity()) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + product.getId()
                );
            }

            if (product.getPrice() == null
                    || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ProductUnavailableException(
                        "Product has an invalid price: " + product.getId()
                );
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setSubtotal(subtotal);

            order.addItem(orderItem);
            totalAmount = totalAmount.add(subtotal);
        }

        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    private ProductResponse getProduct(Long productId) {
        try {
            return productServiceClient.getProductById(productId);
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