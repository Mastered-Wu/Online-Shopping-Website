package com.example.shop.dto;

import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * 下单入参。itemIds 为空表示结算购物车全部商品。
 * 注意：**不接受任何价格字段**——金额由后端按商品现价重算（AGENTS.md R-04）。
 */
public record CreateOrderRequest(List<@Positive(message = "购物车项 ID 不合法") Long> itemIds) {
}
