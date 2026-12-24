# 校园二手交易平台（SecondHandPlatform）

一个基于 **Spring Boot 3 + MyBatis + MySQL 8** 的校园二手交易网站，支持用户注册登录、商品发布/搜索/筛选、购物车、订单状态流转、商品评价等完整交易链路。前端使用原生 HTML / CSS / JavaScript，由 Spring Boot 内嵌 Tomcat 直接托管。

后端按 Controller → Service → Mapper（MyBatis）→ MySQL 分层；前端是同源部署的单页应用（hash 路由）。

同一个 Spring Boot 服务还提供 **FinanceManager Android App 的云账号与全量备份接口**（`/api/finance/...`，独立表、Bearer token）。

## 技术栈

| 层 | 技术 |
|---|---|
| 语言 / 框架 | Java 21、Spring Boot 3.3.5、Spring MVC |
| 持久层 | MyBatis 3.0.4（XML Mapper）、MySQL 8、HikariCP |
| 安全 | BCrypt 密码加密（spring-security-crypto）、HttpSession 登录态（二手平台）；Bearer token（FinanceManager，服务端只存 SHA-256，30 天过期）、参数校验（Bean Validation） |
| 接口文档 | springdoc-openapi（Swagger UI） |
| 前端 | 原生 HTML / CSS / JavaScript（单页应用，hash 路由） |
| 测试 | JUnit 5 + Mockito 单元测试；Python 接口冒烟测试脚本 |
| 部署 | Dockerfile、Docker Compose（MySQL + 后端 + Nginx）、GitHub Actions CI |

## 功能与设计亮点

- **商品**：关键词搜索、分类筛选、价格/热度排序、分页；发布 / 编辑 / 上下架 / 删除
- **购物车**：同商品自动合并数量，加购和改数量时校验库存与商品状态
- **订单**：下单时「扣库存 + 写订单」在同一个事务里，用带条件的原子 UPDATE（`stock >= ?`）防超卖
- **订单状态机**：待付款 → 待发货 → 已发货 → 已确认收货；仅待付款可取消，取消后恢复库存
- **权限**：只能修改自己的商品；只有买家能支付 / 确认收货；只有卖家能发货
- **评价**：确认收货后才能评价商品（`t_comment` 表）
- **安全**：BCrypt 密码加密、Bean Validation 参数校验、统一返回格式、全局异常处理
- **接口文档**：Swagger UI
- **测试**：JUnit 5 + Mockito 单元测试，接口冒烟测试脚本
- **部署**：Dockerfile、Docker Compose（MySQL + 后端 + Nginx）、GitHub Actions CI
- **FinanceManager 扩展**：独立云账号（注册 / 登录 / 退出 / me）与每账号一份的全量 JSON 备份（读取 / 保存），使用 Bearer token

## 目录结构

```
secondhand-platform/
├─ pom.xml
├─ Dockerfile / docker-compose.yml / nginx.conf
├─ db/init-mysql.sql              # 建库 + 建表 + 默认分类
├─ db/finance-upgrade.sql         # 已有库升级：FinanceManager 的 3 张表（可重复执行）
├─ scripts/smoke_test.py          # 接口冒烟测试（需先启动应用）
├─ .github/workflows/ci.yml      # push 自动测试 + 打包
└─ src/
   ├─ main/java/com/secondhand/
   │  ├─ controller/             # 8 个 REST Controller（含 FinanceManager 账号 / 备份）
   │  ├─ service/                # 业务逻辑（事务、状态机、权限）
   │  ├─ mapper/                 # MyBatis Mapper 接口
   │  ├─ entity/  dto/  common/  # 实体 / 请求对象 / 统一返回与异常
   └─ main/resources/
      ├─ application.yml
      ├─ mapper/*.xml            # MyBatis SQL
      └─ static/                 # index.html + app.js + style.css
```

## 快速开始（本地）

1. 安装 MySQL 8，执行 `db/init-mysql.sql` 建库建表（库名 `secondplatform`）。
2. 设置数据库账号（或使用默认本地账号）：
   ```bash
   export DB_USERNAME=secondhand_app
   export DB_PASSWORD=SecondHand@2026
   # 可选：DB_URL=jdbc:mysql://localhost:3306/secondplatform?...
   ```
3. 启动：
   ```bash
   mvn spring-boot:run
   ```
4. 打开 <http://localhost:8080> 即可使用；接口文档在 <http://localhost:8080/swagger-ui.html>。

## Docker 部署

```bash
# 在项目根目录修改两个密码环境变量
export MYSQL_ROOT_PASSWORD='自己的强密码'
export DB_PASSWORD='自己的数据库密码'

docker compose up -d --build
```

