package com.example.shop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 销售统计（FR-09）。口径（D-05）：按 orders.paid_at 落在区间内，
 * 且状态属于 已付款/已发货/已完成（不含待付款与已取消）。
 */
public record StatsView(
        LocalDate from,
        LocalDate to,
        long orderCount,
        BigDecimal totalAmount,
        long itemQuantity,
        List<ProductSalesView> rows
) {
}
