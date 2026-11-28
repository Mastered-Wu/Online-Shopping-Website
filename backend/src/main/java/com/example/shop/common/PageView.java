package com.example.shop.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 统一分页结构（AGENTS.md §3：page / size / total）。
 * page 从 1 开始，便于前端直接展示。
 */
public record PageView<T>(int page, int size, long total, List<T> items) {

    public static <T> PageView<T> of(Page<T> result, int pageNo) {
        return new PageView<>(pageNo, result.getSize(), result.getTotalElements(), result.getContent());
    }
}
