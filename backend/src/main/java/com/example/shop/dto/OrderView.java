package com.example.shop.dto;

import com.example.shop.domain.Order;
import com.example.shop.domain.OrderStateMachine;
import com.example.shop.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单视图。payable / cancellable 由状态机推导，
 * 前端据此显示按钮，但最终判定仍在后端（AGENTS.md R-02）。
 */
public record OrderView(
        Long id,
        String orderNo,
        BigDecimal totalAmount,
        String status,
        String statusText,
        boolean payable,
        boolean cancellable,
        LocalDateTime paidAt,
        LocalDateTime shippedAt,
        LocalDateTime completedAt,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        List<OrderItemView> items
) {

    public static OrderView of(Order order, List<OrderItemView> items) {
        OrderStatus status = order.getStatus();
        return new OrderView(
                order.getId(),
                order.getOrderNo(),
                order.getTotalAmount(),
                status.name(),
                status.getLabel(),
                OrderStateMachine.isPayable(status),
                OrderStateMachine.isCancellable(status),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCancelledAt(),
                order.getCreatedAt(),
                items
        );
    }
}
