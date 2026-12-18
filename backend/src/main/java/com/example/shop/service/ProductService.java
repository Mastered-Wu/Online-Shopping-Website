package com.example.shop.service;

import com.example.shop.common.BusinessException;
import com.example.shop.common.PageView;
import com.example.shop.domain.Product;
import com.example.shop.domain.ProductStatus;
import com.example.shop.dto.ProductSaveRequest;
import com.example.shop.dto.ProductView;
import com.example.shop.repository.CartItemRepository;
import com.example.shop.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 50;
    /** 库存上限，与单次补货上限一样只为防溢出。 */
    private static final int MAX_STOCK = 1_000_000;

    private final ProductRepository products;
    private final CartItemRepository carts;

    public ProductService(ProductRepository products, CartItemRepository carts) {
        this.products = products;
        this.carts = carts;
    }

    /** 顾客端列表：只返回在售商品，支持名称前缀查询。 */
    @Transactional(readOnly = true)
    public PageView<ProductView> listOnSale(String keyword, int page, int size) {
        Pageable pageable = pageable(page, size);
        String prefix = normalize(keyword);
        Page<Product> result = prefix == null
                ? products.findByStatus(ProductStatus.ON_SALE, pageable)
                : products.findByStatusAndNameStartingWith(ProductStatus.ON_SALE, prefix, pageable);
        return pageView(result, page);
    }

    /**
     * 商品详情：下架商品仍可查看（用于提示"已下架"），但不可加购。
     */
    @Transactional(readOnly = true)
    public ProductView detail(Long id) {
        return ProductView.of(require(id));
    }

    /** 管理端列表：可按状态筛选，可看下架商品。 */
    @Transactional(readOnly = true)
    public PageView<ProductView> listForAdmin(String keyword, String status, int page, int size) {
        Pageable pageable = pageable(page, size);
        String prefix = normalize(keyword);
        ProductStatus parsed = status == null || status.isBlank() ? null : parseStatus(status);

        Page<Product> result;
        if (parsed != null && prefix != null) {
            result = products.findByStatusAndNameStartingWith(parsed, prefix, pageable);
        } else if (parsed != null) {
            result = products.findByStatus(parsed, pageable);
        } else {
            result = products.findAll(pageable);
        }
        return pageView(result, page);
    }

    @Transactional
    public ProductView create(ProductSaveRequest request) {
        Product product = new Product();
        apply(product, request);
        product.setStatus(request.status() == null || request.status().isBlank()
                ? ProductStatus.ON_SALE
                : parseStatus(request.status()));
        return ProductView.of(products.save(product));
    }

    /** 改价/改名只影响后续订单，历史订单依赖 order_items 快照（AGENTS.md R-10）。 */
    @Transactional
    public ProductView update(Long id, ProductSaveRequest request) {
        Product product = require(id);
        apply(product, request);
        if (request.status() != null && !request.status().isBlank()) {
            product.setStatus(parseStatus(request.status()));
        }
        return ProductView.of(products.save(product));
    }

    @Transactional
    public ProductView changeStatus(Long id, String status) {
        Product product = require(id);
        product.setStatus(parseStatus(status));
        return ProductView.of(products.save(product));
    }

    /**
     * 管理员补货：在现有库存上累加，不对历史订单或价格产生任何影响。
     * 入库数量由服务端校验上限，避免把 INT 列写溢出。
     */
    @Transactional
    public ProductView restock(Long id, int quantity) {
        Product product = require(id);
        if ((long) product.getStock() + quantity > MAX_STOCK) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "补货后库存不能超过 " + MAX_STOCK);
        }
        products.addStock(id, quantity);
        return ProductView.of(require(id));
    }

    /**
     * 删除商品：已被历史订单引用的只能下架，不得物理删除（AGENTS.md R-11）。
     */
    @Transactional
    public void delete(Long id) {
        Product product = require(id);
        if (products.countOrderItemRefs(id) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "该商品已有历史订单引用，只能下架，不能删除");
        }
        // 购物车项对商品是 FK RESTRICT，先清理再删商品
        carts.deleteByProductId(id);
        products.delete(product);
    }

    private void apply(Product product, ProductSaveRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setImageUrl(request.imageUrl());
    }

    private Product require(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "商品不存在"));
    }

    private ProductStatus parseStatus(String raw) {
        try {
            return ProductStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "状态取值不合法，只允许 ON_SALE / OFF_SHELF");
        }
    }

    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        return PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "id"));
    }

    private PageView<ProductView> pageView(Page<Product> result, int page) {
        return new PageView<>(
                Math.max(page, 1),
                result.getSize(),
                result.getTotalElements(),
                result.getContent().stream().map(ProductView::of).toList()
        );
    }

    private String normalize(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
