package com.example.shop.security;

import com.example.shop.domain.Role;

import java.io.Serializable;

/**
 * 会话中保存的登录身份。role 用于后端权限判定，前端菜单仅作展示。
 */
public record SessionUser(Long id, String username, Role role) implements Serializable {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
