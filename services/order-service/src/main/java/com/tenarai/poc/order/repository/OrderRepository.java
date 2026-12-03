package com.tenarai.poc.order.repository;

import com.tenarai.poc.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    List<Order> findAllByCustomerEmailOrderByCreatedAtDesc(
            String customerEmail
    );
}