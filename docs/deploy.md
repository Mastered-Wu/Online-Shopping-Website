# 部署速查（个人运维手册 · 不随作业提交）

> 本文件只给自己用。首次部署（装环境、建库、导数据、建账号）已于 2026-12-07 完成，那部分步骤已删除，只保留日常要用的内容。

## 当前部署实参

| 项 | 值 |
|---|---|
| 实例 | 阿里云 ECS `i-7xvh5myfau2zzljhbglv`，华南3（广州），2 核 2G，Ubuntu 22.04 |
| 访问地址 | `http://8.134.108.215:8080` |
| 端口 | Nginx **8080**（对外）/ 后端 **127.0.0.1:8081**（仅回环） |
| 应用目录 | `/opt/shop`（jar、前端、`.env`、`logs/`） |
| 数据库 | 库 `shop`；应用账号 `shop_app`；口令见 `/opt/shop/.env` |
| 服务 | `systemctl status/restart shop-backend`，已开机自启 |
| SSH | `ssh -i ~/.ssh/shop_deploy root@8.134.108.215` |

站点账号：顾客 `Sandrone`（kolunbina@outlook.com）；管理员 `admin`（2741586100@qq.com）。口令见实验报告封面。

---

## 一、改完代码重新部署（最常用）

**1）本地打包**（`backend/` 或 `frontend/` 有改动都要重打）

```bash
cd "C:/Users/27415/Desktop/网络应用架构及设计大作业"
bash deploy/build-local.sh
```

这个脚本在本地做四件事：清空 `deploy/out/` → `mvn clean package`（跳过测试）并复制成 `shop-backend.jar` → `npm run build` 产出 `frontend/dist` → 打成 `frontend-dist.tar.gz`。
依赖本机已有的 JDK 17、Maven、Node（脚本里用 `~/.workbuddy/binaries/` 下的绝对路径，未加进 PATH）。

产物：`deploy/out/shop-backend.jar`、`deploy/out/frontend-dist.tar.gz`。

失败排查：`mvn` 报错看 `backend/` 的编译信息（多半是代码问题）；`npm run build` 报错看是否为 `vue-tsc` 类型错误。

**2）上传**

```bash
scp -i ~/.ssh/shop_deploy deploy/out/shop-backend.jar      root@8.134.108.215:/opt/shop/
scp -i ~/.ssh/shop_deploy deploy/out/frontend-dist.tar.gz  root@8.134.108.215:/opt/shop/
```

**3）服务器上重启**

```bash
cd /opt/shop
tar -xzf frontend-dist.tar.gz -C /opt/shop && rm -rf frontend && mv dist frontend
chown -R shop:shop /opt/shop/frontend
systemctl restart shop-backend
sleep 15 && curl -s http://127.0.0.1:8081/api/ping
```

`ping` 返回 `{"code":0,...}` 即完成。浏览器刷新即可看到新版本（前端文件名带 hash，不会被缓存挡住）。

### 只改了前端

跳过 jar 上传，只做第 1 步打包 + 第 2 步的 tar.gz + 第 3 步。

### 只改了后端

只传 jar，第 3 步只留 `systemctl restart shop-backend`。

---

## 二、改坏了想回滚

```bash
cd "C:/Users/27415/Desktop/网络应用架构及设计大作业"
git log --oneline -5
git switch --detach <好的提交>
bash deploy/build-local.sh        # 重新打包再上传
git switch main                   # 回到主线
```

服务器上不保留旧 jar，回滚 = 用旧代码重新打包上传一遍。

---

## 三、故障速查

| 现象 | 原因 | 处理 |
|---|---|---|
| `curl` 无响应、状态 `activating (auto-restart)` | 启动崩溃在重启循环 | `tail -40 /opt/shop/logs/app.log` 看首个 `Caused by` |
| 日志 `FileNotFoundException: .env (Permission denied)` | 用网页编辑器改过 `.env`，属主变成 root | `chown shop:shop /opt/shop/.env && chmod 600 /opt/shop/.env` 后重启 |
| 日志 `Access denied ... (using password: YES)` | `.env` 的 `DB_PASSWORD` 与库里不一致 | 两边对齐：`ALTER USER` 改库 + 改 `.env`，再重启 |
| 浏览器 502 | 后端没起或端口不对 | `curl 127.0.0.1:8081/api/ping`；`ss -lntp \| grep -E '8080\|8081'` |
| 本机 curl 200 但公网打不开 | 安全组没放 8080 | 控制台补入方向规则 8080/8080 |
| 通知记录 `FAILED` | SMTP 授权码错 / 网络 | 查 `notification_logs.error_message`，535 多为授权码问题 |

---

## 四、不要做的事

- **不要重复执行 `V1__init_schema.sql` / `V2__seed_products.sql`**：表已存在会报错，重复导数据会重复插入。
- **不要用网页编辑器改 `.env` 后忘记 `chown`**（必然启动失败）。
- **不要把 `.env` 提交进 Git**（已在 `.gitignore`）。
- 重新部署**不会清库**：订单、用户、商品数据都在 MySQL 里，jar 与前端只是覆盖文件。

---

## 五、待办（交付前）

- [ ] DB 口令 `ShopDb2026@` 是临时值，换回自设强密码（先 `ALTER USER`，再改 `.env`，再重启）
- [ ] 报告封面的测试账号改成真实账号（`Sandrone` / `admin`）
- [ ] 补 8 张截图，填部署地址
- [ ] 提交后 3 个月内站点保持可访问（额度约到 2 月中下旬，注意续费）
