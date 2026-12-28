package com.example.scholarship.common;

/**
 * 枚举中文展示：后端统一给出 statusText，前端不重复维护一份字典。
 */
public final class Dicts {

    private Dicts() {
    }

    /** 项目状态：0未开始 1申请中 2审核中 3公示中 4已结束 */
    public static String projectStatus(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "未开始";
            case 1 -> "申请中";
            case 2 -> "审核中";
            case 3 -> "公示中";
            case 4 -> "已结束";
            default -> "未知";
        };
    }

    /** 申请状态：0已提交 2待审核 3公示中 4已通过 5已驳回（1 评议中已随评议模块删除） */
    public static String applicationStatus(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "已提交";
            case 2 -> "待审核";
            case 3 -> "公示中";
            case 4 -> "已通过";
            case 5 -> "已驳回";
            default -> "未知";
        };
    }

    /** 机器预审：0未审 1通过 2预警 3不通过 */
    public static String autoReviewStatus(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "未预审";
            case 1 -> "通过";
            case 2 -> "预警";
            case 3 -> "不通过";
            default -> "未知";
        };
    }

    /** 公示状态：0公示中 1已结束 */
    public static String noticeStatus(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "公示中";
            case 1 -> "已结束";
            default -> "未知";
        };
    }

    /** 申诉状态：0待处理 1维持原判 2改判 */
    public static String objectionStatus(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "维持原判";
            case 2 -> "改判";
            default -> "未知";
        };
    }

    /** 贫困等级：0未认定 1=A 2=B 3=C */
    public static String difficulty(Integer level) {
        if (level == null) {
            return "";
        }
        return switch (level) {
            case 0 -> "未认定";
            case 1 -> "A";
            case 2 -> "B";
            case 3 -> "C";
            default -> "未知";
        };
    }

    /** 排名权重：A→1、B→2、C→3，未认定排最后（99） */
    public static int difficultyRank(Integer level) {
        if (level == null || level < 1 || level > 3) {
            return 99;
        }
        return level;
    }
}
