-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS seata_demo DEFAULT CHARSET utf8mb4;

-- 2. 进入数据库
USE seata_demo;

-- 3. 创建库存表
CREATE TABLE `stock_tbl` (
                             `id` int(11) NOT NULL AUTO_INCREMENT,
                             `commodity_code` varchar(255) DEFAULT NULL COMMENT '商品编码',
                             `count` int(11) DEFAULT 0 COMMENT '库存数量',
                             PRIMARY KEY (`id`),
                             UNIQUE KEY (`commodity_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 初始化一条数据（商品 1001，库存 100）
INSERT INTO `stock_tbl` (`commodity_code`, `count`) VALUES ('1001', 100);