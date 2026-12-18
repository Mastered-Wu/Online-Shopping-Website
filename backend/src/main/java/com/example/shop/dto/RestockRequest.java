package com.example.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 补货入参：只接受正数量，在现有库存上累加（不是覆盖）。
 */
public record RestockRequest(
        @NotNull(message = "补货数量不能为空")
        @Min(value = 1, message = "补货数量至少为 1")
        @Max(value = 100000, message = "单次补货不能超过 100000")
        Integer quantity
) {
}
