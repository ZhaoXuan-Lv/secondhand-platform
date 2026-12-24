-- =====================================================
-- 校园二手交易平台 — MySQL 8.0 数据库初始化脚本
-- 创建数据库 secondplatform、6 张表，并写入默认分类
-- 用法：用 MySQL 客户端（如 mysql 命令行、DBeaver）执行本脚本
-- =====================================================

-- 客户端连接使用 utf8mb4，避免 Docker 初始化时中文分类乱码
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS secondplatform
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE secondplatform;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS t_user (
    id          INT UNSIGNED    NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)     NOT NULL UNIQUE,
    password    VARCHAR(100)    NOT NULL COMMENT 'BCrypt 加密后的密码',
    nickname    VARCHAR(50)     NULL,
    email       VARCHAR(100)    NULL,
    phone       VARCHAR(20)     NULL,
    avatar      VARCHAR(500)    NULL COMMENT '头像 URL',
    role        TINYINT         NOT NULL DEFAULT 0 COMMENT '0=普通用户, 1=管理员',
    status      TINYINT         NOT NULL DEFAULT 0 COMMENT '0=正常, 1=禁用',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 商品分类表
CREATE TABLE IF NOT EXISTS t_category (
    id         INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(50)  NOT NULL UNIQUE,
    sort_order INT          NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- 3. 商品表
CREATE TABLE IF NOT EXISTS t_product (
    id             INT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id        INT UNSIGNED  NOT NULL COMMENT '卖家',
    category_id    INT UNSIGNED  NULL COMMENT '分类',
    title          VARCHAR(200)  NOT NULL,
    description    TEXT          NULL,
    price          DECIMAL(10,2) NOT NULL,
    original_price DECIMAL(10,2) NULL COMMENT '原价',
    images         JSON          NULL COMMENT '图片 URL 数组',
    status         TINYINT       NOT NULL DEFAULT 0 COMMENT '0=在售, 1=已售, 2=下架, 3=已删除',
    view_count     INT           NOT NULL DEFAULT 0 COMMENT '浏览次数',
    stock          INT           NOT NULL DEFAULT 1 COMMENT '库存',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_user     FOREIGN KEY (user_id)     REFERENCES t_user(id),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES t_category(id),
    INDEX idx_product_status_time (status, create_time),
    INDEX idx_product_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 4. 购物车表
CREATE TABLE IF NOT EXISTS t_cart (
    id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     INT UNSIGNED NOT NULL,
    product_id  INT UNSIGNED NOT NULL,
    quantity    INT          NOT NULL DEFAULT 1,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cart_user    FOREIGN KEY (user_id)    REFERENCES t_user(id),
    CONSTRAINT fk_cart_product FOREIGN KEY (product_id) REFERENCES t_product(id),
    UNIQUE KEY uk_cart_user_product (user_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 5. 订单表
CREATE TABLE IF NOT EXISTS t_order (
    id           INT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no     VARCHAR(50)   NOT NULL UNIQUE COMMENT '订单号',
    buyer_id     INT UNSIGNED  NOT NULL COMMENT '买家',
    seller_id    INT UNSIGNED  NOT NULL COMMENT '卖家',
    product_id   INT UNSIGNED  NOT NULL,
    quantity     INT           NOT NULL DEFAULT 1,
    total_price  DECIMAL(10,2) NOT NULL COMMENT '成交总价快照',
    status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0=待付款, 1=已付款/待发货, 2=已发货, 3=已确认收货, 4=已取消',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pay_time     DATETIME      NULL,
    ship_time    DATETIME      NULL,
    confirm_time DATETIME      NULL,
    CONSTRAINT fk_order_buyer   FOREIGN KEY (buyer_id)   REFERENCES t_user(id),
    CONSTRAINT fk_order_seller  FOREIGN KEY (seller_id)  REFERENCES t_user(id),
    CONSTRAINT fk_order_product FOREIGN KEY (product_id) REFERENCES t_product(id),
    INDEX idx_order_buyer (buyer_id, status),
    INDEX idx_order_seller (seller_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 6. 商品评价表
CREATE TABLE IF NOT EXISTS t_comment (
    id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id  INT UNSIGNED NOT NULL,
    user_id     INT UNSIGNED NOT NULL COMMENT '评价人（须有已完成订单）',
    rating      TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 1-5',
    content     VARCHAR(500) NOT NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_comment_product FOREIGN KEY (product_id) REFERENCES t_product(id),
    CONSTRAINT fk_comment_user    FOREIGN KEY (user_id)    REFERENCES t_user(id),
    INDEX idx_comment_product (product_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价表';

-- 默认分类（已存在则忽略）
INSERT IGNORE INTO t_category (name, sort_order) VALUES
    ('教材教辅', 1), ('电子产品', 2), ('生活用品', 3),
    ('运动器材', 4), ('服饰鞋包', 5), ('其他', 6);

-- 验证
SHOW TABLES;

-- =====================================================
-- FinanceManager 云账号 / 云备份（与二手平台用户表隔离）
-- =====================================================
CREATE TABLE IF NOT EXISTS t_finance_user (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)     NOT NULL UNIQUE,
    password    VARCHAR(100)    NOT NULL COMMENT 'BCrypt 加密后的密码',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 用户表';

CREATE TABLE IF NOT EXISTS t_finance_session (
    token_hash  CHAR(64)        NOT NULL PRIMARY KEY COMMENT '登录令牌的 SHA-256',
    user_id     BIGINT UNSIGNED NOT NULL,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at  DATETIME        NOT NULL,
    CONSTRAINT fk_finance_session_user FOREIGN KEY (user_id) REFERENCES t_finance_user(id) ON DELETE CASCADE,
    INDEX idx_finance_session_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 登录令牌';

CREATE TABLE IF NOT EXISTS t_finance_backup (
    user_id     BIGINT UNSIGNED NOT NULL PRIMARY KEY,
    payload     LONGTEXT        NOT NULL COMMENT '客户端全量备份 JSON 字符串',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_finance_backup_user FOREIGN KEY (user_id) REFERENCES t_finance_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 全量数据备份';
