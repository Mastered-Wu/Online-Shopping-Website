package com.example.shop.dto;

import java.math.BigDecimal;

/**
 * 单品销量行。
 */
public record ProductSalesView(
        Long productId,
        String productName,
        Long quantity,
        BigDecimal amount,
        Long orderCount
) {
}
