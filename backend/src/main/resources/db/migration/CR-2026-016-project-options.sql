-- CR-2026-016：项目类别与金额档位可配置选项（增量脚本，按实际库名执行）
CREATE TABLE IF NOT EXISTS `project_option`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `option_type` TINYINT         NOT NULL COMMENT '选项类型：1项目类别 2金额档位',
    `label`       VARCHAR(50)     NOT NULL COMMENT '类别名称 / 金额档位名称（如 国家助学金二等）',
    `amount`      DECIMAL(10, 2)  NULL DEFAULT NULL COMMENT '金额档位对应金额（元/人）；项目类别为空',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '排序号，小的在前',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_type_sort` (`option_type`, `sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='项目选项表（类别与金额档位）';

ALTER TABLE `project`
    ADD COLUMN `amount_label` VARCHAR(50) NULL DEFAULT NULL COMMENT '金额档位名称，如 国家助学金二等；NULL 表示未分档（CR-2026-016）' AFTER `amount`;

-- 仅在选项表为空时写入默认选项，避免覆盖管理员已维护的数据
INSERT INTO `project_option` (`option_type`, `label`, `amount`, `sort_no`)
SELECT t.option_type, t.label, t.amount, t.sort_no
FROM (SELECT 1 AS option_type, '国家奖学金' AS label, NULL AS amount, 10 AS sort_no
      UNION ALL SELECT 1, '国家励志奖学金', NULL, 20
      UNION ALL SELECT 1, '国家助学金', NULL, 30
      UNION ALL SELECT 1, '校级奖学金', NULL, 40
      UNION ALL SELECT 1, '家庭经济困难认定', NULL, 50
      UNION ALL SELECT 2, '国家奖学金（标准）', 8000.00, 10
      UNION ALL SELECT 2, '国家励志奖学金（标准）', 5000.00, 20
      UNION ALL SELECT 2, '国家助学金一等', 4500.00, 30
      UNION ALL SELECT 2, '国家助学金二等', 3300.00, 40
      UNION ALL SELECT 2, '国家助学金三等', 2500.00, 50
      UNION ALL SELECT 2, '建档（不发放金额）', 0.00, 60) t
WHERE NOT EXISTS (SELECT 1 FROM `project_option`);

-- 为已有项目回填金额档位名称（仅当 amount_label 为空且金额匹配默认档位）
UPDATE `project` p
    JOIN `project_option` o ON o.option_type = 2 AND o.amount = p.amount AND o.deleted = 0
SET p.amount_label = o.label
WHERE p.amount_label IS NULL;
