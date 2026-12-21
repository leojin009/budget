package com.budget.util;

import com.budget.entity.SysUser;
import com.budget.mapper.SysUserMapper;
import com.budget.security.LoginUser;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtil {

    public static LoginUser getLoginUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser) {
            return (LoginUser) auth.getPrincipal();
        }
        return null;
    }

    public static Long getCurrentUserId() {
        LoginUser u = getLoginUser();
        return u != null ? u.getUserId() : null;
    }

    public static boolean hasRole(String role) {
        LoginUser u = getLoginUser();
        if (u == null) return false;
        return u.getAuthorities().stream()
            .anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    public static boolean isDeptUser() {
        return hasRole("DEPT_USER");
    }

    public static Long getCurrentUserDepartmentId(SysUserMapper userMapper) {
        Long uid = getCurrentUserId();
        if (uid == null) return null;
        SysUser user = userMapper.selectById(uid);
        return user != null ? user.getDepartmentId() : null;
    }

    /**
     * 仅部门填报人限制为本部门；管理员、财务不限制，返回 null 表示可看全部部门。
     */
    public static Long getDepartmentFilterForDataScope(SysUserMapper userMapper) {
        if (!isDeptUser()) return null;
        return getCurrentUserDepartmentId(userMapper);
    }
}
