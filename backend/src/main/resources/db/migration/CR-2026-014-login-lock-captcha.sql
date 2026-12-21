-- CR-2026-014：登录失败锁定与登录验证码（增量脚本，按实际库名执行）
ALTER TABLE `user`
    ADD COLUMN `failed_attempts` INT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数：成功或重置后清零' AFTER `pwd_version`,
    ADD COLUMN `locked_until` DATETIME NULL COMMENT '账号锁定到期时间，NULL 表示未锁定' AFTER `failed_attempts`;
