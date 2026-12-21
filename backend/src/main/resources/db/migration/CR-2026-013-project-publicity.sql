-- CR-2026-013：项目流程参数化（增量脚本，按实际库名执行）
ALTER TABLE `project`
    ADD COLUMN `publicity_days` INT NOT NULL DEFAULT 5 COMMENT '公示工作日数：1-15，默认5' AFTER `require_poverty`,
    ADD COLUMN `need_publicity` TINYINT NOT NULL DEFAULT 1 COMMENT '是否需要公示：1需要 0不需要' AFTER `publicity_days`;
