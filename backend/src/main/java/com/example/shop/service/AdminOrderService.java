package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.common.PageView;
import com.example.shop.domain.Order;
import com.example.shop.domain.OrderItem;
import com.example.shop.domain.OrderStateMachine;
import com.example.shop.domain.OrderStatus;
import com.example.shop.domain.User;
import com.example.shop.dto.AdminOrderView;
import com.example.shop.dto.NotificationView;
import com.example.shop.dto.OrderItemView;
import com.example.shop.repository.NotificationLogRepository;
import com.example.shop.repository.OrderItemRepository;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理端订单：列表、详情、发货。
 * 发货本身是状态变更（事务内完成），邮件在**事务提交后**异步触发（R-15）。
 */
@Service
public class AdminOrderService {

    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 50;

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final UserRepository users;
    private final NotificationLogRepository notifications;
    private final NotificationService notificationService;

    public AdminOrderService(OrderRepository orders, OrderItemRepository orderItems, UserRepository users,
                             NotificationLogRepository notifications, NotificationService notificationService) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.users = users;
        this.notifications = notifications;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageView<AdminOrderView> list(String status, int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Pageable pageable = PageRequest.of(pageNo - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"));

        OrderStatus parsed = parseStatus(status);
        Page<Order> result = parsed == null
                ? orders.findAll(pageable)
                : orders.findByStatus(parsed, pageable);

        List<Order> content = result.getContent();
        List<Long> ids = content.stream().map(Order::getId).toList();

        Map<Long, List<OrderItemView>> itemsByOrder = content.isEmpty() ? Map.of()
                : orderItems.findByOrderIdIn(ids).stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId,
                        LinkedHashMap::new,
                        Collectors.mapping(OrderItemView::of, Collectors.toList())));

        Map<Long, List<NotificationView>> logsByOrder = content.isEmpty() ? Map.of()
                : notifications.findByOrderIdInOrderByIdDesc(ids).stream()
                .collect(Collectors.groupingBy(com.example.shop.domain.NotificationLog::getOrderId,
                        LinkedHashMap::new,
                        Collectors.mapping(NotificationView::of, Collectors.toList())));

        Map<Long, User> userMap = content.isEmpty() ? Map.of()
                : users.findAllById(content.stream().map(Order::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return new PageView<>(
                pageNo,
                result.getSize(),
                result.getTotalElements(),
                content.stream().map(order -> {
                    User user = userMap.get(order.getUserId());
                    return AdminOrderView.of(
                            order,
                            user == null ? "(已删除)" : user.getUsername(),
                            user == null ? "-" : user.getEmail(),
                            itemsByOrder.getOrDefault(order.getId(), List.of()),
                            logsByOrder.getOrDefault(order.getId(), List.of())
                    );
                }).toList()
        );
    }

    @Transactional(readOnly = true)
    public AdminOrderView detail(Long orderId) {
        return toView(require(orderId));
    }

    /**
     * 发货：只有「已付款/待处理」可发货，流转判定统一交给状态机（R-12）。
     * 邮件在事务提交后异步发送，失败会落 FAILED 记录并能在管理端看到（R-14/R-15）。
     */
    @Transactional
    public AdminOrderView ship(Long orderId) {
        Order order = require(orderId);
        OrderStateMachine.assertCanTransit(order.getStatus(), OrderStatus.SHIPPED);

        order.setStatus(OrderStatus.SHIPPED);
        order.setShippedAt(LocalDateTime.now());
        orders.save(order);

        Long id = order.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificationService.sendShipmentAsync(id);
                }
            });
        } else {
            notificationService.sendShipmentAsync(id);
        }

        return toView(order);
    }

    private AdminOrderView toView(Order order) {
        User user = users.findById(order.getUserId()).orElse(null);
        List<OrderItemView> items = orderItems.findByOrderId(order.getId()).stream()
                .map(OrderItemView::of)
                .toList();
        List<NotificationView> logs = notifications.findByOrderIdOrderByIdDesc(order.getId()).stream()
                .map(NotificationView::of)
                .toList();
        return AdminOrderView.of(
                order,
                user == null ? "(已删除)" : user.getUsername(),
                user == null ? "-" : user.getEmail(),
                items,
                logs
        );
    }

    private Order require(Long orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "订单不存在"));
    }

    private OrderStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return OrderStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单状态取值不合法");
        }
    }
}
