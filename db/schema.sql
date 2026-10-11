-- ==========================================
-- 项目1：精简版智能供应链业务管理平台
-- 数据库初始化脚本（六张表）
-- ==========================================

CREATE DATABASE IF NOT EXISTS supply_chain DEFAULT CHARACTER SET utf8mb4;

USE supply_chain;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS user
(
    id          bigint AUTO_INCREMENT PRIMARY KEY,
    username    varchar(50)  NOT NULL UNIQUE,
    password    varchar(100) NOT NULL,
    create_time datetime,
    update_time datetime,
    deleted     tinyint DEFAULT 0
);

-- 2. 商品表
CREATE TABLE IF NOT EXISTS product
(
    id          bigint AUTO_INCREMENT PRIMARY KEY,
    name        varchar(100)  NOT NULL,
    price       decimal(10,2) NOT NULL,
    description varchar(255),
    status      tinyint DEFAULT 1,
    create_time datetime,
    update_time datetime,
    deleted     tinyint DEFAULT 0
);

-- 3. 库存表（一个商品一条记录）
CREATE TABLE IF NOT EXISTS stock
(
    id             bigint AUTO_INCREMENT PRIMARY KEY,
    product_id     bigint NOT NULL UNIQUE,
    quantity       int    DEFAULT 0,
    warn_threshold int    DEFAULT 10,
    create_time    datetime,
    update_time    datetime,
    deleted        tinyint DEFAULT 0
);

-- 4. 库存流水表（每次变动都记账）
CREATE TABLE IF NOT EXISTS stock_log
(
    id              bigint AUTO_INCREMENT PRIMARY KEY,
    product_id      bigint      NOT NULL,
    change_quantity int         NOT NULL,
    type            tinyint     NOT NULL COMMENT '1=入库 2=出库',
    order_no        varchar(50),
    create_time     datetime,
    deleted         tinyint DEFAULT 0
);

-- 5. 订单表（order 是关键字，必须反引号）
CREATE TABLE IF NOT EXISTS `order`
(
    id          bigint AUTO_INCREMENT PRIMARY KEY,
    order_no    varchar(50)   NOT NULL UNIQUE,
    user_id     bigint        NOT NULL,
    product_id  bigint        NOT NULL,
    quantity    int           NOT NULL,
    total_price decimal(10,2) NOT NULL,
    status      tinyint       DEFAULT 1 COMMENT '1待付款 2已付款 3已发货 4已完成 5已取消',
    create_time datetime,
    update_time datetime,
    deleted     tinyint DEFAULT 0
);

-- 6. 物流表（给项目3 的 AI Agent 用）
CREATE TABLE IF NOT EXISTS logistics
(
    id          bigint AUTO_INCREMENT PRIMARY KEY,
    order_no    varchar(50) NOT NULL,
    tracking_no varchar(50) NOT NULL UNIQUE,
    status      tinyint DEFAULT 1 COMMENT '1待揽收 2运输中 3已签收 4异常',
    eta         datetime,
    exception   tinyint DEFAULT 0 COMMENT '0正常 1异常',
    create_time datetime,
    update_time datetime,
    deleted     tinyint DEFAULT 0
);
