package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.common.PageView;
import com.example.shop.domain.CartItem;
import com.example.shop.domain.Order;
import com.example.shop.domain.OrderItem;
import com.example.shop.domain.OrderStateMachine;
import com.example.shop.domain.OrderStatus;
import com.example.shop.domain.Product;
import com.example.shop.dto.OrderItemView;
import com.example.shop.dto.OrderView;
import com.example.shop.repository.CartItemRepository;
import com.example.shop.repository.OrderItemRepository;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 下单、模拟付款、取消、我的订单。
 *
 * 三条红线：
 * 1. 建订单 + 写明细快照 + 扣库存必须在同一事务（AGENTS.md R-08）
 * 2. 金额一律用数据库里的商品现价重算，不接受任何前端金额（R-04）
 * 3. 状态流转只能经 {@link OrderStateMachine}（R-12）
 */
@Service
public class OrderService {

    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 50;

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final CartItemRepository carts;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, OrderItemRepository orderItems,
                        CartItemRepository carts, ProductRepository products) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.carts = carts;
        this.products = products;
    }

    // ---------------------------------------------------------------- 下单

    @Transactional
    public OrderView create(Long userId, List<Long> itemIds) {
        List<CartItem> selected = (itemIds == null || itemIds.isEmpty())
                ? carts.findByUserIdOrderByIdAsc(userId)
                : carts.findByIdInAndUserId(itemIds, userId);

        if (selected.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "购物车为空，无法下单");
        }
        // 传入的 itemId 里有不属于自己的：直接拒绝，不能"悄悄少结算"
        if (itemIds != null && !itemIds.isEmpty()) {
            Set<Long> distinct = new HashSet<>(itemIds);
            if (selected.size() != distinct.size()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "购物车项不存在");
            }
        }

        // 按 productId 排序加锁，避免多商品并发下单交叉等待
        List<CartItem> sorted = selected.stream()
                .sorted(Comparator.comparing(CartItem::getProductId))
                .toList();

        Map<Long, Product> productMap = products
                .findAllById(sorted.stream().map(CartItem::getProductId).toList())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<OrderItem> drafts = new ArrayList<>(sorted.size());
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : sorted) {
            Product product = productMap.get(item.getProductId());
            if (product == null) {
                throw new BusinessException(HttpStatus.CONFLICT, "购物车中有商品已被删除，请刷新购物车后重试");
            }
            if (!product.isOnSale()) {
                throw new BusinessException(HttpStatus.CONFLICT, "商品已下架，无法下单：" + product.getName());
            }
            int quantity = item.getQuantity();
            if (product.getStock() < quantity) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "库存不足：" + product.getName() + "（剩余 " + product.getStock() + " 件）");
            }

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(quantity))
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(subtotal);

            OrderItem draft = new OrderItem();
            draft.setProductId(product.getId());
            // 快照：下单瞬间的名称与单价（R-10）
            draft.setProductName(product.getName());
            draft.setUnitPrice(product.getPrice());
            draft.setQuantity(quantity);
            draft.setSubtotal(subtotal);
            drafts.add(draft);
        }

        Order order = new Order();
        order.setOrderNo(nextOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        orders.save(order);

        // 原子扣库存：受影响行数为 0 说明已被并发订单抢走，抛 409 让整个事务回滚
        for (OrderItem draft : drafts) {
            int affected = products.deductStock(draft.getProductId(), draft.getQuantity());
            if (affected == 0) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "库存不足：" + draft.getProductName() + "，请调整数量后重试");
            }
            draft.setOrderId(order.getId());
        }
        orderItems.saveAll(drafts);

        // 已下单的购物车项清空；未选中的项保留
        carts.deleteAll(sorted);

        return OrderView.of(order, drafts.stream().map(OrderItemView::of).toList());
    }

    // ---------------------------------------------------------------- 付款 / 取消

    /** 模拟付款：仅「待付款」可付，不接任何真实支付渠道（D-01）。 */
    @Transactional
    public OrderView pay(Long userId, Long orderId) {
        Order order = requireOwned(userId, orderId);
        OrderStateMachine.assertCanTransit(order.getStatus(), OrderStatus.PAID);

        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        orders.save(order);

        return viewOf(order);
    }

    /** 取消：未发货可取消，库存原样回补（D-04）。已发货及之后一律拒绝。 */
    @Transactional
    public OrderView cancel(Long userId, Long orderId) {
        Order order = requireOwned(userId, orderId);
        OrderStateMachine.assertCanTransit(order.getStatus(), OrderStatus.CANCELLED);

        for (OrderItem item : orderItems.findByOrderId(order.getId())) {
            products.restoreStock(item.getProductId(), item.getQuantity());
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        orders.save(order);

        return viewOf(order);
    }

    // ---------------------------------------------------------------- 查询

    @Transactional(readOnly = true)
    public PageView<OrderView> listMine(Long userId, String status, int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Pageable pageable = PageRequest.of(pageNo - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"));

        OrderStatus parsed = parseStatus(status);
        Page<Order> result = parsed == null
                ? orders.findByUserId(userId, pageable)
                : orders.findByUserIdAndStatus(userId, parsed, pageable);

        Map<Long, List<OrderItemView>> itemsByOrder = groupItems(
                result.getContent().stream().map(Order::getId).toList());

        return new PageView<>(
                pageNo,
                result.getSize(),
                result.getTotalElements(),
                result.getContent().stream()
                        .map(order -> OrderView.of(order, itemsByOrder.getOrDefault(order.getId(), List.of())))
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public OrderView detail(Long userId, Long orderId) {
        return viewOf(requireOwned(userId, orderId));
    }

    // ---------------------------------------------------------------- 内部

    /** 他人订单与不存在的订单返回同一 404，不泄露存在性（AGENTS.md §7）。 */
    private Order requireOwned(Long userId, Long orderId) {
        return orders.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "订单不存在"));
    }

    private OrderView viewOf(Order order) {
        List<OrderItemView> items = orderItems.findByOrderId(order.getId()).stream()
                .map(OrderItemView::of)
                .toList();
        return OrderView.of(order, items);
    }

    private Map<Long, List<OrderItemView>> groupItems(List<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        return orderItems.findByOrderIdIn(orderIds).stream()
                .collect(Collectors.groupingBy(
                        OrderItem::getOrderId,
                        LinkedHashMap::new,
                        Collectors.mapping(OrderItemView::of, Collectors.toList())
                ));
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

    /** 订单号：时间戳（毫秒）+ 4 位随机数，对外展示用。 */
    private String nextOrderNo() {
        return "SO" + LocalDateTime.now().format(ORDER_NO_TIME)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
