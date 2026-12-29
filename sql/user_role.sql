-- 用户角色：区分管理员与普通注册用户（普通用户可用学习工具，不能进管理后台）
-- Idempotent so a retry after a partially completed release is safe.
SET @add_role = (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE `user` ADD COLUMN `role` VARCHAR(20) NOT NULL DEFAULT ''user'' COMMENT ''admin/user''',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'user' AND column_name = 'role'
);
PREPARE role_stmt FROM @add_role;
EXECUTE role_stmt;
DEALLOCATE PREPARE role_stmt;
UPDATE `user` SET `role` = 'admin' WHERE `username` = 'admin';
