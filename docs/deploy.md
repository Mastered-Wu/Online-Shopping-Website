# 部署手册（T0.6）

> 课程说明对部署平台**没有指定具体服务商**，原文为「可以申请部署在阿里云、AWS 或其它云服务商」。
> 但附带 4 条硬性条件：报告注明地址 + 给出测试账户和口令 + 提交日起 3 个月内校园网可访问 + 站点不得与他人雷同。
> 所以选型只受这 4 条约束，不受厂商约束。

本文按「单机同域」方案写：一台云服务器上跑 Nginx + Spring Boot + MySQL，前端静态资源与 `/api` 同域。

**为什么必须同域**：后端用 Session-Cookie 认证（`JSESSIONID`），前端 `src/api/http.ts` 没有开 `withCredentials`，后端也没有 CORS 配置。前后端分域（如 Vercel + 独立 API 域名）会导致登录态失效，需要额外改代码，课程场景没必要。

---

## 0. 本次部署实参（2026-12-07 更新）

| 项 | 实际值 |
|---|---|
| 厂商 / 地域 | 阿里云 ECS / 华南3（广州） |
| 实例 | `i-7xvh5myfau2zzljhbglv`，ecs.e-c1m1.large（2 核 2G），ESSD Entry 40G |
| 系统 | Ubuntu 22.04 LTS 64 位 |
| 公网 IP | **8.134.108.215** |
| 访问地址 | `http://8.134.108.215:8080` |
| 端口 | Nginx 8080（对外）/ 后端 127.0.0.1:8081（回环） |
| 计费 | 按量付费，300 元试用额度；日均约 3~4 元，额度约可支撑 70~90 天 |
| 数据库 | 库 `shop`，应用账号 `shop_app`（仅 SELECT/INSERT/UPDATE/DELETE） |
| 站点账号 | 顾客 `customer01`、管理员 `admin`（口令与实验报告封面一致） |
| 安全组 | 入方向仅放行 22、8080 |

> 旧实例 `8.138.117.67` 已释放，勿再使用该地址。

---

## 1. 选型建议

| 项 | 建议值 | 理由 |
|---|---|---|
| 厂商 | 阿里云 / 腾讯云 学生机或轻量应用服务器 | 国内节点校园网可达性最稳；AWS 国内直连较差 |
| 规格 | 2 核 2G，系统盘 40G+ | Spring Boot 512m 堆 + MySQL 够用 |
| 系统 | Ubuntu 22.04 LTS | 本文命令按此写；Alibaba Cloud Linux 需把 `apt` 换 `dnf` |
| 时长 | **买 6 个月** | 课程要求提交后 3 个月可用，留一倍余量避免到期翻车 |
| 访问方式 | `http://公网IP:8080/`，不买域名 | 免备案：80/443 需 ICP 备案，非 80 端口可直接用 IP 访问 |
| 预算 | 约 60~150 元/6 个月 | 学生优惠档 |

**不要用**：免费 PaaS（Railway/Render/Vercel）——会休眠、额度会断，3 个月可用性不可控，风险直接对应「未完成实验」。

---

## 2. 服务器初始化

### 2.1 安全组 / 防火墙

控制台安全组入方向放行：

- `22/tcp` —— 只对**自己当前 IP** 开放
- `80/tcp` —— 对 `0.0.0.0/0` 开放（课程要求公网可访问）

系统内防火墙（Ubuntu 默认 ufw 未启用，若启用需 `ufw allow 80/tcp`）。

### 2.2 安装运行环境

```bash
sudo apt update
sudo apt install -y openjdk-17-jre-headless nginx mysql-server
java -version        # 需为 17.x
systemctl status mysql
```

### 2.3 建库与应用账号

把 `db/init_database.sql` 里的 `CHANGE_ME_STRONG_PASSWORD` 换成强密码（**这份改过的文件不要提交回仓库**），然后在服务器上执行：

```bash
# 上传三个 SQL 到服务器后
sudo mysql < init_database.sql
sudo mysql shop < V1__init_schema.sql
sudo mysql shop < V2__seed_products.sql

# 核对：7 张表、14 件商品
sudo mysql shop -e "show tables; select count(*) from products;"
```

---

## 3. 部署后端

```bash
# 0) 2G 小内存必做：加 2G swap，避免 MySQL + JVM 触发 OOM Killer
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
free -h

# 1) 建运行账号与目录（不用 root 跑应用，AGENTS.md §2.1）
sudo useradd -r -s /usr/sbin/nologin shop
sudo mkdir -p /opt/shop/logs
sudo chown -R shop:shop /opt/shop

# 2) 上传 jar（本地执行，见 deploy/build-local.sh 末尾提示）
#    scp deploy/out/shop-backend.jar USER@HOST:/opt/shop/

# 3) 写配置（权限 600，绝不出现在仓库里）
sudo nano /opt/shop/.env
```