- 访问 `http://服务器IP/`（Nginx → 后端 8080）
- 首次启动 MySQL 容器会自动执行 `db/init-mysql.sql`
- 已有数据库升级：执行 `docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" secondplatform' < db/finance-upgrade.sql`（`init-mysql.sql` 也已包含 FinanceManager 的 3 张表）
- MySQL 端口不对外暴露；云服务器安全组只需放行 22 / 80
- 若服务器内存较小，可在 compose 里给 backend 加 JVM 参数 `-Xmx256m`

当前线上部署：<http://123.206.214.136>。服务器目前只开放 HTTP 80；正式使用时应在 Nginx 前补 HTTPS。

## 主要接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/login` | 登录（写入 Session） |
| POST | `/api/auth/logout` | 退出 |
| GET | `/api/auth/me` | 当前登录用户 |
| GET | `/api/categories` | 分类列表 |
| GET | `/api/products` | 商品搜索：`keyword`、`categoryId`、`sort`、`page`、`size` |
| GET | `/api/products/{id}` | 商品详情（浏览量 +1） |
| POST | `/api/products` | 发布商品（需登录） |
| PUT | `/api/products/{id}` | 编辑商品（仅发布者） |
| PUT | `/api/products/{id}/status?status=` | 上架(0) / 下架(2) |
| DELETE | `/api/products/{id}` | **删除上架记录**（逻辑删除，status=3，不再显示在「我的发布」） |
| GET | `/api/products/mine` | 我的发布 |
| GET | `/api/cart` | 购物车列表 |
| POST | `/api/cart` | 加入购物车 |
| PUT | `/api/cart/{id}` | 修改数量 |
| DELETE | `/api/cart/{id}` | 删除购物车项 |
| POST | `/api/orders` | 下单（事务 + 原子扣库存） |
| GET | `/api/orders` | 订单列表：`role=buyer/seller`、`status`、`page`、`size` |
| GET | `/api/orders/{id}` | 订单详情 |
| POST | `/api/orders/{id}/pay` | 支付（买家） |
| POST | `/api/orders/{id}/ship` | 发货（卖家） |
| POST | `/api/orders/{id}/confirm` | 确认收货（买家） |
| POST | `/api/orders/{id}/cancel` | 取消待付款订单（恢复库存） |
| DELETE | `/api/orders/{id}` | **删除订单记录**（仅已完成/已取消的订单，买家或卖家可删） |
| GET/POST | `/api/products/{productId}/comments` | 商品评价列表 / 发表评价 |
| POST | `/api/finance/auth/register` | FinanceManager 注册（独立于 `t_user`），返回 Bearer token |
| POST | `/api/finance/auth/login` | FinanceManager 登录，返回新的 Bearer token |
| POST | `/api/finance/auth/logout` | FinanceManager 注销当前 token |
| GET | `/api/finance/auth/me` | FinanceManager 当前登录用户 |
| GET | `/api/finance/backup` | FinanceManager 读取当前账号的备份；没有时 `data` 为 `null` |
| PUT | `/api/finance/backup` | FinanceManager 保存 / 覆盖当前账号的全量备份，body `{"payload":"<JSON 字符串>"}` |

统一返回格式：`{ "code": 0, "message": "ok", "data": ... }`；`code != 0` 时 HTTP 状态码一致（400/401/403/404/409/500）。

FinanceManager 的 6 个接口需要带 `Authorization: Bearer <token>`（注册 / 登录除外）。相关表：`t_finance_user`（BCrypt 密码）、`t_finance_session`（token 的 SHA-256 + 到期时间）、`t_finance_backup`（每用户一行 `LONGTEXT` 备份）。普通二手平台接口仍使用 HttpSession，两者互不影响。

## 测试

```bash
# 单元测试（不需要数据库）
mvn test

# 接口冒烟测试（先启动应用，然后执行）
python scripts/smoke_test.py
```

冒烟脚本覆盖：注册登录、商品发布与搜索、购物车合并与库存校验、下单扣库存、支付/发货/确认收货、评价、取消恢复库存、删除订单、删除上架记录、权限校验等断言。

> 上架记录用**逻辑删除**：`t_product.status = 3`（0 在售 / 1 已售 / 2 下架 / 3 已删除）。
> 这样历史订单里的商品信息还能正常显示；「我的发布」和搜索里不再出现已删除的商品。

## 说明

- 本地开发默认的数据库账号密码只用于演示，请勿用于生产；生产请通过环境变量修改。
- 图片目前是存 URL 数组（JSON 字段），后续可接入文件上传 / 对象存储。
- FinanceManager 备份接口单次 payload 上限 2,000,000 字符；备份内容由客户端生成，服务端仅做登录鉴权与存取。

## 许可证

本项目采用 **PolyForm Noncommercial License 1.0.0**：

- 可以用于学习、个人使用、作品展示等**非商业用途**
- 未经作者书面许可，**禁止商业使用、二次售卖、打包上架**
- 详见 [LICENSE](LICENSE)

Copyright (c) 2026 吕赵轩
