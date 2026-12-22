package com.secondhand.common;

import jakarta.servlet.http.HttpSession;

/**
 * 登录用户 id 存在 HttpSession 里，key 为 loginUserId。
 */
public final class CurrentUser {
    public static final String SESSION_KEY = "loginUserId";

    private CurrentUser() {
    }

    public static Integer require(HttpSession session) {
        Object value = session.getAttribute(SESSION_KEY);
        if (value == null) {
            throw new BusinessException(401, "请先登录");
        }
        return (Integer) value;
    }
}
