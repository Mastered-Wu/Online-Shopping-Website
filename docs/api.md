# API 契约

> 前后端唯一契约。**路径与字段名一旦定下不得随意改**（`build-plan.md` §9）。
> 实现与本文不一致时，先改本文再改代码；不允许代码"事实上"覆盖契约。

## 1. 通用约定

| 项 | 约定 |
|---|---|
| 前缀 | 全部 `/api`，请求/响应 `application/json` |
| 响应信封 | `{ "code": 0, "message": "ok", "data": ... }`；`code = 0` 表示成功 |
| 错误响应 | `{ "code": <HTTP状态码>, "message": "中文原因" }`，无 `data` |
| 认证方式 | 会话 Cookie（`JSESSIONID`），登录后由浏览器自动携带；前端同域部署 |
| 时间格式 | ISO-8601 本地时间，如 `2026-11-28T15:40:22` |
| 金额 | JSON 数字，`DECIMAL(10,2)`，前端只做展示（`R-04` 后端重算） |
| 字段命名 | JSON `camelCase`，数据库 `snake_case`（`AGENTS.md` §3） |
| 空值 | 值为 null 的字段不输出（`default-property-inclusion: non_null`） |

### 分页

请求参数：`page`（从 **1** 开始，默认 1）、`size`（默认 10，上限 50，超出按 50 处理）。

响应：

```json
{ "page": 1, "size": 10, "total": 13, "items": [ ... ] }
```

### 错误码

| HTTP | 场景 |
|---|---|
| 400 | 参数格式/取值非法（含 `quantity` 为 0、负数、小数） |
| 401 | 未登录或会话失效 |
| 403 | 已登录但角色不足（顾客调管理端）；账号被禁用 |
| 404 | 资源不存在，或不属于当前用户（不区分，避免泄露） |
| 409 | 业务冲突：库存不足、商品已下架、账号/邮箱重复、商品有订单引用 |
| 500 | 未预期异常（响应不暴露堆栈） |

### 权限边界

- 公开：`/api/ping`、`/api/auth/register`、`/api/auth/login`、`/api/products/**`
- 需登录：其余全部（默认拒绝，`R-07`）
- 需 ADMIN：`/api/admin/**`（后端拦截器判定，前端隐藏菜单不构成访问控制，`R-02`）

---

## 2. 认证

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 注册，成功 **201** |
| POST | `/api/auth/login` | 登录，成功 200，写入会话 |
| POST | `/api/auth/logout` | 注销，会话失效 |
| GET | `/api/auth/me` | 当前登录用户，未登录 401 |

`UserView`：`{ id, username, email, role }`，`role ∈ {CUSTOMER, ADMIN}`。

```json
// POST /api/auth/register
{ "username": "alice", "email": "alice@example.com", "password": "pass123456" }
```

校验：账号 3~20 位字母数字下划线、邮箱格式、密码 6~72 位；重复账号/邮箱 → 409。

---

## 3. 商品（公开，无需登录）

### 3.1 列表

`GET /api/products?keyword=&page=1&size=10`

- 只返回 `status = ON_SALE` 的商品；**已下架商品不出现在列表**。
- `keyword`：名称**前缀匹配**（精确匹配是其特例）；已按 `build-plan.md` §8 砍掉模糊搜索。
- 排序：`id` 倒序。

```json
{
  "code": 0, "message": "ok",
  "data": {
    "page": 1, "size": 10, "total": 13,
    "items": [
      {
        "id": 12, "name": "中性笔 0.5mm 十支装",
        "description": "速干墨水，握感舒适，适合长时间书写。",
        "price": 19.90, "stock": 800,
        "imageUrl": "https://picsum.photos/seed/shop12/600/400",
        "status": "ON_SALE", "createdAt": "2026-11-14T16:28:54"
      }
    ]
  }
}
```

### 3.2 详情

`GET /api/products/{id}`

