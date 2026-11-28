package com.example.shop.dto;

import com.example.shop.domain.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品视图。不含任何内部审计字段，价格用定点数原样返回。
 */
public record ProductView(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer stock,
        String imageUrl,
        String status,
        LocalDateTime createdAt
) {

    public static ProductView of(Product product) {
        return new ProductView(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImageUrl(),
                product.getStatus().name(),
                product.getCreatedAt()
        );
    }
}
