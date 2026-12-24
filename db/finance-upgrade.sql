-- 给已经存在的 secondplatform 数据库补 FinanceManager 的 3 张表（可重复执行）
USE secondplatform;

CREATE TABLE IF NOT EXISTS t_finance_user (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)     NOT NULL UNIQUE,
    password    VARCHAR(100)    NOT NULL COMMENT 'BCrypt 加密后的密码',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 用户表';

CREATE TABLE IF NOT EXISTS t_finance_session (
    token_hash  CHAR(64)        NOT NULL PRIMARY KEY COMMENT '登录令牌的 SHA-256',
    user_id     BIGINT UNSIGNED NOT NULL,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at  DATETIME        NOT NULL,
    CONSTRAINT fk_finance_session_user FOREIGN KEY (user_id) REFERENCES t_finance_user(id) ON DELETE CASCADE,
    INDEX idx_finance_session_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 登录令牌';

CREATE TABLE IF NOT EXISTS t_finance_backup (
    user_id     BIGINT UNSIGNED NOT NULL PRIMARY KEY,
    payload     LONGTEXT        NOT NULL COMMENT '客户端全量备份 JSON 字符串',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_finance_backup_user FOREIGN KEY (user_id) REFERENCES t_finance_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='FinanceManager 全量数据备份';
