package com.example.shop.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车整体视图。totalAmount 只汇总「可购买」项，避免下架/缺货商品虚增金额。
 */
public record CartView(
        List<CartItemView> items,
        int totalQuantity,
        BigDecimal totalAmount,
        int purchasableCount
) {
}
