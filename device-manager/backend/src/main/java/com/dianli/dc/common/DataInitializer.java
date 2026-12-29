package com.dianli.dc.common;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dianli.dc.entity.SysUser;
import com.dianli.dc.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 启动初始化：若 sys_user 表为空，创建默认管理员 admin/admin（密码 BCrypt 加密存储）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper sysUserMapper;

    @Override
    public void run(String... args) {
        Long count = sysUserMapper.selectCount(new QueryWrapper<>());
        if (count == null || count == 0) {
            SysUser admin = new SysUser();
            admin.setUsername("admin");
            admin.setPassword(new BCryptPasswordEncoder().encode("admin"));
            admin.setCreateTime(LocalDateTime.now());
            sysUserMapper.insert(admin);
            log.info("已创建默认管理员账号：admin / admin（请尽快修改密码）");
        }
    }
}
