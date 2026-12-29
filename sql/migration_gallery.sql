-- Gallery feature migration
-- Run this against xiaolai_blog database

-- 1. Create media_category table
CREATE TABLE IF NOT EXISTS `media_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT 'Category name',
    `slug` VARCHAR(100) NOT NULL COMMENT 'URL-friendly identifier',
    `description` VARCHAR(200) DEFAULT NULL COMMENT 'Optional description',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mc_slug` (`slug`),
    UNIQUE KEY `uk_mc_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Media gallery categories';

-- 2. Add title and category_id to media table. Each operation is conditional
-- because this file is also used by retryable deployments.
SET @add_media_title = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE `media` ADD COLUMN `title` VARCHAR(200) DEFAULT NULL COMMENT ''Image caption / title'' AFTER `original_name`',
        'SELECT 1')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'media' AND column_name = 'title'
);
PREPARE media_title_stmt FROM @add_media_title;
EXECUTE media_title_stmt;
DEALLOCATE PREPARE media_title_stmt;

SET @add_media_category = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE `media` ADD COLUMN `category_id` BIGINT DEFAULT NULL COMMENT ''Media category ID'' AFTER `title`',
        'SELECT 1')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'media' AND column_name = 'category_id'
);
PREPARE media_category_stmt FROM @add_media_category;
EXECUTE media_category_stmt;
DEALLOCATE PREPARE media_category_stmt;

-- 3. Insert a default category
INSERT IGNORE INTO `media_category` (`name`, `slug`, `description`) VALUES
('未分类', 'uncategorized', 'Default category');
