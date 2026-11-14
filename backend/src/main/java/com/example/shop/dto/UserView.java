package com.example.shop.dto;

import com.example.shop.domain.User;

/**
 * 对外暴露的用户视图。不含 passwordHash 等内部字段（AGENTS.md §3）。
 */
public record UserView(Long id, String username, String email, String role) {

    public static UserView of(User user) {
        return new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getRole().name());
    }
}
