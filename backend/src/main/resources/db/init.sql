-- ============================================================
-- 奖助学金评审流程管理系统 - 初始化脚本（阶段 1–8 + 套餐 B）
-- 用法（在项目根目录执行；PowerShell 不支持 "<" 重定向）：
--   & 'E:\SQL\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p123456 --default-character-set=utf8mb4 `
--     -e "source C:/Users/ASUS-pc/WorkBuddy/project-1/backend/src/main/resources/db/init.sql"
-- 注意：会 DROP 重建全部 14 张表；第 12 节是演示数据（账号 55 → 65），整段可删
--      初始密码均为 123456，库内存 BCrypt 密文
-- ============================================================

-- 1. 建库
CREATE DATABASE IF NOT EXISTS `scholarship`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE `scholarship`;

-- 2. 清表（顺序不重要，本项目未建物理外键）
DROP TABLE IF EXISTS `notification`;
DROP TABLE IF EXISTS `project_option`;
DROP TABLE IF EXISTS `project_field`;
DROP TABLE IF EXISTS `class_info`;
DROP TABLE IF EXISTS `department`;
DROP TABLE IF EXISTS `poverty_cert`;
DROP TABLE IF EXISTS `operation_log`;
DROP TABLE IF EXISTS `objection`;
DROP TABLE IF EXISTS `notice`;
DROP TABLE IF EXISTS `application`;
DROP TABLE IF EXISTS `quota`;
DROP TABLE IF EXISTS `project`;
DROP TABLE IF EXISTS `holiday`;
DROP TABLE IF EXISTS `user`;

