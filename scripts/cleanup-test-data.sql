-- 清理冒烟测试产生的数据（seller_* / buyer_* 账号，及其商品、订单、评价、购物车）
-- 用法：在 secondplatform 库执行（secondhand_app 账号即可）
USE secondplatform;

-- 评价：来自测试用户，或评价的是测试商品
DELETE c FROM t_comment c
JOIN t_user u ON u.id = c.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

DELETE c FROM t_comment c
JOIN t_product p ON p.id = c.product_id
JOIN t_user u ON u.id = p.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

-- 订单：买家/卖家是测试用户，或商品属于测试用户
DELETE o FROM t_order o
JOIN t_user ub ON ub.id = o.buyer_id
WHERE ub.username REGEXP '^(seller|buyer)_[0-9]+$';

DELETE o FROM t_order o
JOIN t_user us ON us.id = o.seller_id
WHERE us.username REGEXP '^(seller|buyer)_[0-9]+$';

DELETE o FROM t_order o
JOIN t_product p ON p.id = o.product_id
JOIN t_user u ON u.id = p.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

-- 购物车
DELETE ca FROM t_cart ca
JOIN t_user u ON u.id = ca.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

DELETE ca FROM t_cart ca
JOIN t_product p ON p.id = ca.product_id
JOIN t_user u ON u.id = p.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

-- 商品（测试用户发布的）
DELETE p FROM t_product p
JOIN t_user u ON u.id = p.user_id
WHERE u.username REGEXP '^(seller|buyer)_[0-9]+$';

-- 测试账号本身
DELETE FROM t_user WHERE username REGEXP '^(seller|buyer)_[0-9]+$';

-- 清理结果
SELECT COUNT(*) AS users_left FROM t_user;
SELECT COUNT(*) AS products_left FROM t_product;
SELECT COUNT(*) AS orders_left FROM t_order;
SELECT COUNT(*) AS comments_left FROM t_comment;
SELECT id, username, nickname FROM t_user ORDER BY id;
SELECT id, user_id, title, status, stock FROM t_product ORDER BY id;
