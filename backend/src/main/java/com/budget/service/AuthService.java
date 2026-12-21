package com.budget.service;

import com.budget.dto.LoginResponse;
import com.budget.dto.UserInfo;
import com.budget.entity.SysUser;
import com.budget.mapper.DepartmentMapper;
import com.budget.util.HierarchyQueryHelper;
import com.budget.mapper.SysUserMapper;
import com.budget.security.JwtUtil;
import com.budget.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(String username, String password) {
        SysUser user = userMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
        );
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        if (user.getEnabled() != null && user.getEnabled() == 0) {
            throw new RuntimeException("账号已禁用");
        }
        List<String> roles = userMapper.selectRoleCodesByUserId(user.getId());
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), roles);
        UserInfo info = toUserInfo(user, roles);
        return new LoginResponse(token, info);
    }

    public UserInfo me() {
        LoginUser loginUser = (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        SysUser user = userMapper.selectById(loginUser.getUserId());
        if (user == null) throw new RuntimeException("用户不存在");
        List<String> roles = userMapper.selectRoleCodesByUserId(user.getId());
        return toUserInfo(user, roles);
    }

    private UserInfo toUserInfo(SysUser user, List<String> roles) {
        String deptName = user.getDepartmentId() != null
            ? HierarchyQueryHelper.departmentPathName(departmentMapper, user.getDepartmentId())
            : null;
        return new UserInfo(
            user.getId(),
            user.getUsername(),
            user.getRealName(),
            user.getDepartmentId(),
            deptName,
            roles
        );
    }
}
