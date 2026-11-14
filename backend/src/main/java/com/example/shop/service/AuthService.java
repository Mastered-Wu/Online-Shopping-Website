package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.domain.Role;
import com.example.shop.domain.User;
import com.example.shop.dto.LoginRequest;
import com.example.shop.dto.RegisterRequest;
import com.example.shop.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (users.existsByUsername(username)) {
            throw new BusinessException(HttpStatus.CONFLICT, "该账号已被注册");
        }
        if (users.existsByEmail(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "该邮箱已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        return users.save(user);
    }

    /**
     * 认证失败一律返回同一提示，避免暴露「账号是否存在」。
     */
    @Transactional(readOnly = true)
    public User authenticate(LoginRequest request) {
        User user = users.findByUsername(request.username().trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "账号或密码不正确"));

        if (!user.isActive()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "账号或密码不正确");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User requireById(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "登录状态已失效，请重新登录"));
    }
}
