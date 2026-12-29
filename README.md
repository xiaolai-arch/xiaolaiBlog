# 小赖博客

个人博客与学习工具站。后端使用 Java 21、Spring Boot、MyBatis-Plus 和 MySQL，前端使用 Vue 3、TypeScript、Vite，部分展示页面使用 React 与 Three.js。

主要功能包括文章、分类、标签、评论、媒体与音乐管理、画廊、RSS、搜索、系列阅读和前台展示页面。

## 本地启动

需要 Java 21、Maven 3.9+、Node.js 22.12+、npm 和 MySQL 8+。

1. 在本机 MySQL 中导入基础表和历史迁移，以下命令仅用于**首次初始化空数据库**。`schema.sql` 会创建并使用 `xiaolai_blog`，不要在已有数据库重复导入。

   ```bash
   mysql -u root -p < sql/schema.sql
   for migration in user_role.sql migration_gallery.sql music.sql gallery_frame.sql note.sql progress.sql migration_token_version.sql migration_features.sql migration_review_fixes.sql; do
     mysql -u root -p xiaolai_blog < "sql/$migration"
   done
   ```

2. 安装前端依赖并创建管理员。密码至少 12 位，脚本只输出 BCrypt 哈希，不会输出密码；请通过环境变量输入，避免写入 shell 历史。

   ```bash
   (cd blog-frontend && npm ci)
   export BLOG_ADMIN_PASSWORD='replace-with-a-long-random-password'
   ADMIN_HASH=$(node tools/create_admin_hash.mjs)
   mysql -u root -p xiaolai_blog -e \
     "INSERT INTO user (username,password,nickname,email) VALUES ('admin','$ADMIN_HASH','Admin','admin@xiaolai.com');"
   unset BLOG_ADMIN_PASSWORD ADMIN_HASH
   ```

3. 使用本机数据库凭据和独立 JWT 密钥启动后端。密钥至少 32 字节，可以用 `openssl rand -hex 32` 生成；不要提交真实密钥。

   ```bash
   export SPRING_DATASOURCE_USERNAME=your_local_user
   export SPRING_DATASOURCE_PASSWORD=your_local_password
   export JWT_SECRET=your_random_secret_of_at_least_32_bytes
   mvn spring-boot:run
   ```

   数据库默认地址为 `localhost:3306/xiaolai_blog`，可通过 `SPRING_DATASOURCE_URL` 覆盖。后端端口为 `8081`。

4. 在另一终端启动前端：

   ```bash
   cd blog-frontend
   npm ci
   npm run dev
   ```

   打开 `http://localhost:3000`，开发服务器将 `/api` 和 `/uploads` 转发到后端。

## 测试与构建

```bash
# 后端单元测试、H2 接口回归和可执行 jar
mvn -B verify

# 前端数据安全测试、TypeScript 检查和生产构建
cd blog-frontend
npm ci
npm test
npm run build
cd ..

# 部署成功、失败中止及回滚测试（模拟服务，不连接服务器）
python3 -m unittest discover -s tools/tests -v
bash -n deploy.sh tools/deploy_backend.sh tools/deploy_frontend.sh tools/verify_mysql.sh
```

真实 MySQL 回归使用一个运行中的独立测试 MySQL 服务。指定的用户需要创建、删除测试数据库的权限：

```bash
export MYSQL_TEST_HOST=127.0.0.1
export MYSQL_TEST_PORT=3306
export MYSQL_TEST_USER=your_test_user
export MYSQL_TEST_PASSWORD=your_test_password
bash tools/verify_mysql.sh
```

脚本创建随机命名的 `xiaolai_test_*` 数据库，导入实际建表与迁移 SQL，验证旧用户表升级及重复迁移，再运行认证、权限、文章、评论、媒体和公开页面接口回归。脚本退出时删除自己创建的测试数据库。不要将这些环境变量指向生产 MySQL。Maven 不在 PATH 中时，可通过 `MVN` 指定其可执行文件的绝对路径。

GitHub Actions 会在推送到 `main`、创建/更新 PR 或手动触发时执行：

- Java 21 的完整测试和打包。
- 独立 MySQL 8.0 的建表、迁移和接口回归。
- Node.js 22 的前端测试、类型检查、依赖安全检查与构建。
- 部署脚本语法和回滚测试。

工作流没有生产凭据，也不会自动部署。

## 发布

现有服务器的实际端口、备份定时器、恢复演练结果与发布验收见 [生产运维记录](ops/README.md)。

缺陷与修复对应关系见 [PROJECT_REVIEW.md](PROJECT_REVIEW.md) 和 [REPAIR_NOTES.md](REPAIR_NOTES.md)。

发布前需要备份生产数据库、上传目录和服务器环境配置，并检查备份可读取；保存当前 jar、前端首页和实际服务端口。GitHub 源码仓库不包含用户数据备份。数据库备份可以使用 `mysqldump --single-transaction --routines --triggers`，密码通过受保护的客户端配置提供；备份应保存到服务器之外，定期在独立数据库演练恢复。

服务器应在 `BACKEND_DIR/blog.env` 中提供 `DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`，可按需设置 `DB_HOST`、`DB_NAME`。Java 应用的连接地址由 Spring 配置决定；自定义数据库地址时也要配置 `SPRING_DATASOURCE_URL`，使其与迁移目标一致。保持环境文件仅授权账号可读。

当前版本不提供前台注册、私人笔记、学习进度和复习计划接口。`note.sql`、`progress.sql` 与相关迁移仅作为历史数据库兼容材料保留，不应据此判断当前页面或 API 能力。

确认测试和备份后，手动发布：

```bash
SERVER=your_ssh_host \
BACKEND_DIR=/your/backend/path \
FRONTEND_DIR=/your/frontend/path \
SITE_URL=https://your.domain \
BACKEND_HEALTH_URL=http://127.0.0.1:8081/api/v1/rss \
bash deploy.sh all
```

此脚本针对已有的 `blog` systemd 服务、`www:www` 文件属主和 Nginx 静态目录。首次安装服务器时需要先配置这些服务及旧版本文件。脚本先为数据库生成迁移前快照，再执行迁移，成功后才替换 jar；迁移失败会停止发布并保留快照，后端健康检查失败会恢复旧 jar，同时必须根据提示先恢复数据库快照再重试。前端保留旧 hash 资源，最后原子替换首页；前端健康检查失败会恢复旧首页。前端发布失败时，已成功发布的后端会保留，请按报错处理并重试。

后端健康检查要求 RSS 响应包含 `<rss` 标记，前端健康检查要求首页和 `/gallery` 返回包含 Vue 应用根节点的文档。上传目录的静态访问只允许图片、音频和视频扩展名，历史文档或无扩展名文件不会再通过 `/uploads/**` 直接下载。

令牌版本迁移会使旧登录状态失效，需要重新登录；退出登录和修改密码会注销同一账号的全部会话。发布后应验证页面访问、登录、文章发布、媒体上传、评论、RSS 和管理接口权限，并监控 HTTP 错误率、后端日志及磁盘空间。生产服务器配置、实际网络与备份恢复仍需在目标环境验收。

## 功能升级

`FEATURE_UPGRADE.md` 保留为历史版本说明，其中的私人笔记、学习计划和前台账号内容不适用于当前 HEAD。当前生产邮件与 HTTPS 状态见 [ops/README.md](ops/README.md)。
