package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import com.example.shop.common.PageView;
import com.example.shop.dto.ProductSaveRequest;
import com.example.shop.dto.ProductStatusRequest;
import com.example.shop.dto.ProductView;
import com.example.shop.dto.RestockRequest;
import com.example.shop.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端商品目录。整段 /api/admin/** 由 AuthInterceptor 校验 ADMIN 角色，
 * 顾客调用一律 403（AGENTS.md R-02：前端隐藏入口不构成访问控制）。
 */
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageView<ProductView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(productService.listForAdmin(keyword, status, page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductView> create(@Valid @RequestBody ProductSaveRequest request) {
        return ApiResponse.ok(productService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductView> update(@PathVariable Long id, @Valid @RequestBody ProductSaveRequest request) {
        return ApiResponse.ok(productService.update(id, request));
    }

    /** 上下架：body {"status":"OFF_SHELF"} 或 {"status":"ON_SALE"}。 */
    @PatchMapping("/{id}/status")
    public ApiResponse<ProductView> changeStatus(@PathVariable Long id,
                                                 @Valid @RequestBody ProductStatusRequest request) {
        return ApiResponse.ok(productService.changeStatus(id, request.status()));
    }

    /** 补货：body {"quantity":10}，在现有库存上累加。 */
    @PostMapping("/{id}/restock")
    public ApiResponse<ProductView> restock(@PathVariable Long id,
                                            @Valid @RequestBody RestockRequest request) {
        return ApiResponse.ok(productService.restock(id, request.quantity()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.ok();
    }
}
