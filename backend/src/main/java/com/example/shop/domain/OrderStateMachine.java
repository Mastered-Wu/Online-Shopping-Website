package com.example.shop.domain;

import com.example.shop.common.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 订单状态机：**全项目唯一的流转判定点**（AGENTS.md R-12）。
 * Controller、定时任务、SQL 脚本一律不得自行判断状态，只能调这里。
 *
 * <pre>
 * 待付款 ──付款──> 已付款/待处理 ──管理员发货──> 已发货 ──> 已完成
 *    └────────────── 取消（未发货可取消，回补库存）──────────────┘
 * </pre>
 */
public final class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED.put(OrderStatus.PENDING_PAYMENT, EnumSet.of(OrderStatus.PAID, OrderStatus.CANCELLED));
        ALLOWED.put(OrderStatus.PAID, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED));
        ALLOWED.put(OrderStatus.SHIPPED, EnumSet.of(OrderStatus.COMPLETED));
        ALLOWED.put(OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
    }

    private OrderStateMachine() {
    }

    public static boolean canTransit(OrderStatus from, OrderStatus to) {
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    /**
     * 非法流转一律 409，并且不修改任何数据。
     */
    public static void assertCanTransit(OrderStatus from, OrderStatus to) {
        if (!canTransit(from, to)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "订单状态不允许该操作：当前「" + from.getLabel() + "」，不能变更为「" + to.getLabel() + "」");
        }
    }

    /** 未发货（待付款 / 已付款）才允许取消并回补库存（D-04）。 */
    public static boolean isCancellable(OrderStatus status) {
        return canTransit(status, OrderStatus.CANCELLED);
    }

    /** 只有待付款可付款。 */
    public static boolean isPayable(OrderStatus status) {
        return canTransit(status, OrderStatus.PAID);
    }
}
