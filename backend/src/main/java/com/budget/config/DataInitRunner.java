package com.budget.config;

import com.budget.entity.SysUser;
import com.budget.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 仅在非生产环境运行，避免生产环境每次启动将默认账号密码重置为固定值。
 */
@Slf4j
@Component
@Profile("!prod")
@RequiredArgsConstructor
public class DataInitRunner implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        for (String[] u : new String[][] { {"admin", "admin123"}, {"finance", "finance123"}, {"dept_sales", "dept123"} }) {
            SysUser user = userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, u[0])
            );
            if (user != null && !passwordEncoder.matches(u[1], user.getPassword())) {
                user.setPassword(passwordEncoder.encode(u[1]));
                userMapper.updateById(user);
                log.info("已重置用户 {} 密码", u[0]);
            }
        }
    }
}