- 下架商品**仍可查看**（详情页提示"已下架"），但加入购物车会被拒（409）。
- 不存在 → 404。

---

## 4. 购物车（需登录）

用户身份从会话推导，**接口不接受 `userId`**（`R-03`）。所有写操作返回**整车视图**，前端直接替换本地状态。

### 4.1 查询

`GET /api/cart`

```json
{
  "code": 0, "message": "ok",
  "data": {
    "items": [
      {
        "id": 1, "productId": 12, "productName": "中性笔 0.5mm 十支装",
        "imageUrl": "https://...", "unitPrice": 19.90, "quantity": 3,
        "subtotal": 59.70, "stock": 800, "productStatus": "ON_SALE",
        "purchasable": true, "warning": null
      }
    ],
    "totalQuantity": 3,
    "totalAmount": 59.70,
    "purchasableCount": 1
  }
}
```

- `subtotal = unitPrice × quantity`，仅为展示。
- `purchasable`：在售且库存足够。**`totalAmount` 只汇总 `purchasable = true` 的项**，避免下架/缺货商品虚增金额。
- `warning`：不可购买时的原因（`商品已下架` / `库存不足，当前仅剩 N 件`）。

### 4.2 加入购物车

`POST /api/cart/items`

```json
{ "productId": 12, "quantity": 2 }
```

| 情况 | 结果 |
|---|---|
| 同商品已在车中 | 数量累加（不是覆盖） |
| `quantity` 为 0 / 负数 / 小数 | 400，购物车不变 |
| 商品已下架 | 409 |
| 累加后超过库存（含库存为 0） | 409，提示可购买上限 |
| 商品不存在 | 404 |

### 4.3 修改数量

`PUT /api/cart/items/{itemId}`

```json
{ "quantity": 3 }
```

- 覆盖式修改；`quantity < 1` → 400；超库存 → 409；商品已下架 → 409。
- `itemId` 不属于当前用户 → **404**（与"不存在"同一响应，不泄露）。

### 4.4 移除

`DELETE /api/cart/items/{itemId}`

- 成功返回最新整车视图；`itemId` 非本人 → 404。

---

## 5. 管理端商品（需 ADMIN）

顾客调用一律 **403**。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/admin/products?keyword=&status=&page=&size=` | 列表，`status` 可空（全部）或 `ON_SALE`/`OFF_SHELF` |
| POST | `/api/admin/products` | 新增，成功 **201** |
| PUT | `/api/admin/products/{id}` | 全量修改 |
| PATCH | `/api/admin/products/{id}/status` | 上下架，body `{"status":"OFF_SHELF"}` |
| DELETE | `/api/admin/products/{id}` | 删除，成功 200 |

### 5.1 新增/修改入参

```json
{
  "name": "测试商品",
  "description": "可空",
  "price": 12.34,
  "stock": 7,
  "imageUrl": "可空",
  "status": "ON_SALE"
}
```

| 字段 | 校验 |
|---|---|
| `name` | 非空，≤120 字符 |
| `price` | 非空，≥0，最多 8 位整数 + 2 位小数 |
| `stock` | 非空，≥0 整数 |
| `description` | 可空，≤2000 字符 |
| `imageUrl` | 可空，≤255 字符 |
| `status` | 可空：新增缺省 `ON_SALE`，修改缺省保持原状态；非法值 → 400 |

### 5.2 删除规则

- 商品**已被历史订单引用**时**不允许物理删除**，返回 **409**，只能下架（`R-11`）。
- 未引用时物理删除，并同步清理引用该商品的购物车项（FK 为 `RESTRICT`）。
- 改价/改名只影响后续订单；历史订单金额与名称来自 `order_items` 快照（`R-10`）。

---

## 6. 订单（需登录）

归属只从会话推导。访问他人订单返回 **404**（与"不存在"同一响应，不泄露存在性）。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/orders` | 下单，成功 **201** |
| GET | `/api/orders?status=&page=&size=` | 我的订单（分页，含明细） |
| GET | `/api/orders/{id}` | 订单详情 |
| POST | `/api/orders/{id}/pay` | 模拟付款 |
| POST | `/api/orders/{id}/cancel` | 取消订单，回补库存 |

