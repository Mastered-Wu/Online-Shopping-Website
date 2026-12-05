package com.example.shop.service;

import com.example.shop.config.AsyncConfig;
import com.example.shop.domain.NotificationLog;
import com.example.shop.domain.NotificationStatus;
import com.example.shop.domain.NotificationType;
import com.example.shop.domain.Order;
import com.example.shop.domain.OrderItem;
import com.example.shop.domain.User;
import com.example.shop.repository.NotificationLogRepository;
import com.example.shop.repository.OrderItemRepository;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.UserRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 发货通知邮件。
 *
 * 两条红线（AGENTS.md §2.3）：
 * - R-14：失败必须落库 FAILED 并保留错误原因，绝不 catch 后静默成功
 * - R-15：必须异步发送，不阻塞发货接口响应
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final int ERROR_MAX = 480;

    private final NotificationLogRepository logs;
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final UserRepository users;
    private final JavaMailSender mailSender;

    @Value("${app.mail.from:noreply@localhost}")
    private String fromAddress;

    public NotificationService(NotificationLogRepository logs, OrderRepository orders,
                               OrderItemRepository orderItems, UserRepository users,
                               JavaMailSender mailSender) {
        this.logs = logs;
        this.orders = orders;
        this.orderItems = orderItems;
        this.users = users;
        this.mailSender = mailSender;
    }

    /**
     * 异步发送发货通知。无论成功失败都会写一条 notification_logs。
     * 该方法自身不做事务包裹：仓储写入各自独立提交，避免邮件异常把日志一起回滚。
     */
    @Async(AsyncConfig.MAIL_EXECUTOR)
    public void sendShipmentAsync(Long orderId) {
        Order order = orders.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("发货通知跳过：订单 {} 不存在", orderId);
            return;
        }

        String toEmail = users.findById(order.getUserId()).map(User::getEmail).orElse(null);
        if (toEmail == null || toEmail.isBlank()) {
            record(orderId, "unknown", NotificationStatus.FAILED, "找不到收件邮箱");
            return;
        }

        try {
            mailSender.send(composeMessage(order, toEmail));
            record(orderId, toEmail, NotificationStatus.SENT, null);
            log.info("发货通知已发送：order={} to={}", order.getOrderNo(), toEmail);
        } catch (Exception ex) {
            String reason = rootMessage(ex);
            record(orderId, toEmail, NotificationStatus.FAILED, reason);
            log.warn("发货通知发送失败：order={} to={} reason={}", order.getOrderNo(), toEmail, reason);
        }
    }

    private MimeMessage composeMessage(Order order, String toEmail) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("【在线购物网站】您的订单 " + order.getOrderNo() + " 已发货");

        List<OrderItem> items = orderItems.findByOrderId(order.getId());
        StringBuilder body = new StringBuilder();
        body.append("您好，您的订单已发货。\n\n")
                .append("订单号：").append(order.getOrderNo()).append('\n')
                .append("下单时间：").append(order.getCreatedAt()).append('\n')
                .append("发货时间：").append(order.getShippedAt()).append("\n\n")
                .append("商品明细：\n");

        for (OrderItem item : items) {
            body.append("  · ").append(item.getProductName())
                    .append("  ×").append(item.getQuantity())
                    .append("  ").append(format(item.getSubtotal())).append('\n');
        }
        body.append("\n订单金额：").append(format(order.getTotalAmount()))
                .append("\n\n感谢您的购买。\n—— 在线购物网站");

        helper.setText(body.toString(), false);
        return message;
    }

    private void record(Long orderId, String toEmail, NotificationStatus status, String error) {
        NotificationLog entry = new NotificationLog();
        entry.setOrderId(orderId);
        entry.setToEmail(toEmail);
        entry.setType(NotificationType.SHIPMENT);
        entry.setStatus(status);
        entry.setErrorMessage(truncate(error));
        logs.save(entry);
    }

    private String rootMessage(Throwable ex) {
        Throwable cursor = ex;
        while (cursor.getCause() != null && cursor.getCause() != cursor) {
            cursor = cursor.getCause();
        }
        String text = cursor.getClass().getSimpleName();
        if (cursor.getMessage() != null && !cursor.getMessage().isBlank()) {
            text = text + ": " + cursor.getMessage();
        }
        return truncate(text);
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= ERROR_MAX ? text : text.substring(0, ERROR_MAX);
    }

    private String format(BigDecimal amount) {
        return "¥" + (amount == null ? "0.00" : amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }
}
