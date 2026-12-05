package com.example.shop.dto;

import com.example.shop.domain.NotificationLog;

import java.time.LocalDateTime;

/**
 * 通知记录视图。FAILED 时 errorMessage 必须可读（AGENTS.md R-14）。
 */
public record NotificationView(
        Long id,
        String type,
        String status,
        String statusText,
        String toEmail,
        String errorMessage,
        LocalDateTime createdAt
) {

    public static NotificationView of(NotificationLog entry) {
        boolean sent = entry.getStatus() == com.example.shop.domain.NotificationStatus.SENT;
        return new NotificationView(
                entry.getId(),
                entry.getType().name(),
                entry.getStatus().name(),
                sent ? "已发送" : "发送失败",
                entry.getToEmail(),
                entry.getErrorMessage(),
                entry.getCreatedAt()
        );
    }
}
