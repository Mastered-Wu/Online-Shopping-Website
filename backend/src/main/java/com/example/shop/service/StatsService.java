package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.dto.ProductSalesView;
import com.example.shop.dto.StatsView;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 销售统计。用一条汇总 SQL + 一条按商品分组 SQL，避免把数据拉到内存里算。
 *
 * 口径固定（D-05）：`orders.paid_at` 落在 [from, to] 且状态 ∈ {PAID, SHIPPED, COMPLETED}。
 * 与订单列表对账时，必须用同一口径筛选（AGENTS.md §7 第 10 条）。
 */
@Service
public class StatsService {

    private static final String STATUS_FILTER = "o.status IN ('PAID','SHIPPED','COMPLETED')";
    private static final String PAID_RANGE = "o.paid_at >= ? AND o.paid_at < ?";

    private final JdbcTemplate jdbc;

    public StatsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public StatsView summary(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        if (start.isAfter(end)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "开始日期不能晚于结束日期");
        }

        // 结束日包含当天，故右开区间取次日零点
        LocalDateTime fromAt = start.atStartOfDay();
        LocalDateTime toAt = end.plusDays(1).atStartOfDay();

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT COUNT(DISTINCT o.id) AS order_count,"
                        + " COALESCE(SUM(oi.subtotal), 0) AS total_amount,"
                        + " COALESCE(SUM(oi.quantity), 0) AS item_quantity"
                        + " FROM orders o JOIN order_items oi ON oi.order_id = o.id"
                        + " WHERE " + STATUS_FILTER + " AND " + PAID_RANGE,
                fromAt, toAt);

        long orderCount = ((Number) row.get("order_count")).longValue();
        BigDecimal totalAmount = toAmount(row.get("total_amount"));
        long itemQuantity = ((Number) row.get("item_quantity")).longValue();

        List<ProductSalesView> rows = jdbc.query(
                "SELECT oi.product_id AS product_id, MAX(oi.product_name) AS product_name,"
                        + " SUM(oi.quantity) AS quantity, SUM(oi.subtotal) AS amount,"
                        + " COUNT(DISTINCT o.id) AS order_count"
                        + " FROM orders o JOIN order_items oi ON oi.order_id = o.id"
                        + " WHERE " + STATUS_FILTER + " AND " + PAID_RANGE
                        + " GROUP BY oi.product_id"
                        + " ORDER BY quantity DESC, amount DESC",
                (rs, i) -> new ProductSalesView(
                        rs.getLong("product_id"),
                        rs.getString("product_name"),
                        rs.getLong("quantity"),
                        toAmount(rs.getObject("amount")),
                        rs.getLong("order_count")
                ),
                fromAt, toAt);

        return new StatsView(start, end, orderCount, totalAmount, itemQuantity, rows);
    }

    private BigDecimal toAmount(Object value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return new BigDecimal(value.toString()).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
