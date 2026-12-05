package com.example.shop.dto;

import com.example.shop.domain.Order;
import com.example.shop.domain.OrderStateMachine;
import com.example.shop.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端订单视图：在顾客视图基础上补顾客信息、是否可发货、通知记录。
 */
public record AdminOrderView(
        Long id,
        String orderNo,
        Long userId,
        String customerUsername,
        String customerEmail,
        BigDecimal totalAmount,
        String status,
        String statusText,
        /** 仅「已付款/待处理」可发货，由状态机推导（R-12） */
        boolean shippable,
        LocalDateTime paidAt,
        LocalDateTime shippedAt,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        List<OrderItemView> items,
        /** 按时间倒序，第一条为最新一次发送结果 */
        List<NotificationView> notifications
) {

    public static AdminOrderView of(Order order, String username, String email,
                                    List<OrderItemView> items, List<NotificationView> notifications) {
        OrderStatus status = order.getStatus();
        return new AdminOrderView(
                order.getId(),
                order.getOrderNo(),
                order.getUserId(),
                username,
                email,
                order.getTotalAmount(),
                status.name(),
                status.getLabel(),
                OrderStateMachine.canTransit(status, OrderStatus.SHIPPED),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCancelledAt(),
                order.getCreatedAt(),
                items,
                notifications
        );
    }
}
