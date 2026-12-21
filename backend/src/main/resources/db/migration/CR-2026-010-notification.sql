-- CR-2026-010：站内消息通知表（增量脚本，按实际库名执行；不重建其他表）
CREATE TABLE IF NOT EXISTS `notification`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '接收人 user id',
    `type`       VARCHAR(50)     NOT NULL COMMENT '事件类型：APPLICATION_SUBMITTED/APPROVED/REJECTED/NOTICE_START/NOTICE_END/OBJECTION_SUBMITTED/OBJECTION_HANDLED',
    `title`      VARCHAR(100)    NOT NULL COMMENT '标题',
    `content`    VARCHAR(500)    NOT NULL COMMENT '内容',
    `biz_type`   VARCHAR(20)              DEFAULT NULL COMMENT '业务类型：APPLICATION/NOTICE/OBJECTION',
    `biz_id`     BIGINT UNSIGNED          DEFAULT NULL COMMENT '业务 id',
    `read_flag`  TINYINT         NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_read` (`user_id`, `read_flag`),
    KEY `idx_user_created` (`user_id`, `created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='站内消息表';
