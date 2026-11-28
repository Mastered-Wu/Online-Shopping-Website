package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.domain.CartItem;
import com.example.shop.domain.Product;
import com.example.shop.dto.CartAddRequest;
import com.example.shop.dto.CartItemView;
import com.example.shop.dto.CartView;
import com.example.shop.repository.CartItemRepository;
import com.example.shop.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车。归属只从认证身份推导，控制器不得接受 userId 参数（AGENTS.md R-03）。
 * 所有变更方法返回最新整车视图，前端一次往返即可刷新。
 */
@Service
public class CartService {

    private final CartItemRepository carts;
    private final ProductRepository products;

    public CartService(CartItemRepository carts, ProductRepository products) {
        this.carts = carts;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public CartView view(Long userId) {
        List<CartItem> items = carts.findByUserIdOrderByIdAsc(userId);
        if (items.isEmpty()) {
            return new CartView(List.of(), 0, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), 0);
        }

        Map<Long, Product> productMap = products
                .findAllById(items.stream().map(CartItem::getProductId).toList())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartItemView> views = new ArrayList<>(items.size());
        int totalQuantity = 0;
        int purchasableCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem item : items) {
            Product product = productMap.get(item.getProductId());
            if (product == null) {
                // 商品已被物理删除且购物车未清理的兜底：不展示脏数据
                continue;
            }

            boolean onSale = product.isOnSale();
            boolean enoughStock = product.getStock() != null && product.getStock() >= item.getQuantity();
            boolean purchasable = onSale && enoughStock;

            BigDecimal unitPrice = product.getPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            totalQuantity += item.getQuantity();
            if (purchasable) {
                purchasableCount++;
                totalAmount = totalAmount.add(subtotal);
            }

            String warning = null;
            if (!onSale) {
                warning = "商品已下架";
            } else if (!enoughStock) {
                warning = "库存不足，当前仅剩 " + product.getStock() + " 件";
            }

            views.add(new CartItemView(
                    item.getId(),
                    product.getId(),
                    product.getName(),
                    product.getImageUrl(),
                    unitPrice,
                    item.getQuantity(),
                    subtotal,
                    product.getStock(),
                    product.getStatus().name(),
                    purchasable,
                    warning
            ));
        }

        return new CartView(views, totalQuantity, totalAmount.setScale(2, RoundingMode.HALF_UP), purchasableCount);
    }

    @Transactional
    public CartView add(Long userId, CartAddRequest request) {
        Product product = products.findById(request.productId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "商品不存在"));

        if (!product.isOnSale()) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品已下架，无法加入购物车");
        }

        var existingItem = carts.findByUserIdAndProductId(userId, product.getId());
        int existing = existingItem.map(CartItem::getQuantity).orElse(0);
        int target = existing + request.quantity();

        if (target > product.getStock()) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "库存不足，当前最多可购买 " + product.getStock() + " 件");
        }

        CartItem item = existingItem
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setUserId(userId);
                    created.setProductId(product.getId());
                    created.setQuantity(0);
                    return created;
                });
        item.setQuantity(target);
        carts.save(item);

        return view(userId);
    }

    @Transactional
    public CartView updateQuantity(Long userId, Long itemId, int quantity) {
        CartItem item = requireOwned(userId, itemId);
        Product product = products.findById(item.getProductId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "商品不存在"));

        if (!product.isOnSale()) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品已下架，无法修改数量");
        }
        if (quantity > product.getStock()) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "库存不足，当前最多可购买 " + product.getStock() + " 件");
        }

        item.setQuantity(quantity);
        carts.save(item);
        return view(userId);
    }

    @Transactional
    public CartView remove(Long userId, Long itemId) {
        CartItem item = requireOwned(userId, itemId);
        carts.delete(item);
        return view(userId);
    }

    /** 用他人 itemId 操作一律 404，不泄露该记录是否存在（AGENTS.md §7）。 */
    private CartItem requireOwned(Long userId, Long itemId) {
        return carts.findById(itemId)
                .filter(item -> item.getUserId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "购物车项不存在"));
    }
}