`/opt/shop/.env` 内容（键名与仓库 `.env.example` 一致）：

```properties
APP_PORT=8081
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=shop
DB_USER=shop_app
DB_PASSWORD=服务器上那个强密码
MAIL_HOST=smtp.qq.com
MAIL_PORT=465
MAIL_USERNAME=你的QQ邮箱@qq.com
MAIL_PASSWORD=QQ邮箱授权码
MAIL_FROM=你的QQ邮箱@qq.com
MAIL_SSL_ENABLED=true
ADMIN_USERNAME=admin
ADMIN_EMAIL=你的QQ邮箱@qq.com
# 必须与实验报告封面「测试账号口令」写的一致，且要在**首次启动前**确定
ADMIN_PASSWORD=Admin@2026
```

```bash
sudo chown shop:shop /opt/shop/.env
sudo chmod 600 /opt/shop/.env

# 4) 装 systemd 单元并启动
sudo cp deploy/shop-backend.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now shop-backend
sudo systemctl status shop-backend --no-pager

# 5) 本机自检（必须 --noproxy，否则走本机代理会 502）
curl -s --noproxy '*' http://127.0.0.1:8081/api/ping
```

### 3.6 创建报告承诺的测试账号

实验报告封面写了两个测试账号，**必须与站点实际账号一致**，否则验收时登不进去。两件事：

**（1）管理员**由应用在首次启动时按 `.env` 里的 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 自动创建（`AdminInitializer`，幂等：账号已存在就直接跳过，**不会**改口令）。所以：

- 口令要在**第一次 `systemctl start` 之前**就写进 `.env`。
- 如果已经用旧口令启动过，先确认该账号没有被订单引用，再删除后重启让应用重建：

```bash
sudo mysql -e "select count(*) from shop.orders where user_id=(select id from shop.users where username='admin');"
# 结果为 0 才能删
sudo mysql -e "delete from shop.users where username='admin' and role='ADMIN';"
sudo systemctl restart shop-backend && sleep 5
sudo grep -c "已创建管理员账号" /var/log/shop/backend.log   # 或 journalctl -u shop-backend
```

**（2）顾客账号**直接在服务器本机调注册接口创建（不用先开浏览器）：

```bash
curl -s --noproxy '*' -H 'Content-Type: application/json' \
  -d '{"username":"customer01","email":"customer01@example.com","password":"Customer@2026"}' \
  http://127.0.0.1:8081/api/auth/register
# 期望 {"code":0,...}；若返回 409 说明账号已存在
```

**（3）核对两个账号都能登录**（口令与报告封面完全一致才算过）：

```bash
curl -s --noproxy '*' -c /tmp/a.txt -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@2026"}' \
  http://127.0.0.1:8081/api/auth/login
curl -s --noproxy '*' -c /tmp/c.txt -H 'Content-Type: application/json' \
  -d '{"username":"customer01","password":"Customer@2026"}' \
  http://127.0.0.1:8081/api/auth/login
# 两个都应返回 {"code":0,...,"role":"ADMIN"} / {"code":0,...,"role":"CUSTOMER"}
```

---

## 4. 部署前端 + Nginx

> **端口方案（2026-12-07 定）**：Nginx 监听 **8080**，后端监听 `127.0.0.1:8081`。
> 原因：大陆机房 80/443 对公网提供服务需要 ICP 备案（2~4 周），改用 8080 可免备案，
> 直接 `http://公网IP:8080` 访问；后端 8081 只在本机回环，不对外暴露。
> 仓库里的 `deploy/nginx-site.conf` 已按此写好，安全组只放行 22 与 8080。

```bash
# 上传并解包前端产物
sudo tar -xzf frontend-dist.tar.gz -C /opt/shop
sudo mv /opt/shop/dist /opt/shop/frontend
sudo chown -R shop:shop /opt/shop/frontend

# 站点配置
sudo cp deploy/nginx-site.conf /etc/nginx/sites-available/shop
sudo ln -sf /etc/nginx/sites-available/shop /etc/nginx/sites-enabled/shop
sudo rm -f /etc/nginx/sites-enabled/default     # 避免 default_server 冲突
sudo nginx -t && sudo systemctl reload nginx
```

---

## 5. 验收清单（必须逐条打勾）

