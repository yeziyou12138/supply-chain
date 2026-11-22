-- ==========================================
-- 项目1 种子数据（compose 首次启动随 schema.sql 自动执行）
-- 覆盖招牌盘点场景：物流异常 / 库存预警 / 库存不足 / 正常 四类订单
-- 说明：用户表不在此插入密码哈希；compose 启动后先调 /user/register
--       注册 zhangsan / 123456（自增 id=1，对应下面订单的 user_id）。
-- ==========================================

USE supply_chain;

-- 商品
INSERT IGNORE INTO product (id, name, price, description, status, create_time, update_time) VALUES
(1, '无线蓝牙耳机', 199.00, '入耳式降噪蓝牙耳机', 1, NOW(), NOW()),
(2, '智能保温杯',   89.00,  '316 不锈钢保温水杯', 1, NOW(), NOW()),
(3, '便携充电宝',   129.00, '20000mAh 大容量移动电源', 1, NOW(), NOW());

-- 库存：product1 余量 1（偏低），product3 余量 8（预警线 10 以内），product2 充足
INSERT IGNORE INTO stock (id, product_id, quantity, warn_threshold, create_time, update_time) VALUES
(1, 1, 1,  10, NOW(), NOW()),
(2, 2, 25, 10, NOW(), NOW()),
(3, 3, 8,  10, NOW(), NOW());

-- 在途订单（status：1待付款 2已付款 3已发货；4已完成 5已取消 不纳入盘点）
INSERT IGNORE INTO `order` (id, order_no, user_id, product_id, quantity, total_price, status, create_time, update_time) VALUES
(1, 'SO20261122001', 1, 1, 2, 398.00, 3, NOW(), NOW()),  -- 物流异常 + 库存不足 + 预警
(2, 'SO20261122002', 1, 2, 1,  89.00, 3, NOW(), NOW()),  -- 正常
(3, 'SO20261122003', 1, 3, 1, 129.00, 2, NOW(), NOW()),  -- 库存预警
(4, 'SO20261122004', 1, 1, 1, 199.00, 3, NOW(), NOW()),  -- 库存预警
(5, 'SO20261122005', 1, 2, 3, 267.00, 3, NOW(), NOW()),  -- 正常
(6, 'SO20261122006', 1, 3, 2, 258.00, 2, NOW(), NOW());  -- 库存预警

-- 物流（status：1待揽收 2运输中 3已签收 4异常；exception：0正常 1异常）
INSERT IGNORE INTO logistics (id, order_no, tracking_no, status, eta, exception, create_time, update_time) VALUES
(1, 'SO20261122001', 'SF1001', 4, NULL, 1, NOW(), NOW()),
(2, 'SO20261122002', 'SF1002', 2, NULL, 0, NOW(), NOW()),
(3, 'SO20261122003', 'SF1003', 1, NULL, 0, NOW(), NOW()),
(4, 'SO20261122004', 'SF1004', 2, NULL, 0, NOW(), NOW()),
(5, 'SO20261122005', 'SF1005', 2, NULL, 0, NOW(), NOW()),
(6, 'SO20261122006', 'SF1006', 1, NULL, 0, NOW(), NOW());
