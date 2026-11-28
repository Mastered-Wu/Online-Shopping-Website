package com.example.shop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 加入购物车。quantity 必须是正整数，0 / 负数 / 非整数一律 400（AGENTS.md §7）。
 */
public record CartAddRequest(
        @NotNull(message = "商品 ID 不能为空")
        @Positive(message = "商品 ID 不合法")
        Long productId,

        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量必须为正整数")
        Integer quantity
) {
}
