# 在线购物网站

《网络应用架构设计与开发》课程实验项目：基于浏览器访问的在线购物网站，包含顾客购物主流程与销售管理端。

## 项目状态

**阶段 4 已完成（管理端订单、发货邮件、销售统计），首次部署仍待云服务器**

- [x] 需求、规划、排期、约束四份文档
- [x] 仓库初始化（`.gitignore` / `.gitattributes`）
- [x] 本地工具链（JDK 17 / Maven 3.9.16）
- [x] 后端骨架：统一响应体、全局异常、`/api/ping`
- [x] 前端骨架：Vite + Vue3 + TS、axios 封装、连通性页面
- [x] 数据库 schema 与种子数据（7 张表、14 件商品）
- [x] 认证与权限 FR-01：注册/登录/注销、角色拦截、登录页与路由守卫
- [x] 商品目录 FR-02：公开列表（分页 / 前缀查询 / 仅上架）、详情、管理端 CRUD 与上下架
- [x] 购物车 FR-03：增删改、数量与库存校验、下架商品拒加购、小计与总价展示
- [x] 下单与付款 FR-04/05：下单事务（建单 + 明细快照 + 扣库存）、并发不超卖、模拟付款、取消回补库存
- [x] 我的订单 FR-05：列表（状态筛选/分页）、详情、越权访问一律 404
- [x] 管理端订单 FR-08：全部订单列表/详情、发货（仅已付款可发）
- [x] 发货邮件 FR-06：事务提交后异步发送，成功/失败均落 `notification_logs`，失败原因管理端可见
- [x] 销售统计 FR-09：订单数/销售额/销量 + 按商品汇总，按 `paid_at` 区间统计
- [ ] 真实邮件发送验证（当前 SMTP 为占位配置，只验证到 FAILED 分支；待 QQ 邮箱授权码）
- [ ] 首次部署（部署方案与产物已备，待云服务器）→ [`docs/deploy.md`](docs/deploy.md)

## 文档

| 文件 | 内容 |
|---|---|
| [`docs/ex.html`](docs/ex.html) | 课程原始实验说明 |
| [`docs/requirements-analysis.md`](docs/requirements-analysis.md) | 需求分析：角色、FR-01~09、验收约束、范围边界 |
| [`docs/project-plan.md`](docs/project-plan.md) | 架构与阶段划分、数据模型、API 方向、测试策略 |
| [`docs/build-plan.md`](docs/build-plan.md) | 建设排期：周次、WBS、检查点、削减顺序 |
| [`docs/AGENTS.md`](docs/AGENTS.md) | 执行约束：硬约束、契约、工作流、DoD、提交规范 |
| [`docs/deploy.md`](docs/deploy.md) | 部署手册：选型、服务器初始化、Nginx/Systemd 配置、验收清单 |
| [`docs/api.md`](docs/api.md) | 接口契约：路径、字段、错误码、分页口径、权限边界 |

## 技术栈

- 前端：Vue 3 + TypeScript + Vite
- 后端：Java 17 + Spring Boot 3
- 数据库：MySQL 8
- 邮件：SMTP

## 本地环境

本机工具链装在独立目录，**未加入系统 PATH**，需用绝对路径调用（详见 `docs/project-plan.md` §14）：

| 工具 | 路径 |
|---|---|
| JDK 17 | `C:\Users\27415\.workbuddy\binaries\jdk17\jdk-17.0.21+9` |
| Maven | `C:\Users\27415\.workbuddy\binaries\maven\apache-maven-3.9.16\bin\mvn` |
| Maven 镜像配置 | `C:\Users\27415\.workbuddy\binaries\maven\settings-aliyun.xml`（阿里云源，仓库缓存 `...\binaries\m2repo`） |
| Node / npm | 已在系统 PATH（Node 22 / npm 10） |

## 快速开始

