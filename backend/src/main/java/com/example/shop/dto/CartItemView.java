package com.example.shop.dto;

import java.math.BigDecimal;

/**
 * 购物车单项。金额仅供展示，下单时后端按商品现价重算（AGENTS.md R-04）。
 */
public record CartItemView(
        Long id,
        Long productId,
        String productName,
        String imageUrl,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal,
        Integer stock,
        String productStatus,
        boolean purchasable,
        String warning
) {
}
