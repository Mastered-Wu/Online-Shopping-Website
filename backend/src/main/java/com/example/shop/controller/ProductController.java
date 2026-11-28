package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import com.example.shop.common.PageView;
import com.example.shop.dto.ProductView;
import com.example.shop.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端商品浏览。公开接口（AuthInterceptor 白名单），无需登录。
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 商品列表：只返回在售商品。keyword 为名称前缀匹配，空则不过滤。
     */
    @GetMapping
    public ApiResponse<PageView<ProductView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(productService.listOnSale(keyword, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductView> detail(@PathVariable Long id) {
        return ApiResponse.ok(productService.detail(id));
    }
}