### 6.1 下单

```json
// 结算整个购物车
{ }

// 只结算选定项（典型用法：跳过已下架/缺货项）
{ "itemIds": [1, 2] }
```

**不接受任何价格字段**——请求体里传 `price` / `totalAmount` 会被忽略，金额一律按数据库中的商品现价重算（`R-04`）。

校验与失败响应：

| 情况 | 结果 |
|---|---|
| 购物车为空 | 400 |
| `itemIds` 含不属于自己的项 | 404（不允许"悄悄少结算"） |
| 商品已下架 | 409 |
| 库存不足 | 409（提示剩余件数） |
| 并发抢购导致扣减失败 | 409，整个事务回滚 |

成功响应 `OrderView`：

```json
{
  "code": 0, "message": "ok",
  "data": {
    "id": 1, "orderNo": "SO202611281555539121956",
    "totalAmount": 947.00,
    "status": "PENDING_PAYMENT", "statusText": "待付款",
    "payable": true, "cancellable": true,
    "createdAt": "2026-11-28T15:55:54",
    "items": [
      { "id": 1, "productId": 1, "productName": "无线蓝牙耳机 Air Pro",
        "unitPrice": 299.00, "quantity": 2, "subtotal": 598.00 }
    ]
  }
}
```

- `items[].productName` / `unitPrice` 是**下单时快照**：商品后续改名改价不影响历史订单（`R-10`）。
- 下单成功后，参与结算的购物车项被清空；未参与结算的项保留。
- 建订单 + 写明细 + 扣库存同一事务，任一步失败全部回滚（`R-08`）。
- 库存扣减使用条件更新（`stock >= quantity`），并发下不超卖、库存不会为负（`T3.2`）。

### 6.2 状态机（唯一实现：`OrderStateMachine`）

```
待付款 PENDING_PAYMENT ──付款──> 已付款/待处理 PAID ──发货(S4)──> 已发货 SHIPPED ──> 已完成 COMPLETED
      └──────────────── 取消（未发货可取消，回补库存）────────────────┘  CANCELLED
```

| 当前状态 | 允许的动作 |
|---|---|
| `PENDING_PAYMENT` | 付款、取消 |
| `PAID` | 取消（发货由 S4 实现） |
| `SHIPPED` / `COMPLETED` / `CANCELLED` | 无（一律 409） |

非法流转返回 **409**，且不修改任何数据。`payable` / `cancellable` 由后端按状态机推导，前端只用它们决定按钮显隐，最终判定仍以后端为准。

- **付款**：模拟支付（D-01），不接真实渠道、不采集银行卡/CVV，成功后写 `paidAt`。
- **取消**：写 `cancelledAt`，并按订单明细把库存原样回补（D-04）。

### 6.3 我的订单

`GET /api/orders?status=PENDING_PAYMENT&page=1&size=10`

- 只返回当前用户的订单，`id` 倒序。
- `status` 可空（全部），非法值 → 400。
- 明细随列表一次性返回（同一页的订单批量查询，避免 N+1）。

---

## 7. 尚未实现（后续阶段）

| 阶段 | 接口 |
|---|---|
| S4 | 管理端订单列表/详情、发货（`PAID → SHIPPED`）、销售统计 |

发货接口会复用同一状态机，届时以本文新增小节为准。

---

## 8. 变更记录

| 日期 | 变更 |
|---|---|
| 2026-11-28 | 初版：认证、商品、购物车、管理端商品（阶段 1–2 已实现部分） |
| 2026-11-28 | 新增 §6 订单：下单、模拟付款、取消、我的订单；状态机与并发扣库存口径 |
