-- ============================================================
-- V1 初始表结构（MySQL 8.0 / InnoDB / utf8mb4）
-- 对应 AGENTS.md §5「数据表最低约束」与 project-plan.md §6
-- 执行：mysql -u root -p shop < db/migration/V1__init_schema.sql
-- ============================================================

SET NAMES utf8mb4;

-- ---------- 用户 ----------
CREATE TABLE IF NOT EXISTS `users` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `username`      VARCHAR(50)  NOT NULL COMMENT '登录账号',
    `email`         VARCHAR(120) NOT NULL COMMENT '用于发货通知',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希，禁止明文',
    `role`          ENUM('CUSTOMER','ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    `status`        ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_username` (`username`),
    UNIQUE KEY `uk_users_email` (`email`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户';

-- ---------- 商品分类（首版界面不展示，仅保留结构） ----------
CREATE TABLE IF NOT EXISTS `categories` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT,
    `name`       VARCHAR(50) NOT NULL,
    `status`     ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE',
    `sort_order` INT         NOT NULL DEFAULT 0,
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_categories_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品分类';

-- ---------- 商品 ----------
CREATE TABLE IF NOT EXISTS `products` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(120)  NOT NULL,
    `description` TEXT          NULL,
    `price`       DECIMAL(10,2) NOT NULL COMMENT '定点数，禁止 FLOAT/DOUBLE',
    `stock`       INT           NOT NULL DEFAULT 0,
    `category_id` BIGINT        NULL,
    `image_url`   VARCHAR(255)  NULL,
    `status`      ENUM('ON_SALE','OFF_SHELF') NOT NULL DEFAULT 'ON_SALE',
    `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_products_name` (`name`),
    KEY `idx_products_status` (`status`),
    KEY `idx_products_category` (`category_id`),
    CONSTRAINT `ck_products_price` CHECK (`price` >= 0),
    CONSTRAINT `ck_products_stock` CHECK (`stock` >= 0),
    CONSTRAINT `fk_products_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品';

-- ---------- 购物车项 ----------
CREATE TABLE IF NOT EXISTS `cart_items` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `product_id` BIGINT   NOT NULL,
    `quantity`   INT      NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_user_product` (`user_id`, `product_id`),
    CONSTRAINT `ck_cart_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_cart_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '购物车项';

-- ---------- 订单 ----------
CREATE TABLE IF NOT EXISTS `orders` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `order_no`      VARCHAR(32)   NOT NULL COMMENT '对外展示的订单号',
    `user_id`       BIGINT        NOT NULL,
    `total_amount`  DECIMAL(10,2) NOT NULL COMMENT '后端重算结果',
    `status`        ENUM('PENDING_PAYMENT','PAID','SHIPPED','COMPLETED','CANCELLED')
                                  NOT NULL DEFAULT 'PENDING_PAYMENT',
    `paid_at`       DATETIME      NULL COMMENT '统计口径依据（D-05）',
    `shipped_at`    DATETIME      NULL,
    `completed_at`  DATETIME      NULL,
    `cancelled_at`  DATETIME      NULL,
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_orders_no` (`order_no`),
    KEY `idx_orders_user_created` (`user_id`, `created_at`),
    KEY `idx_orders_status_paid` (`status`, `paid_at`),
    CONSTRAINT `ck_orders_amount` CHECK (`total_amount` >= 0),
    CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单';

-- ---------- 订单明细（含下单快照） ----------
CREATE TABLE IF NOT EXISTS `order_items` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT        NOT NULL,
    `product_id`   BIGINT        NOT NULL,
    `product_name` VARCHAR(120)  NOT NULL COMMENT '快照：不随商品改名变化',
    `unit_price`   DECIMAL(10,2) NOT NULL COMMENT '快照：不随商品改价变化',
    `quantity`     INT           NOT NULL,
    `subtotal`     DECIMAL(10,2) NOT NULL,
    `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_items_order` (`order_id`),
    KEY `idx_items_product` (`product_id`),
    CONSTRAINT `ck_items_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `ck_items_subtotal` CHECK (`subtotal` >= 0),
    CONSTRAINT `fk_items_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单明细';

-- ---------- 通知记录 ----------
CREATE TABLE IF NOT EXISTS `notification_logs` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`      BIGINT       NOT NULL,
    `to_email`      VARCHAR(120) NOT NULL,
    `type`          ENUM('SHIPMENT') NOT NULL DEFAULT 'SHIPMENT',
    `status`        ENUM('SENT','FAILED') NOT NULL,
    `error_message` VARCHAR(500) NULL,
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_notif_order` (`order_id`),
    KEY `idx_notif_status` (`status`, `created_at`),
    CONSTRAINT `fk_notif_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '邮件通知记录';
