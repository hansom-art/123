package com.example.scholarship.common;

/**
 * 角色枚举：0 学生 / 2 辅导员 / 3 院系管理员（评议小组已于 2026-12-02 删除）。
 */
public final class Roles {

    public static final int STUDENT = 0;
    public static final int COUNSELOR = 2;
    public static final int ADMIN = 3;

    private Roles() {
    }

    public static String text(Integer role) {
        if (role == null) {
            return "";
        }
        return switch (role) {
            case STUDENT -> "学生";
            case COUNSELOR -> "辅导员";
            case ADMIN -> "院系管理员";
            default -> "未知角色";
        };
    }

    /**
     * 权限校验：角色不在允许集合内直接抛 403，未登录抛 401。
     * 权限属于业务规则，统一在 Service 层调用，不依赖前端的按钮禁用。
     */
    public static void check(Integer role, int... allowed) {
        if (role == null) {
            throw new BizException(401, "未登录，请先登录");
        }
        for (int r : allowed) {
            if (r == role) {
                return;
            }
        }
        throw new BizException(403, "无权执行该操作");
    }

}
