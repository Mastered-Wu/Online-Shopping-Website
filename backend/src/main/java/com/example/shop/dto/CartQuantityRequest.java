package com.example.shop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 修改购物车数量。0 / 负数一律 400，且不得改动已有记录。
 */
public record CartQuantityRequest(
        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量必须为正整数")
        Integer quantity
) {
}
