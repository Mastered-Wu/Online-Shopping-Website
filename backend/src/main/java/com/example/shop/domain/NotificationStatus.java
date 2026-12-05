package com.example.shop.domain;

/**
 * 通知结果。FAILED 必须落库并暴露错误（AGENTS.md R-14：禁止 catch 后返回成功）。
 */
public enum NotificationStatus {
    SENT,
    FAILED
}
