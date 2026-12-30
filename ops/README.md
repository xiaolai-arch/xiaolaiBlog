# 生产运维记录

2026-11-07 已在现有服务器安装并验收以下项目。服务器运行时版本和地址由未入库的运维环境文件提供，应用使用 prod 配置。

## 服务与发布

- systemd 服务：`blog`，运行账号 `www`。
- 后端：`${BACKEND_DIR}/blog-1.0.0.jar`，监听 **8081**。
- 环境文件：`${BACKEND_DIR}/blog.env`，权限由目标服务器配置。
- 前端：`${FRONTEND_DIR}/dist`。
- Nginx 站点：`${NGINX_SITE_CONFIG}`。
- 上传文件：`${UPLOAD_DIR}`；旧目录 `${BACKEND_DIR}/uploads` 也已备份。
- 当前入口由 `${SITE_URL}` 提供。巡检和发布地址通过环境文件注入，后端健康检查默认使用本机 `8081`。HTTPS 状态不在仓库中记录。
- Swagger/OpenAPI 文档不对公网开放。生产 profile 禁用文档，`/api-docs`、`/swagger-ui.html` 和 `/swagger-ui/**` 由安全配置拒绝访问。

在未入库的运维环境中设置 `SERVER`、`BACKEND_DIR`、`FRONTEND_DIR`、`SITE_URL` 和可选的 `OPS_ROOT` 等变量后发布：

```bash
BACKEND_HEALTH_URL=http://127.0.0.1:8081/api/v1/rss \
SITE_URL=${SITE_URL} \
bash deploy.sh all
```

`MVN` 可指定 Maven 绝对路径。发布前端会执行 `npm ci`、依赖审计、测试和构建。已有前端资源与后端 jar 的发布回滚逻辑保留。

后端发布会在执行迁移前使用 `mysqldump --single-transaction --routines --triggers --no-tablespaces` 生成当前 release 目录中的 `database-before-migrations.sql`，并设置为仅属主可读。迁移失败或后端健康检查失败时，数据库不会自动回滚，脚本会输出该快照路径；恢复数据库后再重试发布，避免旧 jar 与新 schema 长时间不匹配。

历史发布曾发现 JWT 配置需要轮换。当前代码只接受通过环境变量提供的独立密钥，空密钥或短于 32 字节的密钥会拒绝启动。密钥不记录在仓库中。

发布脚本的后端健康检查会校验 RSS XML 中存在 `<rss` 标记，前端健康检查会校验首页和 `/gallery` 返回包含 Vue 应用根节点，不再只把 HTTP 200 当作页面正常。

## 备份与恢复

备份脚本安装于 `${OPS_ROOT}/backup_server.sh`，备份根目录为 `${BACKUP_ROOT}`（权限 700），每天凌晨 04:15 左右执行：

```bash
systemctl list-timers xiaolai-backup.timer
systemctl start xiaolai-backup.service
journalctl -u xiaolai-backup.service -n 40
```

备份包含一致性数据库导出、两个上传目录、前端完整文件、旧 jar、环境文件、systemd 与 Nginx 配置和 SHA-256 校验。失败不会发布为成功备份；MySQL 导出不需要 PROCESS 权限。默认保留最近 14 个成功备份，存在 `PINNED` 文件的备份长期保留；失败的临时目录不自动删除，需检查原因。备份包含私密数据，应保持权限限制，不要提交 Git。

发布前的完整备份：`${PINNED_BACKUP}`，已标记 PINNED。本次已用该备份在独立、仅使用 Unix socket 的 MySQL 5.7 实例恢复，14 张表检查通过；重复执行本次迁移后，用户、文章、笔记、学习进度行数保持一致。临时实例和数据目录已清理。

复跑恢复演练：

```bash
bash ${OPS_ROOT}/verify_backup.sh \
  ${PINNED_BACKUP} \
  ${OPS_ROOT}/migrations
```

该命令需要 root，用服务器现有 MySQL 二进制创建临时实例，最大连接数 10、缓冲池 64MB，不连接运行中的生产数据库。完整备份已复制到本机私有目录 `${LOCAL_BACKUP_COPY}/`；每日自动备份目前保存在服务器，本机副本的持续定时拉取尚未配置。

## 巡检与验收

`xiaolai-health.timer` 每五分钟运行只读检查，覆盖首页、画廊、RSS、数据库支持的文章列表，以及未登录访问管理接口必须返回 401。失败返回非零，systemd 记录 failed 状态和具体检查结果：

```bash
systemctl status xiaolai-health.service
journalctl -u xiaolai-health.service -n 50
python3 ${OPS_ROOT}/check_site.py ${SITE_URL}
```

尚未连接邮件、短信或聊天工具等外部通知渠道。失败信息目前在服务器日志中。

当前验收脚本只执行公开接口和匿名管理接口检查，不创建账号、不写入文章或配置，也不连接数据库：

```bash
set -a
. ${BACKEND_DIR}/blog.env
set +a
python3 ${OPS_ROOT}/acceptance_server.py
```

`BASE_URL` 可覆盖后端地址。需要认证流程时，应使用隔离数据库运行 Maven 集成测试，不要把生产凭据传给此脚本。

## 历史记录（2026-11-07 晚）

以下段落是旧版本发布记录。提交 `c39b0fa` 已移除前台账号、私人笔记、学习进度和复习计划功能，历史记录中的这些功能描述不代表当前部署能力。

文章写作、笔记管理、账号设置、系列阅读与学习计划升级已发布，详见 [功能说明](../FEATURE_UPGRADE.md)。发布前备份为 `${FEATURE_BACKUP}`；已在独立 socket-only MySQL 5.7 实例恢复并两次执行 `migration_features.sql`，保留既有行数。

本次服务端与本机构建 SHA-256 一致：

- 后端 jar：`bd1bf0d034330b009db978b0f84eb8abb7222e044e2e671bfa043ef4f9b8691d`
- 前端 index：`a6075e610ffda4521068691d77a541ca0782e21aef22149d8066c8d561dee6ae`

更新后的验收脚本不再提升临时账号权限，直接验证普通用户改密，并检查笔记版本恢复、回收站和学习计划。发布后运行通过，自己创建的用户、笔记、版本、计划、进度与登录记录均已清理。

历史记录中的证书和 443 信息已从仓库移除，当前发布不依赖仓库内的 HTTPS 记录。

HTTPS、证书和云端入站策略由目标环境单独管理，仓库不保存其路径或验证记录。

服务器没有 SMTP 配置，`/api/v1/auth/recovery` 实际返回 `enabled:false`。不要把已实现邮件接口描述成已开通找回服务。公网 HTTPS 与 SMTP 投递均验收成功后，再启用 `APP_PUBLIC_URL` 及邮件配置，并更新巡检、RSS 站点地址及 HTTP 跳转策略。

2026-11-08 复审修复新增 `sql/migration_review_fixes.sql`，发布脚本会自动执行。该迁移回填历史文章摘要、修复空 slug、清理伪造/孤立回复并增加评论父级外键，同时禁用旧版不可登录的管理员占位哈希。首次初始化不再内置固定管理员密码；按 README 使用环境变量生成 BCrypt 哈希。已有账号不受影响。
