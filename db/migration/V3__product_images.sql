-- 2026-12-18: 把 14 件商品的占位图（picsum）换成自托管的真实商品图
-- 图片文件位于 frontend/public/images/products/p{N}.jpg，构建后随前端一起部署到 /images/products/。
-- 本脚本只更新 image_url，不修改商品名称/价格/库存；可重复执行。

UPDATE `products` SET `image_url` = '/images/products/p1.jpg'  WHERE `id` = 1;
UPDATE `products` SET `image_url` = '/images/products/p2.jpg'  WHERE `id` = 2;
UPDATE `products` SET `image_url` = '/images/products/p3.jpg'  WHERE `id` = 3;
UPDATE `products` SET `image_url` = '/images/products/p4.jpg'  WHERE `id` = 4;
UPDATE `products` SET `image_url` = '/images/products/p5.jpg'  WHERE `id` = 5;
UPDATE `products` SET `image_url` = '/images/products/p6.jpg'  WHERE `id` = 6;
UPDATE `products` SET `image_url` = '/images/products/p7.jpg'  WHERE `id` = 7;
UPDATE `products` SET `image_url` = '/images/products/p8.jpg'  WHERE `id` = 8;
UPDATE `products` SET `image_url` = '/images/products/p9.jpg'  WHERE `id` = 9;
UPDATE `products` SET `image_url` = '/images/products/p10.jpg' WHERE `id` = 10;
UPDATE `products` SET `image_url` = '/images/products/p11.jpg' WHERE `id` = 11;
UPDATE `products` SET `image_url` = '/images/products/p12.jpg' WHERE `id` = 12;
UPDATE `products` SET `image_url` = '/images/products/p13.jpg' WHERE `id` = 13;
UPDATE `products` SET `image_url` = '/images/products/p14.jpg' WHERE `id` = 14;