```bash
# 1. 后端（另开一个终端）
cd backend
JAVA_HOME="C:/Users/27415/.workbuddy/binaries/jdk17/jdk-17.0.21+9" \
  "C:/Users/27415/.workbuddy/binaries/maven/apache-maven-3.9.16/bin/mvn" \
  -B -s "C:/Users/27415/.workbuddy/binaries/maven/settings-aliyun.xml" clean package -DskipTests
"C:/Users/27415/.workbuddy/binaries/jdk17/jdk-17.0.21+9/bin/java" \
  -jar target/shop-backend-0.0.1-SNAPSHOT.jar --server.port=8080

# 2. 前端（另开一个终端）
cd frontend
npm install
npm run dev        # http://127.0.0.1:5173，/api 已代理到 8080

# 3. 验证
curl --noproxy '*' http://127.0.0.1:8080/api/ping
```

**端口注意**：本机环境预设了 `SERVER_PORT`，它等价于 Spring 的 `server.port`，优先级高于 `application.yml`，会导致端口被改成非预期值。因此统一用 `--server.port=` 显式指定；项目配置里的自定义变量名是 `APP_PORT`。

数据库与邮件配置见 `.env.example`（复制为 `.env` 后填写，`.env` 不入库）。

## 打包与部署

```bash
bash deploy/build-local.sh    # 产出 deploy/out/shop-backend.jar 与 frontend-dist.tar.gz
```

部署步骤见 [`docs/deploy.md`](docs/deploy.md)：单机同域方案（Nginx + Spring Boot + MySQL），前端静态资源与 `/api` 同域，Session-Cookie 认证才能生效。配置模板在 `deploy/`。

## 仓库与提交信息

- 代码仓库：<https://github.com/Mastered-Wu/Online-Shopping-Website>（公开可访问）
- 学号：202430452705
- 姓名：陆政

## 数据库初始化

本机已安装 MySQL 8.0（服务名 `MySQL80`），客户端不在 PATH，用绝对路径：

```bash
MYSQL="C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe"

# 1. 建库 + 应用账号（先把 init_database.sql 里的密码改成你自己的强密码）
"$MYSQL" -u root -p < db/init_database.sql

# 2. 建表
"$MYSQL" -u root -p shop < db/migration/V1__init_schema.sql

# 3. 演示数据（幂等，可重复执行）
"$MYSQL" -u root -p shop < db/migration/V2__seed_products.sql

# 4. 核对：应有 7 张表、14 件商品
"$MYSQL" -u root -p shop -e "show tables; select count(*) from products;"
```

应用连接用 `shop_app` 账号（只授本库 DML 权限），凭据写入本地 `.env`，不入库。

## 源码文件说明

```
backend/src/main/java/com/example/shop/
├── controller/     REST 入口：Ping / Auth / Product / AdminProduct / Cart / Order / AdminOrder / Stats
├── service/        AuthService、ProductService、CartService、OrderService（下单事务）、
│                   AdminOrderService（发货）、NotificationService（异步邮件）、StatsService（统计）
├── repository/     Spring Data JPA 仓储（含原子扣库存 deductStock）
├── domain/         实体与枚举：User、Product、CartItem、Order、OrderItem、OrderStatus、NotificationLog…
│                   OrderStateMachine —— 全项目唯一的订单状态流转判定点
├── dto/            对外视图与入参（record），不含内部字段
├── security/       会话常量、SessionUser
├── web/            AuthInterceptor（默认拒绝 + /api/admin 校角色）
├── common/         ApiResponse 统一响应、PageView 分页、BusinessException、GlobalExceptionHandler
├── config/         WebMvcConfig（拦截器）、CryptoConfig（BCrypt）、AsyncConfig（邮件线程池）
└── bootstrap/      AdminInitializer（启动时幂等创建管理员）

frontend/src/
├── api/            http.ts、auth.ts、products.ts、cart.ts、orders.ts、admin.ts（管理端订单与统计）
├── views/          ProductList / ProductDetail / Cart / Orders / OrderDetail /
│                   AdminProducts / AdminOrders / AdminOrderDetail / AdminStats / Login / Register
├── router/         路由与守卫（商品列表公开，购物车/订单需登录，/admin/** 需 ADMIN）
├── stores/         auth.ts（登录态）
└── style.css       全局样式令牌与商品网格/表格
```
