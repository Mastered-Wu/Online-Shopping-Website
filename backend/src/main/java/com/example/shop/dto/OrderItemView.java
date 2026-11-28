package com.example.shop.dto;

import com.example.shop.domain.OrderItem;

import java.math.BigDecimal;

/**
 * 订单明细视图：商品名与单价来自下单时快照，不随商品后续改名改价变化。
 */
public record OrderItemView(
        Long id,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal
) {

    public static OrderItemView of(OrderItem item) {
        return new OrderItemView(
                item.getId(),
                item.getProductId(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getSubtotal()
        );
    }
}
