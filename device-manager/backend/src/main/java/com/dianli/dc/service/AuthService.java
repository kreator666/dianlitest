package com.dianli.dc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dianli.dc.common.BizException;
import com.dianli.dc.dto.LoginRequest;
import com.dianli.dc.entity.SysUser;
import com.dianli.dc.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 登录鉴权服务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final TokenService tokenService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 登录校验，通过则签发 token
     *
     * @param request 登录请求
     * @return data 内容：{"token": "..."}
     */
    public Map<String, String> login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(
                new QueryWrapper<SysUser>().eq("username", request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw BizException.of(400, "用户名或密码错误");
        }
        Map<String, String> data = new HashMap<>();
        data.put("token", tokenService.createToken());
        return data;
    }
}
