-- ============================================================
-- V2 演示数据：分类 + 商品
-- 执行：mysql -u root -p shop < db/migration/V2__seed_products.sql
-- 幂等：使用固定主键 + INSERT IGNORE，可重复执行
--
-- 说明：管理员账号不在此处插入。BCrypt 哈希应由应用启动时初始化
--      （T1.1 DataInitializer），避免把口令哈希固化进仓库脚本。
-- ============================================================

SET NAMES utf8mb4;

INSERT IGNORE INTO `categories` (`id`, `name`, `status`, `sort_order`) VALUES
    (1, '数码配件', 'ACTIVE', 10),
    (2, '家居日用', 'ACTIVE', 20),
    (3, '文具办公', 'ACTIVE', 30);

INSERT IGNORE INTO `products`
    (`id`, `name`, `description`, `price`, `stock`, `category_id`, `image_url`, `status`) VALUES
    (1,  '无线蓝牙耳机 Air Pro',   '主动降噪，续航 30 小时，支持双设备连接。',            299.00, 120, 1, 'https://picsum.photos/seed/shop01/600/400', 'ON_SALE'),
    (2,  '机械键盘 87 键 茶轴',    '全键无冲，PBT 键帽，Type-C 可拆卸线缆。',              349.00,  60, 1, 'https://picsum.photos/seed/shop02/600/400', 'ON_SALE'),
    (3,  '便携充电宝 20000mAh',    '双向快充，可上飞机，带数显电量。',                      159.00, 200, 1, 'https://picsum.photos/seed/shop03/600/400', 'ON_SALE'),
    (4,  'USB-C 65W 氮化镓充电器', '单口 65W，兼容笔记本与手机，体积小巧。',                 99.00, 150, 1, 'https://picsum.photos/seed/shop04/600/400', 'ON_SALE'),
    (5,  '智能手环 5 代',          '心率与血氧监测，14 天续航，5ATM 防水。',                199.00,  80, 1, 'https://picsum.photos/seed/shop05/600/400', 'ON_SALE'),
    (6,  '桌面显示器增高支架',     '实木材质，双层收纳，适配 27 英寸以内显示器。',          129.00,  45, 2, 'https://picsum.photos/seed/shop06/600/400', 'ON_SALE'),
    (7,  '真空保温杯 500ml',       '316 不锈钢内胆，保温 12 小时，一键开盖。',               79.00, 300, 2, 'https://picsum.photos/seed/shop07/600/400', 'ON_SALE'),
    (8,  '磨砂玻璃冷水壶 1.2L',    '耐冷热温差，配不锈钢滤网，可直火加热。',                 59.00, 180, 2, 'https://picsum.photos/seed/shop08/600/400', 'ON_SALE'),
    (9,  '记忆棉办公靠垫',         '人体工学曲线，慢回弹内芯，可拆洗外套。',                 89.00,  90, 2, 'https://picsum.photos/seed/shop09/600/400', 'ON_SALE'),
    (10, '极简护眼台灯',           '无频闪，三档色温，可折叠收纳。',                        139.00,  70, 2, 'https://picsum.photos/seed/shop10/600/400', 'ON_SALE'),
    (11, 'A5 硬面笔记本',          '100g 米白纸，180 度平摊，附索引页。',                    25.00, 500, 3, 'https://picsum.photos/seed/shop11/600/400', 'ON_SALE'),
    (12, '中性笔 0.5mm 十支装',    '速干墨水，握感舒适，适合长时间书写。',                   19.90, 800, 3, 'https://picsum.photos/seed/shop12/600/400', 'ON_SALE'),
    -- 边界数据：用于验证「库存不足」反例
    (13, '帆布托特包 加厚款',      '16 盎司加厚帆布，可装 14 英寸笔记本。（库存为 0，用于测试）', 69.00, 0, 2, 'https://picsum.photos/seed/shop13/600/400', 'ON_SALE'),
    -- 边界数据：用于验证「下架商品不可加购」
    (14, '限定款金属书签（已下架）', '黄铜材质，激光雕刻。（已下架，用于测试）',               49.00,  25, 3, 'https://picsum.photos/seed/shop14/600/400', 'OFF_SHELF');
