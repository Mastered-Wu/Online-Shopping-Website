package com.example.shop.repository;

import com.example.shop.domain.Product;
import com.example.shop.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 按状态分页。顾客端传 ON_SALE，管理端可传任意状态。 */
    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    /**
     * 按状态 + 名称前缀分页。
     * 顾客端查询只做前缀匹配（精确匹配是前缀匹配的特例，见 build-plan §8 已砍模糊搜索）。
     */
    Page<Product> findByStatusAndNameStartingWith(ProductStatus status, String prefix, Pageable pageable);

    /**
     * 是否已被历史订单引用。有引用时禁止物理删除，只能下架（AGENTS.md R-11）。
     * 用原生查询避免为 S3 提前引入 OrderItem 实体。
     */
    @Query(value = "select count(*) from order_items where product_id = :productId", nativeQuery = true)
    long countOrderItemRefs(@Param("productId") Long productId);

    /**
     * 原子扣减库存：条件里带 stock >= quantity，返回受影响行数。
     * 返回 0 表示库存不足，调用方必须抛 409，绝不允许把库存扣成负数（T3.2 防超卖）。
     */
    @Modifying
    @Query("update Product p set p.stock = p.stock - :quantity where p.id = :id and p.stock >= :quantity")
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /** 取消订单时回补库存（D-04）。 */
    @Modifying
    @Query("update Product p set p.stock = p.stock + :quantity where p.id = :id")
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * 管理员补货：原子累加，不做读-改-写，避免与并发下单互相覆盖。
     * clearAutomatically=true 让持久化上下文里的旧库存失效，随后重新查询拿到最新值。
     */
    @Modifying(clearAutomatically = true)
    @Query("update Product p set p.stock = p.stock + :quantity where p.id = :id")
    int addStock(@Param("id") Long id, @Param("quantity") int quantity);
}
