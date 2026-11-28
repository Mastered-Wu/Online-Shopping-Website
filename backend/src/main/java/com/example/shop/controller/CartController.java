package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import com.example.shop.dto.CartAddRequest;
import com.example.shop.dto.CartQuantityRequest;
import com.example.shop.dto.CartView;
import com.example.shop.security.SessionUser;
import com.example.shop.service.CartService;
import com.example.shop.web.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 购物车。用户身份只从会话推导，接口不接收 userId（AGENTS.md R-03）。
 * 所有写操作返回最新整车视图，前端无需再发一次查询。
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<CartView> view(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current) {
        return ApiResponse.ok(cartService.view(current.id()));
    }

    @PostMapping("/items")
    public ApiResponse<CartView> add(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                     @Valid @RequestBody CartAddRequest request) {
        return ApiResponse.ok(cartService.add(current.id(), request));
    }

    @PutMapping("/items/{itemId}")
    public ApiResponse<CartView> updateQuantity(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                                @PathVariable Long itemId,
                                                @Valid @RequestBody CartQuantityRequest request) {
        return ApiResponse.ok(cartService.updateQuantity(current.id(), itemId, request.quantity()));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartView> remove(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                        @PathVariable Long itemId) {
        return ApiResponse.ok(cartService.remove(current.id(), itemId));
    }
}
