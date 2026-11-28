package com.example.shop.repository;

import com.example.shop.domain.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserIdOrderByIdAsc(Long userId);

    Optional<CartItem> findByUserIdAndProductId(Long userId, Long productId);

    /** 结算指定项时使用：同时带 userId，防止结算他人购物车项。 */
    List<CartItem> findByIdInAndUserId(Collection<Long> ids, Long userId);

    long countByUserId(Long userId);

    /** 商品被物理删除前清理引用，避免外键 RESTRICT 报错。 */
    void deleteByProductId(Long productId);
}
