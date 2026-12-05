package com.example.shop.repository;

import com.example.shop.domain.Order;
import com.example.shop.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserId(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    /** 管理端按状态筛选（全量订单）。 */
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /** 归属校验与查询合并：他人订单直接查不到，天然返回 404（AGENTS.md R-03）。 */
    Optional<Order> findByIdAndUserId(Long id, Long userId);
}
