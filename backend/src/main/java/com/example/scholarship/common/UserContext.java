package com.example.scholarship.common;

/**
 * 当前登录用户上下文（ThreadLocal，由 JwtInterceptor 写入、afterCompletion 清理）。
 * role 来自 token 声明，避免每个接口再查一次库；需要班级等库内字段时由 Service 按 id 查 user 表。
 */
public final class UserContext {

    /** 当前登录用户（不含密码） */
    public record LoginUser(Long id, String username, String realName, Integer role) {
    }

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.id();
    }

    public static Integer getRole() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.role();
    }

    /** 取当前用户，未登录直接抛 401（拦截器已兜底，这里防御 Controller 直接调用 Service 的情况） */
    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null || user.id() == null) {
            throw new BizException(401, "未登录，请先登录");
        }
        return user;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
