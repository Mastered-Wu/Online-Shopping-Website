-- ============================================================
-- 以 root 执行一次的初始化脚本：创建数据库与应用账号
-- 用法：mysql -u root -p < db/init_database.sql
-- 注意：执行前把下面的 shop_app 密码改成你自己的强密码，
--       并同步写入本地 .env 的 DB_PASSWORD（.env 不入库）
-- ============================================================

CREATE DATABASE IF NOT EXISTS `shop`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

-- 应用专用账号：只授予本库权限，禁止用 root 跑应用（AGENTS.md §2.1）
CREATE USER IF NOT EXISTS 'shop_app'@'localhost' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';
CREATE USER IF NOT EXISTS 'shop_app'@'%' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE ON `shop`.* TO 'shop_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON `shop`.* TO 'shop_app'@'%';

FLUSH PRIVILEGES;
