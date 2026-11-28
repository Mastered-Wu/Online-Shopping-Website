package com.example.shop.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 管理端新增/修改商品的入参。status 缺省时：新增默认 ON_SALE，修改保持原状态。
 */
public record ProductSaveRequest(
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 120, message = "商品名称过长")
        String name,

        @Size(max = 2000, message = "商品描述过长")
        String description,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.00", message = "价格不能为负")
        @Digits(integer = 8, fraction = 2, message = "价格最多 8 位整数、2 位小数")
        BigDecimal price,

        @NotNull(message = "库存不能为空")
        @Min(value = 0, message = "库存不能为负")
        Integer stock,

        @Size(max = 255, message = "图片地址过长")
        String imageUrl,

        String status
) {
}
