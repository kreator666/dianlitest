# 设备管理系统 阿里云 ECS 部署记录

> 部署日期：2026-12-29。ECS 连接方式沿用透 TOU 的运维通道（见 `D:\agent\tou\deploy\aliyun-ecs.md`），SSH：`ssh claw`（root）。

## 访问入口

| 项 | URL |
|---|---|
| 系统页面（IP 直连，推荐） | http://47.86.55.179/dc/ |
| 系统页面（域名） | https://comedyclaw.cn/dc/ |
| 后端 API | `/dc/api/**`（nginx 重写为 8081 端口的 `/api/**`） |
| 登录账号 | admin / admin |

## 架构（与 tou 系统同机隔离）

- 安全组仅放行 80/443，全部走 nginx 按路径分流：
  - `location ^~ /dc/api/` → `proxy_pass http://127.0.0.1:8081/api/`（后端只监听 127.0.0.1）
  - `location ^~ /dc/` → `/opt/dc/web/` 静态文件（alias + try_files 回退 index.html）
  - 80 端口 server 中 `/dc/` 两条 location **必须写在 `location /`(301跳转) 之前**——server 上下文的 `return` 会在 location 匹配前执行，曾因此 301 死循环；只放 `/dc/` 明文 HTTP，其余请求仍跳 HTTPS
  - 与 tou 的 `/api/**`、`/tou*` 无冲突；nginx 配置备份 `frontend.conf.bak.dc.20261229`
- CORS 全放行（`allowCredentials(false)` + `allowedOriginPattern("*")`）：token 走请求头不用 Cookie，域名/IP/本地开发均可访问
- 前端构建必须带 base 与 API 前缀（Git Bash 用 cmd 包装防 MSYS 路径污染）：
  ```
  cmd //c "set VITE_API_BASE=/dc/api&& npm run build -- --base=/dc/"
  ```
  （axios baseURL 读取 `import.meta.env.VITE_API_BASE`，缺省 `/api` 供本地开发）
- **数据库**：复用 ECS 本机 PostgreSQL 15.20（与 tou 库同实例、不同库）
  - 库 `device_manager`，用户 `dc`（随机密码，存 `/opt/dc/dc-server.env` chmod 600，经 systemd EnvironmentFile 注入）
  - 注意：pg_dump 从 PG17 导出含 `transaction_timeout`（PG16+ 参数），导入 PG15 需先 `grep -v transaction_timeout`
  - 注意：dump 恢复后表主属主是 postgres，需 `ALTER TABLE/SEQUENCE ... OWNER TO dc` + GRANT，否则应用报 permission denied

## 服务器布局

```
/opt/dc/
├── dc-backend.jar      # 后端（systemd: dc-server.service，-Xmx256m，127.0.0.1:8081）
├── dc-server.env       # 数据库连接（chmod 600）
└── web/                # 前端静态产物（vite base=/dc/）
```

- 服务管理：`systemctl status|restart dc-server`，日志 `journalctl -u dc-server -f`
- JDK 复用 `/opt/tou/jdk21`（Corretto 21）

## 发布流程（Windows 本机 → ECS）

```bash
# 1. 构建
cd device-manager/backend && mvn -q -DskipTests package && cd ../../frontend
cmd //c "set VITE_API_BASE=/dc/api&& npm run build -- --base=/dc/"
# 校验：dist/index.html 的资源路径以 /dc/ 开头（不能含 Program Files）

# 2. 上传（先停本地 8080 后端避免 jar 文件锁）
ssh claw 'cp /opt/dc/dc-backend.jar /opt/dc/dc-backend.jar.bak.$(date +%Y%m%d)'
scp device-manager/backend/target/dc-backend-1.0.0.jar claw:/opt/dc/dc-backend.jar
tar -czf - -C device-manager/frontend/dist . | ssh claw 'rm -rf /opt/dc/web/* && tar -xzf - -C /opt/dc/web'

# 3. 重启（前端静态文件即时生效）
ssh claw 'systemctl restart dc-server'

# 4. 验证
curl -s -o /dev/null -w '%{http_code}\n' https://comedyclaw.cn/dc/          # 期望 200
curl -s -X POST https://comedyclaw.cn/dc/api/auth/login \
  -H 'Content-Type: application/json' -d '{"username":"admin","password":"admin"}'   # 期望 code:0
```

## 数据迁移（本地 → ECS）

```bash
# 本地导出（注意 PG 大版本差异，导入前过滤 transaction_timeout）
"/c/Program Files/PostgreSQL/17/bin/pg_dump.exe" -U postgres -h 127.0.0.1 -d device_manager -f dump.sql
scp dump.sql claw:/tmp/
# ECS 上：建库建用户（见 dc-server.env）→ 过滤参数 → psql 导入 → 改属主
grep -v transaction_timeout /tmp/dump.sql | sudo -u postgres psql -d device_manager -f -
sudo -u postgres psql -d device_manager -c "REASSIGN OWNED ... / ALTER TABLE ... OWNER TO dc"
```