-- 3. 用户表：role 0 学生 / 2 辅导员 / 3 院系管理员（评议小组已于 2026-12-02 删除）
CREATE TABLE `user`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`   VARCHAR(50)     NOT NULL COMMENT '登录账号',
    `password`   VARCHAR(100)    NOT NULL COMMENT 'BCrypt 密文（60 位）',
    `real_name`  VARCHAR(50)     NOT NULL COMMENT '真实姓名',
    `role`       TINYINT         NOT NULL DEFAULT 0 COMMENT '角色：0学生 2辅导员 3院系管理员',
    `student_no` VARCHAR(20)              DEFAULT NULL COMMENT '学号（管理员为空）',
    `class_name` VARCHAR(50)              DEFAULT NULL COMMENT '班级（学生填；辅导员为空）',
    `department_id` BIGINT UNSIGNED       DEFAULT NULL COMMENT '所属系：辅导员必填；管理员为空（学生的系由 class_info 推）',
    `phone`      VARCHAR(20)              DEFAULT NULL COMMENT '手机号',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `status`     TINYINT         NOT NULL DEFAULT 0 COMMENT '账号状态：0正常 1停用',
    `must_change_password` TINYINT NOT NULL DEFAULT 1 COMMENT '首次登录需改密：0否 1是（默认首次登录强制改密）',
    `pwd_version` INT            NOT NULL DEFAULT 0 COMMENT '密码版本：改密/重置后+1，旧 token 失效',
    `failed_attempts` INT        NOT NULL DEFAULT 0 COMMENT '连续登录失败次数：成功或重置后清零（CR-2026-014）',
    `locked_until` DATETIME      NULL COMMENT '账号锁定到期时间，NULL 表示未锁定',
    `deleted`    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_class_name` (`class_name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户表';

-- 3.1 组织架构：系 → 班 两层（专业只体现在班级名里，不单独建表）
CREATE TABLE `department`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       VARCHAR(50)     NOT NULL COMMENT '系名称',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='系';

CREATE TABLE `class_info`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `class_name`    VARCHAR(50)     NOT NULL COMMENT '班级名称（与 user.class_name 对应）',
    `department_id` BIGINT UNSIGNED NOT NULL COMMENT '所属系',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_class_name` (`class_name`),
    KEY `idx_department` (`department_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='班级（挂系）';

-- 4. 评审项目
CREATE TABLE `project`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`         VARCHAR(100)    NOT NULL COMMENT '项目名称',
    `category`     VARCHAR(50)     NOT NULL COMMENT '项目类别，如 国家奖学金（取自 project_option 快照）',
    `amount`       DECIMAL(10, 2)  NOT NULL DEFAULT 0.00 COMMENT '金额（元/人）',
    `amount_label` VARCHAR(50)     NULL DEFAULT NULL COMMENT '金额档位名称，如 国家助学金二等；NULL 表示未分档（CR-2026-016）',
    `total_quota`  INT             NOT NULL DEFAULT 0 COMMENT '全院总名额',
    `apply_start`  DATETIME        NOT NULL COMMENT '申请开始时间',
    `apply_end`    DATETIME        NOT NULL COMMENT '申请截止时间',
    `status`       TINYINT         NOT NULL DEFAULT 0 COMMENT '0未开始 1申请中 2评议中 3公示中 4已结束',
    `project_type` TINYINT         NOT NULL DEFAULT 0 COMMENT '项目类型：0奖学金 1建档',
    `require_poverty` TINYINT      NOT NULL DEFAULT 0 COMMENT '是否要求已建档：1励志奖学金 0其他',
    `publicity_days`   INT          NOT NULL DEFAULT 5 COMMENT '公示工作日数：1-15，默认5（CR-2026-013）',
    `need_publicity`   TINYINT      NOT NULL DEFAULT 1 COMMENT '是否需要公示：1需要 0不需要（审核通过直接生效）',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='评审项目表';

-- 4.0 项目可配置选项（CR-2026-016）：管理员在项目弹窗内维护「项目类别」「金额档位」候选项
--     option_type：1 项目类别（label 为类别名，amount 为空）/ 2 金额档位（label 为档位名，amount 为元/人）
CREATE TABLE `project_option`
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

-- 4.1 项目申请表单配置（阶段 8）：每个项目自己决定学生要填什么
--     mode：0 隐藏 / 1 选填 / 2 必填；builtin=1 表示 5 个内置字段，0 表示管理员自定义
CREATE TABLE `project_field`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id`  BIGINT UNSIGNED NOT NULL COMMENT '评审项目 id',
    `field_code`  VARCHAR(40)     NOT NULL COMMENT '内置：reason/gpa/rank/difficulty/material；自定义：c_xxx',
    `field_label` VARCHAR(50)     NOT NULL COMMENT '显示名称',
    `field_type`  VARCHAR(20)     NOT NULL DEFAULT 'text' COMMENT '内置：text/number/file；自定义：text/textarea/number/date/select',
    `options_json` TEXT           NULL COMMENT 'select 下拉选项 JSON 数组（CR-2026-012），其它类型为空',
    `mode`        TINYINT         NOT NULL DEFAULT 1 COMMENT '0隐藏 1选填 2必填',
    `builtin`     TINYINT         NOT NULL DEFAULT 0 COMMENT '1内置 0自定义',
    `sort_no`     INT             NOT NULL DEFAULT 0 COMMENT '展示顺序',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`     TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_project_field` (`project_id`, `field_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='项目申请表单字段配置';

-- 5. 名额（项目 + 系 组合唯一）：名额只下达到系，系内如何分到班由系里线下决定
CREATE TABLE `quota`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id`    BIGINT UNSIGNED NOT NULL COMMENT '评审项目 id',
    `department_id` BIGINT UNSIGNED NOT NULL COMMENT '系 id',
    `student_count` INT             NOT NULL DEFAULT 0 COMMENT '下达时手填的系人数（R3 分母）',
    `quota_num`     INT             NOT NULL DEFAULT 0 COMMENT '下达名额',
    `used_num`      INT             NOT NULL DEFAULT 0 COMMENT '已用名额',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_project_department` (`project_id`, `department_id`),
    KEY `idx_department` (`department_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='系名额表';

-- 6. 申请
-- active_flag 是 R1「学生+项目唯一（排除已驳回）」的索引兜底列：
--   有效申请 = 1，已驳回 / 已撤回 = NULL，MySQL 允许多个 NULL，从而实现"部分唯一"。
CREATE TABLE `application`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id`       BIGINT UNSIGNED NOT NULL COMMENT '评审项目 id',
    `student_id`       BIGINT UNSIGNED NOT NULL COMMENT '申请学生 id',
    `reason`           VARCHAR(500)             DEFAULT NULL COMMENT '申请理由（是否必填由项目字段配置决定）',
    `gpa`              DECIMAL(4, 2)            DEFAULT NULL COMMENT '绩点',
    `rank_no`          INT                      DEFAULT NULL COMMENT '班级/专业排名',
    `difficulty_level` TINYINT         NOT NULL DEFAULT 0 COMMENT '0未认定 1A 2B 3C',
    `material_path`    VARCHAR(255)             DEFAULT NULL COMMENT '材料路径（阶段2不启用文件上传，恒为空）',
    `final_level`      TINYINT                  DEFAULT NULL COMMENT '老师录入的最终认定等级：1=A 2=B 3=C（仅建档项目）',
    `auto_review_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '机器预审：0未审 1通过 2预警 3不通过（仅奖学金）',
    `auto_review_reason` VARCHAR(500)            DEFAULT NULL COMMENT '机器预审原因，分号分隔',
    `auto_reviewed_at`   DATETIME                 DEFAULT NULL COMMENT '机器预审时间',
    `status`           TINYINT         NOT NULL DEFAULT 0 COMMENT '0已提交 2待审核 3公示中 4已通过 5已驳回',
    `reject_reason`    VARCHAR(500)             DEFAULT NULL COMMENT '辅导员驳回意见（状态 5 时有值，重新提交后清空）',
    `notice_id`        BIGINT UNSIGNED          DEFAULT NULL COMMENT '所属公示批次（4→3 时写入，重提清空）',
    `active_flag`      TINYINT                  DEFAULT 1 COMMENT '唯一性辅助列：有效=1，驳回/撤回=NULL',
    `extra_json`       TEXT                     DEFAULT NULL COMMENT '自定义字段值（JSON：{"c_xxx":"值"}）',
    `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`          TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stu_project_active` (`student_id`, `project_id`, `active_flag`),
    KEY `idx_project_status` (`project_id`, `status`),
    KEY `idx_student` (`student_id`),
    KEY `idx_notice` (`notice_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='申请表';

-- 7. 节假日（阶段 2 只建表 + 种子数据，阶段 4 工作日算法使用）
CREATE TABLE `holiday`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `holiday_date` DATE            NOT NULL COMMENT '日期',
    `name`         VARCHAR(50)     NOT NULL COMMENT '节假日名称',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_date` (`holiday_date`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='节假日表';

-- 7.1 公示批次（项目级批次，结束日期由 5 个工作日算法生成）
CREATE TABLE `notice`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id` BIGINT UNSIGNED NOT NULL COMMENT '评审项目 id',
    `start_date` DATE            NOT NULL COMMENT '公示开始日期',
    `end_date`   DATE            NOT NULL COMMENT '公示结束日期（5 个工作日，含当天）',
    `status`     TINYINT         NOT NULL DEFAULT 0 COMMENT '0公示中 1已结束',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_project` (`project_id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='公示批次表';

-- 7.3 异议（阶段 4：仅公示期内可提交，处理结果 维持原判/改判 二选一）
CREATE TABLE `objection`
(
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `application_id` BIGINT UNSIGNED NOT NULL COMMENT '申请 id',
    `student_id`     BIGINT UNSIGNED NOT NULL COMMENT '提出异议的学生 id',
    `content`        VARCHAR(500)    NOT NULL COMMENT '异议内容',
    `status`         TINYINT         NOT NULL DEFAULT 0 COMMENT '0待处理 1维持原判 2改判',
    `handle_opinion` VARCHAR(500)             DEFAULT NULL COMMENT '处理意见',
    `handled_at`     DATETIME                 DEFAULT NULL COMMENT '处理时间',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`        TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_application` (`application_id`),
    KEY `idx_student` (`student_id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='异议表';

-- 7.4 操作日志（阶段 4：只增不改，记录所有状态变更）
CREATE TABLE `operation_log`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `operator_id`   BIGINT UNSIGNED NOT NULL COMMENT '操作人 id',
    `operator_name` VARCHAR(50)     NOT NULL COMMENT '操作人姓名（快照）',
    `action`        VARCHAR(50)     NOT NULL COMMENT '动作，如 提交申请/审核通过/发起公示',
    `target_type`   VARCHAR(20)     NOT NULL COMMENT '对象类型：APPLICATION/NOTICE/OBJECTION',
    `target_id`     BIGINT UNSIGNED NOT NULL COMMENT '对象 id',
    `before_status` TINYINT                  DEFAULT NULL COMMENT '变更前状态',
    `after_status`  TINYINT                  DEFAULT NULL COMMENT '变更后状态',
    `opinion`       VARCHAR(500)             DEFAULT NULL COMMENT '意见/说明',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`       TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：只增不改，恒为 0',
    PRIMARY KEY (`id`),
    KEY `idx_target` (`target_type`, `target_id`),
    KEY `idx_operator` (`operator_id`),
    KEY `idx_created` (`created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='操作日志表（只增不改）';

-- 7.5 建档认定结果（阶段 5：只存在「公示结束」后由建档申请生成的认定结果）
--     建档申请本身复用 application；本表只存结果，一个学生一学年一条
CREATE TABLE `poverty_cert`
(
    `id`                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `student_id`            BIGINT UNSIGNED NOT NULL COMMENT '学生 id',
    `academic_year`         VARCHAR(9)      NOT NULL COMMENT '认定学年，如 2025-2026',
    `level`                 TINYINT         NOT NULL COMMENT '认定等级：1 A / 2 B / 3 C',
    `source_application_id` BIGINT UNSIGNED          DEFAULT NULL COMMENT '来源建档申请 id',
    `certified_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '认定时间（公示结束）',
    `created_at`            DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `deleted`               TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_year` (`student_id`, `academic_year`),
    KEY `idx_student` (`student_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='家庭经济困难认定结果表';

-- 7.5.1 站内消息（CR-2026-010）：每条通知只属于一个用户，仅操作本人数据
CREATE TABLE `notification`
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

-- 7.9 组织架构种子：2 个系、4 个班（专业只体现在班级名里）
INSERT INTO `department` (`id`, `name`)
VALUES (1, '计算机系'),
       (2, '软件系');

INSERT INTO `class_info` (`class_name`, `department_id`)
VALUES ('计算机24-1', 1),
       ('计算机24-2', 1),
       ('计算机24-3', 1),
       ('软件24-1', 2);

-- 8. 测试账号（11 个，密码均为 123456）
--    学生 / 评议成员用「学号」登录（账号 = 学号，与真实名单一致）；辅导员与管理员无学号，仍用账号名登录
--    2224012103–2107 是普通学生账号（原评议成员，评议模块已删除）
--    2224022101 赵小刚放另一个班，用于验证跨班 403
--    辅导员管「系」：teacher01 = 计算机系（24-1/24-2/24-3），teacher02 = 软件系（用于跨系 403）
INSERT INTO `user` (`username`, `password`, `real_name`, `role`, `student_no`, `class_name`, `phone`)
VALUES ('2224012101', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李小明', 0, '2224012101', '计算机24-3', '13800000001'),
       ('2224012102', '$2a$10$z0gn4oltlYKX9V4KOT.Rm.kYb.mZRhpzk1wRuZu1jVCc68JVSmXOu', '王小雨', 0, '2224012102', '计算机24-3', '13800000002'),
       ('2224022101', '$2a$10$z0gn4oltlYKX9V4KOT.Rm.kYb.mZRhpzk1wRuZu1jVCc68JVSmXOu', '赵小刚', 0, '2224022101', '计算机24-2', '13800000003'),
       ('2224012103', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '陈组长', 0, '2224012103', '计算机24-3', '13800000004'),
       ('2224012104', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '刘评议', 0, '2224012104', '计算机24-3', '13800000007'),
       ('2224012105', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张评议', 0, '2224012105', '计算机24-3', '13800000008'),
       ('2224012106', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '杨评议', 0, '2224012106', '计算机24-3', '13800000009'),
       ('2224012107', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '黄评议', 0, '2224012107', '计算机24-3', '13800000010'),
       ('teacher01', '$2a$10$OnQTa3pLcg/X4jaZw2OVBeg6Z3WooxjpTIwG7x2IFWPDHVGejENvW', '张老师', 2, NULL, NULL, '13800000005'),
       ('teacher02', '$2a$10$OnQTa3pLcg/X4jaZw2OVBeg6Z3WooxjpTIwG7x2IFWPDHVGejENvW', '李老师', 2, NULL, NULL, '13800000011'),
       ('admin01', '$2a$10$OnQTa3pLcg/X4jaZw2OVBeg6Z3WooxjpTIwG7x2IFWPDHVGejENvW', '刘管理员', 3, NULL, NULL, '13800000006');

-- 8.1 辅导员绑系（学生不绑，学生的系由 class_info 反查）
UPDATE `user` SET `department_id` = 1 WHERE `username` = 'teacher01';
UPDATE `user` SET `department_id` = 2 WHERE `username` = 'teacher02';

-- 8.2 评议小组已删除（2026-12-02），原 5 个评议账号保留为学生账号，无额外标志


-- 8.1 真实班级名单（计算机24-3，44 人；账号=学号，密码均为 123456）
--     计算机24-3 学生 = 44 真实名单 + 2 测试学生（李小明、王小雨）+ 5 名兼职评议成员 = 51
INSERT INTO `user` (`username`, `password`, `real_name`, `role`, `student_no`, `class_name`, `phone`)
VALUES ('2224012001', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张敏睿', 0, '2224012001', '计算机24-3', NULL),
       ('2224052026', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '刘子涛', 0, '2224052026', '计算机24-3', NULL),
       ('2224052032', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '郭家瑞', 0, '2224052032', '计算机24-3', NULL),
       ('2224052033', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '刘博宇', 0, '2224052033', '计算机24-3', NULL),
       ('2224052034', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '厉瀚中', 0, '2224052034', '计算机24-3', NULL),
       ('2224052036', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '汪岳朋', 0, '2224052036', '计算机24-3', NULL),
       ('2224052037', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '韩金鹏', 0, '2224052037', '计算机24-3', NULL),
       ('2224052039', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '袁默', 0, '2224052039', '计算机24-3', NULL),
       ('2224052040', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李翔', 0, '2224052040', '计算机24-3', NULL),
       ('2224052042', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '冯遵尚', 0, '2224052042', '计算机24-3', NULL),
       ('2224052044', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '姚佳威', 0, '2224052044', '计算机24-3', NULL),
       ('2224052046', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '孙宇', 0, '2224052046', '计算机24-3', NULL),
       ('2224052048', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '潘静', 0, '2224052048', '计算机24-3', NULL),
       ('2224052049', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张宇涵', 0, '2224052049', '计算机24-3', NULL),
       ('2224052050', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '章梓轩', 0, '2224052050', '计算机24-3', NULL),
       ('2224052053', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '魏张经天', 0, '2224052053', '计算机24-3', NULL),
       ('2224052057', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '杨好', 0, '2224052057', '计算机24-3', NULL),
       ('2224052061', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '马子骏', 0, '2224052061', '计算机24-3', NULL),
       ('2224052063', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '倪彤乐', 0, '2224052063', '计算机24-3', NULL),
       ('2224052065', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '汪品桥', 0, '2224052065', '计算机24-3', NULL),
       ('2224052066', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '刘晋良', 0, '2224052066', '计算机24-3', NULL),
       ('2224052067', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李易龙', 0, '2224052067', '计算机24-3', NULL),
       ('2224052068', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张轶赫', 0, '2224052068', '计算机24-3', NULL),
       ('2224052072', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李素裕', 0, '2224052072', '计算机24-3', NULL),
       ('2224052075', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '宋超', 0, '2224052075', '计算机24-3', NULL),
       ('2224052076', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李梓恒', 0, '2224052076', '计算机24-3', NULL),
       ('2224052082', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '钟国庆', 0, '2224052082', '计算机24-3', NULL),
       ('2224052088', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张坤鹏', 0, '2224052088', '计算机24-3', NULL),
       ('2224052094', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张昕玥', 0, '2224052094', '计算机24-3', NULL),
       ('2224052095', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '施文婕', 0, '2224052095', '计算机24-3', NULL),
       ('2224052099', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李明浩', 0, '2224052099', '计算机24-3', NULL),
       ('2224052100', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李丰宇', 0, '2224052100', '计算机24-3', NULL),
       ('2224052101', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '李娜希', 0, '2224052101', '计算机24-3', NULL),
       ('2224052102', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '孙鑫旺', 0, '2224052102', '计算机24-3', NULL),
       ('2224052106', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张羽', 0, '2224052106', '计算机24-3', NULL),
       ('2224052107', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '钱程雷', 0, '2224052107', '计算机24-3', NULL),
       ('2224052117', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '王牌', 0, '2224052117', '计算机24-3', NULL),
       ('2224052123', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张晏源', 0, '2224052123', '计算机24-3', NULL),
       ('2224052134', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张爽', 0, '2224052134', '计算机24-3', NULL),
       ('2224052142', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '张子骏', 0, '2224052142', '计算机24-3', NULL),
       ('2224052143', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '韦正江', 0, '2224052143', '计算机24-3', NULL),
       ('2224052145', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '刘骐瑞', 0, '2224052145', '计算机24-3', NULL),
       ('2224052147', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '黄立城', 0, '2224052147', '计算机24-3', NULL),
       ('2224052149', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '夏雨绮', 0, '2224052149', '计算机24-3', NULL);

-- 9. 演示用评审项目（申请期足够长，方便本阶段验证；删除它可完整演示新建流程）
--    口径：project_type 0 奖学金（辅导员审核）/ 1 建档（老师审核并录入 A/B/C）
INSERT INTO `project` (`name`, `category`, `amount`, `amount_label`, `total_quota`, `apply_start`, `apply_end`, `status`,
                       `project_type`, `require_poverty`)
VALUES ('2026 年国家励志奖学金', '国家励志奖学金', 5000.00, '国家励志奖学金（标准）', 5, '2026-09-01 00:00:00', '2027-06-30 23:59:59', 1, 0, 1),
       ('2025-2026 学年家庭经济困难认定', '家庭经济困难认定', 0.00, '建档（不发放金额）', 0, '2025-09-01 00:00:00', '2027-06-30 23:59:59', 1, 1, 0);

-- 9.0.1 项目类别与金额档位选项（CR-2026-016；管理员可在项目弹窗内增删改）
INSERT INTO `project_option` (`option_type`, `label`, `amount`, `sort_no`)
VALUES (1, '国家奖学金', NULL, 10),
       (1, '国家励志奖学金', NULL, 20),
       (1, '国家助学金', NULL, 30),
       (1, '校级奖学金', NULL, 40),
       (1, '家庭经济困难认定', NULL, 50),
       (2, '国家奖学金（标准）', 8000.00, 10),
       (2, '国家励志奖学金（标准）', 5000.00, 20),
       (2, '国家助学金一等', 4500.00, 30),
       (2, '国家助学金二等', 3300.00, 40),
       (2, '国家助学金三等', 2500.00, 50),
       (2, '建档（不发放金额）', 0.00, 60);

-- 9.0 申请表单配置（每个项目自己决定要学生填什么）
--     励志奖学金：看成绩、不传材料、等级由建档结果带出
--     建档：不看成绩、要诉求等级和材料，并演示一个自定义字段「家庭人口数」
INSERT INTO `project_field` (`project_id`, `field_code`, `field_label`, `field_type`, `mode`, `builtin`, `sort_no`)
VALUES (1, 'reason', '申请理由', 'text', 2, 1, 10),
       (1, 'gpa', '绩点', 'number', 1, 1, 20),
       (1, 'rank', '班级排名', 'number', 1, 1, 30),
       (1, 'difficulty', '困难等级', 'text', 0, 1, 40),
       (1, 'material', '证明材料', 'file', 0, 1, 50),
       (2, 'reason', '申请理由', 'text', 2, 1, 10),
       (2, 'difficulty', '诉求等级', 'text', 2, 1, 20),
       (2, 'material', '证明材料', 'file', 2, 1, 30),
       (2, 'gpa', '绩点', 'number', 0, 1, 40),
       (2, 'rank', '班级排名', 'number', 0, 1, 50),
       (2, 'c_family_size', '家庭人口数', 'number', 1, 0, 60);

-- 9.1 演示种子：王小雨在 2025-2026 学年已认定 A（便于直接验证励志奖学金资格校验）
INSERT INTO `poverty_cert` (`student_id`, `academic_year`, `level`, `source_application_id`)
SELECT `id`, '2025-2026', 1, NULL FROM `user` WHERE `username` = '2224012102';

-- 10. 节假日种子（阶段 4 公示工作日算法使用，本阶段不参与业务）
INSERT INTO `holiday` (`holiday_date`, `name`)
VALUES ('2026-01-01', '元旦'),
       ('2026-02-17', '春节'),
       ('2026-04-05', '清明节'),
       ('2026-05-01', '劳动节'),
       ('2026-06-19', '端午节'),
       ('2026-09-25', '中秋节'),
       ('2026-10-01', '国庆节');

-- ============================================================
-- 12. 套餐 B 演示数据：统计看板 / 日志查询 / Swagger 演示用
--     只 INSERT，不改表结构；依赖第 3/4/5/9 节已插入的账号、项目与表单配置
--     造数口径：
--       - quota.used_num = 该项目该系「公示中(3) + 已通过(4)」的申请条数
--       - 奖学金项目不走评议，不出现状态 1；建档项目走 0→1→2→4/5
--       - 驳回申请 active_flag = NULL；公示结束日 = 开始日 + 5 个工作日
--       - 演示数据不挂真实材料（material_path 为空），材料下载会提示文件不存在
-- ============================================================

-- 12.1 其他班学生账号 10 个（账号 = 学号，密码均为 123456）
--      计算机24-2 六人 + 软件24-1 四人，用于按系/按班统计的对比数据
INSERT INTO `user` (`username`, `password`, `real_name`, `role`, `student_no`, `class_name`, `phone`)
VALUES ('2224022102', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '陈嘉豪', 0, '2224022102', '计算机24-2', NULL),
       ('2224022103', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '林晓雨', 0, '2224022103', '计算机24-2', NULL),
       ('2224022104', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '周俊', 0, '2224022104', '计算机24-2', NULL),
       ('2224022105', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '吴倩', 0, '2224022105', '计算机24-2', NULL),
       ('2224022106', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '郑浩', 0, '2224022106', '计算机24-2', NULL),
       ('2224022107', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '孙悦', 0, '2224022107', '计算机24-2', NULL),
       ('2224032101', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '周子涵', 0, '2224032101', '软件24-1', NULL),
       ('2224032102', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '许文博', 0, '2224032102', '软件24-1', NULL),
       ('2224032103', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '何静', 0, '2224032103', '软件24-1', NULL),
       ('2224032104', '$2a$10$H6kkDBytnhijfm7nzomlkuw1ZlAvoU.ssLfocprpI.iG3GB05U0sm', '罗天宇', 0, '2224032104', '软件24-1', NULL);

-- 12.2 追加两个奖学金项目（project_type=0；名额用于演示 R3 与使用率）
INSERT INTO `project` (`id`, `name`, `category`, `amount`, `amount_label`, `total_quota`, `apply_start`, `apply_end`,
                       `status`, `project_type`, `require_poverty`)
VALUES (3, '2026 年国家奖学金', '国家奖学金', 8000.00, '国家奖学金（标准）', 2, '2026-09-01 00:00:00', '2027-06-30 23:59:59', 1, 0, 0),
       (4, '2026 年国家助学金', '国家助学金', 3300.00, '国家助学金二等', 8, '2026-09-01 00:00:00', '2027-06-30 23:59:59', 1, 0, 0);

-- 12.3 新项目的申请表单配置（内置字段；毕业/成绩类字段按奖学金口径）
INSERT INTO `project_field` (`project_id`, `field_code`, `field_label`, `field_type`, `mode`, `builtin`, `sort_no`)
VALUES (3, 'reason', '申请理由', 'text', 2, 1, 10),
       (3, 'gpa', '绩点', 'number', 2, 1, 20),
       (3, 'rank', '班级排名', 'number', 2, 1, 30),
       (3, 'difficulty', '困难等级', 'text', 0, 1, 40),
       (3, 'material', '证明材料', 'file', 0, 1, 50),
       (4, 'reason', '申请理由', 'text', 2, 1, 10),
       (4, 'gpa', '绩点', 'number', 1, 1, 20),
       (4, 'rank', '班级排名', 'number', 1, 1, 30),
       (4, 'difficulty', '困难等级', 'text', 0, 1, 40),
       (4, 'material', '证明材料', 'file', 0, 1, 50);

-- 12.4 名额：R3 按下达时手填人数分配（计算机系 53 人、软件系 10 人）
--      项目 2 是建档项目，不占名额，行保留为 0 便于看板展示「不占名额」
INSERT INTO `quota` (`project_id`, `department_id`, `student_count`, `quota_num`, `used_num`)
VALUES (1, 1, 53, 5, 2),
       (1, 2, 10, 0, 0),
       (2, 1, 53, 0, 0),
       (2, 2, 10, 0, 0),
       (3, 1, 53, 2, 1),
       (3, 2, 10, 0, 0),
       (4, 1, 53, 7, 3),
       (4, 2, 10, 1, 1);

-- 12.5 公示批次（开始日 + 5 个工作日；11-16~11-20、11-26~12-02、11-27~12-03 均无节假日）
INSERT INTO `notice` (`id`, `project_id`, `start_date`, `end_date`, `status`)
VALUES (1001, 1, '2026-11-16', '2026-11-20', 1),
       (1002, 1, '2026-11-26', '2026-12-02', 0),
       (1003, 2, '2026-11-16', '2026-11-20', 1),
       (1004, 2, '2026-11-27', '2026-12-03', 0),
       (1005, 3, '2026-11-26', '2026-12-02', 0),
       (1006, 4, '2026-11-27', '2026-12-03', 0);

-- 12.6 申请 31 条：励志 6 / 建档 10 / 国家奖学金 6 / 国家助学金 9
--      显式 id 1001 起，便于评议、公示、异议、日志按 id 关联
INSERT INTO `application` (`id`, `project_id`, `student_id`, `reason`, `gpa`, `rank_no`,
                           `difficulty_level`, `material_path`, `final_level`, `status`, `reject_reason`,
                           `notice_id`, `active_flag`, `extra_json`, `created_at`)
VALUES (1001, 1, (SELECT `id` FROM `user` WHERE `username` = '2224012102'),
        '家庭经济困难，学习成绩排名专业前列，申请国家励志奖学金。', 3.82, 3, 1, NULL, NULL, 4, NULL, 1001, 1, NULL, '2026-09-20 10:12:00'),
       (1002, 1, (SELECT `id` FROM `user` WHERE `username` = '2224052026'),
        '家庭收入来源单一，学业成绩稳定，申请国家励志奖学金。', 3.65, 5, 1, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-22 14:05:00'),
       (1003, 1, (SELECT `id` FROM `user` WHERE `username` = '2224012001'),
        '家庭经济困难，综合测评位于班级前列，申请国家励志奖学金。', 3.71, 4, 2, NULL, NULL, 3, NULL, 1002, 1, NULL, '2026-09-23 09:30:00'),
       (1004, 1, (SELECT `id` FROM `user` WHERE `username` = '2224052032'),
        '家庭负担较重，申请国家励志奖学金。', 3.10, 18, 3, NULL, NULL, 5, '家庭收入证明缺失，请补充后重新提交', NULL, NULL, NULL, '2026-09-24 16:40:00'),
       (1005, 1, (SELECT `id` FROM `user` WHERE `username` = '2224052033'),
        '家庭经济困难，学习成绩良好，申请国家励志奖学金。', 3.45, 9, 2, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-25 11:20:00'),
       (1006, 1, (SELECT `id` FROM `user` WHERE `username` = '2224022102'),
        '家庭经济困难，成绩位于专业前列，申请国家励志奖学金。', 3.55, 7, 1, NULL, NULL, 0, NULL, NULL, 1, NULL, '2026-09-26 08:50:00'),

       (1007, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052034'),
        '家庭人口较多，收入来源单一，申请家庭经济困难认定。', NULL, NULL, 1, NULL, NULL, 2, NULL, NULL, 1, '{"c_family_size":"5"}', '2026-09-28 10:00:00'),
       (1008, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052036'),
        '父母务农，家庭收入不稳定，申请家庭经济困难认定。', NULL, NULL, 2, NULL, NULL, 2, NULL, NULL, 1, '{"c_family_size":"4"}', '2026-09-28 10:30:00'),
       (1009, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052037'),
        '家庭负担较重，申请家庭经济困难认定。', NULL, NULL, 1, NULL, NULL, 2, NULL, NULL, 1, '{"c_family_size":"6"}', '2026-09-29 09:10:00'),
       (1010, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052039'),
        '家庭收入较低，申请家庭经济困难认定。', NULL, NULL, 2, NULL, NULL, 2, NULL, NULL, 1, '{"c_family_size":"3"}', '2026-09-29 10:40:00'),
       (1011, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052040'),
        '家庭经济困难，申请家庭经济困难认定。', NULL, NULL, 3, NULL, 3, 3, NULL, 1004, 1, '{"c_family_size":"4"}', '2026-09-30 11:00:00'),
       (1012, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052042'),
        '家庭人口多，收入来源少，申请家庭经济困难认定。', NULL, NULL, 1, NULL, 1, 3, NULL, 1004, 1, '{"c_family_size":"7"}', '2026-09-30 15:20:00'),
       (1013, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052044'),
        '家庭经济困难，申请家庭经济困难认定。', NULL, NULL, 1, NULL, 1, 4, NULL, 1003, 1, '{"c_family_size":"5"}', '2026-10-08 09:00:00'),
       (1014, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052046'),
        '家庭收入较低，申请家庭经济困难认定。', NULL, NULL, 2, NULL, 2, 4, NULL, 1003, 1, '{"c_family_size":"4"}', '2026-10-08 09:40:00'),
       (1015, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052048'),
        '家庭经济困难，申请家庭经济困难认定。', NULL, NULL, 3, NULL, NULL, 5, '材料中的收入情况与系统记录不一致，请核实', NULL, NULL, '{"c_family_size":"3"}', '2026-10-09 10:10:00'),
       (1016, 2, (SELECT `id` FROM `user` WHERE `username` = '2224052049'),
        '家庭经济困难，申请家庭经济困难认定。', NULL, NULL, 2, NULL, NULL, 0, NULL, NULL, 1, '{"c_family_size":"4"}', '2026-10-10 08:30:00'),

       (1017, 3, (SELECT `id` FROM `user` WHERE `username` = '2224022101'),
        '学业成绩与综合测评均位于专业前列，申请国家奖学金。', 3.90, 2, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-21 10:00:00'),
       (1018, 3, (SELECT `id` FROM `user` WHERE `username` = '2224022103'),
        '学习成绩优异，综合表现突出，申请国家奖学金。', 3.88, 3, 0, NULL, NULL, 3, NULL, 1005, 1, NULL, '2026-09-21 11:00:00'),
       (1019, 3, (SELECT `id` FROM `user` WHERE `username` = '2224032101'),
        '成绩良好，申请国家奖学金。', 3.60, 12, 0, NULL, NULL, 5, '综合排名未进入学院推荐范围', NULL, NULL, NULL, '2026-09-22 09:00:00'),
       (1020, 3, (SELECT `id` FROM `user` WHERE `username` = '2224012001'),
        '学业成绩稳定，申请国家奖学金。', 3.71, 4, 0, NULL, NULL, 0, NULL, NULL, 1, NULL, '2026-09-23 14:00:00'),
       (1021, 3, (SELECT `id` FROM `user` WHERE `username` = '2224022102'),
        '成绩位于专业前列，申请国家奖学金。', 3.55, 7, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-24 10:30:00'),
       (1022, 3, (SELECT `id` FROM `user` WHERE `username` = '2224012102'),
        '学习成绩优秀，申请国家奖学金。', 3.82, 3, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-25 09:15:00'),

       (1023, 4, (SELECT `id` FROM `user` WHERE `username` = '2224022101'),
        '家庭经济困难，日常生活费紧张，申请国家助学金。', 3.90, 2, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-26 10:00:00'),
       (1024, 4, (SELECT `id` FROM `user` WHERE `username` = '2224022103'),
        '家庭收入较低，申请国家助学金。', 3.88, 3, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-26 10:20:00'),
       (1025, 4, (SELECT `id` FROM `user` WHERE `username` = '2224012001'),
        '家庭经济困难，申请国家助学金。', 3.71, 4, 0, NULL, NULL, 3, NULL, 1006, 1, NULL, '2026-09-27 09:00:00'),
       (1026, 4, (SELECT `id` FROM `user` WHERE `username` = '2224052026'),
        '家庭收入来源单一，申请国家助学金。', 3.65, 5, 0, NULL, NULL, 3, NULL, 1006, 1, NULL, '2026-09-27 09:30:00'),
       (1027, 4, (SELECT `id` FROM `user` WHERE `username` = '2224052032'),
        '家庭负担较重，申请国家助学金。', 3.10, 18, 0, NULL, NULL, 3, NULL, 1006, 1, NULL, '2026-09-28 11:00:00'),
       (1028, 4, (SELECT `id` FROM `user` WHERE `username` = '2224022102'),
        '家庭经济困难，申请国家助学金。', 3.55, 7, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-28 14:00:00'),
       (1029, 4, (SELECT `id` FROM `user` WHERE `username` = '2224012102'),
        '家庭经济困难，申请国家助学金。', 3.82, 3, 0, NULL, NULL, 0, NULL, NULL, 1, NULL, '2026-09-29 08:40:00'),
       (1030, 4, (SELECT `id` FROM `user` WHERE `username` = '2224052033'),
        '家庭收入较低，申请国家助学金。', 3.45, 9, 0, NULL, NULL, 2, NULL, NULL, 1, NULL, '2026-09-29 15:00:00'),
       (1031, 4, (SELECT `id` FROM `user` WHERE `username` = '2224032101'),
        '家庭经济困难，申请国家助学金。', 3.60, 12, 0, NULL, NULL, 3, NULL, 1006, 1, NULL, '2026-09-30 10:00:00');

-- 12.7 认定结果：2025-2026 学年 10 条（A 4 / B 4 / C 2）
--      只有公示结束（状态 4）的建档申请才写认定；公示中的不写
INSERT INTO `poverty_cert` (`student_id`, `academic_year`, `level`, `source_application_id`, `certified_at`)
VALUES ((SELECT `id` FROM `user` WHERE `username` = '2224012001'), '2025-2026', 2, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224052026'), '2025-2026', 1, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224052032'), '2025-2026', 3, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224052033'), '2025-2026', 2, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224052044'), '2025-2026', 1, 1013, '2026-11-20 18:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224052046'), '2025-2026', 2, 1014, '2026-11-20 18:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224022102'), '2025-2026', 1, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224022103'), '2025-2026', 2, NULL, '2026-06-30 16:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224032101'), '2025-2026', 3, NULL, '2026-06-30 16:00:00');

-- 12.9 异议 2 条：1 待处理 + 1 维持原判（均挂在公示中的申请上）
INSERT INTO `objection` (`id`, `application_id`, `student_id`, `content`, `status`,
                         `handle_opinion`, `handled_at`, `created_at`)
VALUES (2001, 1003, (SELECT `id` FROM `user` WHERE `username` = '2224012001'),
        '评议分与班级公示的排名不一致，申请复核打分记录。', 0, NULL, NULL, '2026-11-28 10:20:00'),
       (2002, 1011, (SELECT `id` FROM `user` WHERE `username` = '2224052040'),
        '认为评议分偏低，申请复核。', 1, '经复核，评议小组打分记录完整，维持原判。', '2026-11-29 09:30:00', '2026-11-28 14:00:00');

-- 12.10 操作日志：覆盖 6 种 target_type，供日志查询页与答辩演示
INSERT INTO `operation_log` (`operator_id`, `operator_name`, `action`, `target_type`, `target_id`,
                             `before_status`, `after_status`, `opinion`, `created_at`)
SELECT u.id, u.real_name, t.action, 'APPLICATION', t.target_id,
       t.before_status, t.after_status, t.opinion, t.created_at
FROM (SELECT '2224012102' AS username, '提交申请' AS action, 1001 AS target_id,
             CAST(NULL AS SIGNED) AS before_status, 0 AS after_status,
             CAST(NULL AS CHAR) AS opinion, '2026-09-20 10:12:00' AS created_at
      UNION ALL SELECT 'teacher01', '审核通过', 1001, 2, 4, NULL, '2026-11-12 15:00:00'
      UNION ALL SELECT '2224052026', '提交申请', 1002, NULL, 0, NULL, '2026-09-22 14:05:00'
      UNION ALL SELECT '2224012001', '提交申请', 1003, NULL, 0, NULL, '2026-09-23 09:30:00'
      UNION ALL SELECT 'teacher01', '审核通过', 1003, 2, 4, NULL, '2026-11-24 10:10:00'
      UNION ALL SELECT '2224052032', '提交申请', 1004, NULL, 0, NULL, '2026-09-24 16:40:00'
      UNION ALL SELECT 'teacher01', '审核驳回', 1004, 2, 5, '家庭收入证明缺失，请补充后重新提交', '2026-10-12 11:00:00'
      UNION ALL SELECT '2224052033', '提交申请', 1005, NULL, 0, NULL, '2026-09-25 11:20:00'
      UNION ALL SELECT '2224022102', '提交申请', 1006, NULL, 0, NULL, '2026-09-26 08:50:00'
      UNION ALL SELECT '2224052034', '提交申请', 1007, NULL, 0, NULL, '2026-09-28 10:00:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1007, 0, 2, NULL, '2026-11-10 08:50:00'
      UNION ALL SELECT '2224052036', '提交申请', 1008, NULL, 0, NULL, '2026-09-28 10:30:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1008, 0, 2, NULL, '2026-11-10 08:55:00'
      UNION ALL SELECT '2224052037', '提交申请', 1009, NULL, 0, NULL, '2026-09-29 09:10:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1009, 0, 2, NULL, '2026-11-11 10:00:00'
      UNION ALL SELECT '2224052039', '提交申请', 1010, NULL, 0, NULL, '2026-09-29 10:40:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1010, 0, 2, NULL, '2026-11-11 10:05:00'
      UNION ALL SELECT '2224052040', '提交申请', 1011, NULL, 0, NULL, '2026-09-30 11:00:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1011, 0, 2, NULL, '2026-11-18 15:00:00'
      UNION ALL SELECT 'teacher01', '审核通过', 1011, 2, 4, NULL, '2026-11-25 09:30:00'
      UNION ALL SELECT '2224052044', '提交申请', 1013, NULL, 0, NULL, '2026-10-08 09:00:00'
      UNION ALL SELECT 'teacher01', '开始审核', 1013, 0, 2, NULL, '2026-11-05 10:00:00'
      UNION ALL SELECT 'teacher01', '审核通过', 1013, 2, 4, NULL, '2026-11-12 09:00:00'
      UNION ALL SELECT 'admin01', '建档认定', 1013, NULL, NULL, 'A', '2026-11-20 18:00:00'
      UNION ALL SELECT '2224052048', '提交申请', 1015, NULL, 0, NULL, '2026-10-09 10:10:00'
      UNION ALL SELECT 'teacher01', '审核驳回', 1015, 2, 5, '材料中的收入情况与系统记录不一致，请核实', '2026-11-12 16:00:00'
      UNION ALL SELECT '2224022101', '提交申请', 1017, NULL, 0, NULL, '2026-09-21 10:00:00'
      UNION ALL SELECT '2224032101', '提交申请', 1019, NULL, 0, NULL, '2026-09-22 09:00:00'
      UNION ALL SELECT 'teacher01', '审核驳回', 1019, 2, 5, '综合排名未进入学院推荐范围', '2026-11-10 14:00:00'
      UNION ALL SELECT '2224022101', '提交申请', 1023, NULL, 0, NULL, '2026-09-26 10:00:00'
      UNION ALL SELECT '2224032101', '提交申请', 1031, NULL, 0, NULL, '2026-09-30 10:00:00') t
         JOIN `user` u ON u.username = t.username;

INSERT INTO `operation_log` (`operator_id`, `operator_name`, `action`, `target_type`, `target_id`,
                             `before_status`, `after_status`, `opinion`, `created_at`)
VALUES ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1001, NULL, 0, '2026-11-16 ~ 2026-11-20', '2026-11-16 09:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1002, NULL, 0, '2026-11-26 ~ 2026-12-02', '2026-11-26 09:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1003, NULL, 0, '2026-11-16 ~ 2026-11-20', '2026-11-16 09:10:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1004, NULL, 0, '2026-11-27 ~ 2026-12-03', '2026-11-27 09:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1005, NULL, 0, '2026-11-26 ~ 2026-12-02', '2026-11-26 09:10:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '发起公示', 'NOTICE', 1006, NULL, 0, '2026-11-27 ~ 2026-12-03', '2026-11-27 09:10:00'),
       ((SELECT `id` FROM `user` WHERE `username` = '2224012001'), '张敏睿', '提交异议', 'OBJECTION', 2001, NULL, 0, '评议分与班级公示的排名不一致，申请复核打分记录。', '2026-11-28 10:20:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '新增系', 'DEPARTMENT', 1, NULL, NULL, '计算机系', '2026-08-20 09:00:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '新增系', 'DEPARTMENT', 2, NULL, NULL, '软件系', '2026-08-20 09:05:00'),
       ((SELECT `id` FROM `user` WHERE `username` = 'admin01'), '刘管理员', '新增班级', 'CLASS', 3, NULL, NULL, '计算机24-3 → 计算机系', '2026-08-20 09:10:00');

-- 12. 自检（数字应与看板一致）
SELECT COUNT(*) AS user_rows, SUM(`role` = 0) AS student_rows FROM `user`;
SELECT COUNT(*) AS project_rows FROM `project`;
SELECT COUNT(*) AS project_option_rows FROM `project_option`;
SELECT `project_id`, `status`, COUNT(*) AS cnt
FROM `application`
GROUP BY `project_id`, `status`
ORDER BY `project_id`, `status`;
SELECT `project_id`, `department_id`, `quota_num`, `used_num`
FROM `quota`
ORDER BY `project_id`, `department_id`;
SELECT COUNT(*) AS final_level_rows FROM `application` WHERE `final_level` IS NOT NULL;
SELECT COUNT(*) AS notice_rows FROM `notice`;
SELECT COUNT(*) AS objection_rows FROM `objection`;
SELECT COUNT(*) AS operation_log_rows FROM `operation_log`;
SELECT COUNT(*) AS poverty_cert_rows FROM `poverty_cert`;
SELECT COUNT(*) AS holiday_rows FROM `holiday`;