| # | 检查项 | 期望 |
|---|---|---|
| 1 | `http://公网IP/` 无痕窗口打开 | 页面正常渲染，无 404 静态资源 |
| 2 | 刷新任意路由（如 `/login`） | 不出现 404（`try_files` 生效） |
| 3 | 注册 → 登录 → 刷新 | 登录态保持（同域 Cookie 生效） |
| 4 | 手机 4G 打开同一地址 | 可访问（证明不是只在本机通） |
| 5 | 校园网 WiFi 打开 | 可访问（课程硬性要求） |
| 6 | `/api/ping` 直连公网 | 返回统一结构 `{code:0,...}` |
| 7 | 服务器重启后 | `systemctl status shop-backend` 为 active（enable 生效） |
| 8 | `git status` | 无 `.env`、无 `deploy/out/` |
| 9 | 用报告封面的**顾客**账号登录并下单 | 能登录、能加购下单（证明账号真实存在且口令一致） |
| 10 | 用报告封面的**管理员**账号登录 | 顶部出现「商品管理 / 订单管理 / 销售统计」，能发货 |

> 第 9、10 条是「报告与站点自洽」的检查：报告封面写的账号口令，必须在站点上真的能登进去。
> 这两条不过，等于报告里的测试账号是编的，验收直接判不合格。

> 第 4、5 条就是 `build-plan.md` 里 T5.4 的双通道测试，现在先做一遍，S5 再复测。

---

## 6. 已知坑

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动报端口绑定失败 | 服务器环境变量里有 `SERVER_PORT` | 项目已改用 `APP_PORT`，且 systemd 里用 EnvironmentFile 注入，不受影响 |
| 前端页面空白、`/api` 404 | Nginx 没配 `/api/` 反代，或 jar 没起 | `curl --noproxy '*' 127.0.0.1:8081/api/ping` 先定位 |
| 登录成功但刷新掉登录 | 前后端不同域；或 Nginx 没透传 Cookie 到 `/api` | 本方案同域，正常不会有；检查是否误配 `proxy_pass` 到外网地址 |
| 重启服务后所有人都要重新登录 | Session 存在内存，单实例重启即失效 | 课程场景可接受；报告里说明即可，不引入 Redis（R-17） |
| `Access denied for user 'shop_app'` | `shop_app@'%'` 授权缺失或密码不一致 | 重跑 `init_database.sql`，核对 `.env` 密码 |
| 中文乱码 | 库/表/连接字符集不统一 | `init_database.sql` 已设 utf8mb4；JDBC URL 已带 `characterEncoding=utf8` |
| 时区差 8 小时 | 默认 UTC | systemd 已加 `-Duser.timezone=Asia/Shanghai` |
| 报告里的账号登不进去 | 管理员口令在首次启动后才改（`AdminInitializer` 幂等跳过，不覆盖已存在账号）；或顾客账号根本没注册 | 按 §3.6 检查：改 `.env` 后删掉 admin 重建，或补调注册接口，再按验收清单第 9、10 条复测 |
| 发货后邮件状态一直是「未发送」 | 异步线程还没跑完，或 SMTP 未配置 | 管理端详情点「刷新通知状态」；未配置时会在 `notification_logs` 留 FAILED + 原因 |

### 6.1 邮件功能怎么自测（没有真实 SMTP 也能验）

FR-06 要求「发货后发送邮件并可查结果」，两条分支都能独立验证：

| 分支 | 做法 | 期望 |
|---|---|---|
| FAILED | **什么都不配**（保持 `.env` 里 `smtp.example.com` 占位），直接发货 | `notification_logs` 出现 `FAILED`，错误为 `UnknownHostException`，管理端可见 |
| SENT | 起一个本地 SMTP 收件箱（任意 25/2525 端口），启动时用参数覆盖：`--spring.mail.host=127.0.0.1 --spring.mail.port=2525 --spring.mail.properties.mail.smtp.ssl.enable=false --spring.mail.properties.mail.smtp.auth=false` | `notification_logs` 出现 `SENT`，收件箱收到含订单号与明细的中文邮件 |

两条分支在开发阶段都已实测通过。真实上线仍需把 `MAIL_*` 换成可用的 SMTP 凭据（QQ 邮箱：`smtp.qq.com` / 465 / 授权码）。

---

## 7. 部署完成后要回填的地方

1. `README.md`：部署地址、测试账号（顾客 + 管理员）、仓库地址、学号姓名。
2. `docs/report-assets/S1/`：部署成功截图（首页、登录后、`/api/ping`、手机 4G 访问）。
3. `docs/report-draft.md`：3~5 行「做了什么 / 怎么验证 / 截图名 / 对应 FR」。
4. `project-plan.md` §13 的 **D-03 部署平台**：从「阻塞」改为「已定」，写明厂商、规格、到期时间。
