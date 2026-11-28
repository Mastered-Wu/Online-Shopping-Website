package com.example.shop.domain;

/**
 * 商品状态（AGENTS.md R-13：禁止魔法字符串）。
 */
public enum ProductStatus {
    /** 在售，可浏览、可加购 */
    ON_SALE,
    /** 已下架，详情可见但不可加购 */
    OFF_SHELF
}
