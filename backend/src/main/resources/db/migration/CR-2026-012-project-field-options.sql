-- CR-2026-012：项目申请表单字段配置增加下拉选项（增量脚本，按实际库名执行）
ALTER TABLE `project_field`
    ADD COLUMN `options_json` TEXT NULL COMMENT 'select 下拉选项 JSON 数组，其它类型为空' AFTER `field_type`;
