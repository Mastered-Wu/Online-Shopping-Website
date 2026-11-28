package com.example.shop.domain;

/**
 * 订单状态（AGENTS.md R-13：禁止魔法字符串；与 DB ENUM 一致）。
 *
 * 流转规则见 {@link OrderStateMachine}，全项目只有那一处可以判定能否流转。
 */
public enum OrderStatus {

    /** 待付款：下单后初始状态 */
    PENDING_PAYMENT("待付款"),
    /** 已付款/待处理：模拟付款成功 */
    PAID("已付款/待处理"),
    /** 已发货：管理员发货后（状态 4 实现） */
    SHIPPED("已发货"),
    /** 已完成 */
    COMPLETED("已完成"),
    /** 已取消：库存已回补 */
    CANCELLED("已取消");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
