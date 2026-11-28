package com.example.shop.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 商品上下架入参。status 只接受 ON_SALE / OFF_SHELF。
 */
public record ProductStatusRequest(@NotBlank(message = "状态不能为空") String status) {
}
