package com.dianli.dc.controller;

import com.dianli.dc.common.Result;
import com.dianli.dc.dto.LoginRequest;
import com.dianli.dc.service.AuthService;
import com.dianli.dc.service.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 登录鉴权接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;

    /**
     * 登录
     *
     * @param request 用户名 + 密码
     * @return data: {"token": "..."}
     */
    @PostMapping("/login")
    public Result<Map<String, String>> login(@Validated @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    /**
     * 登出（可选）：移除 token
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            tokenService.remove(authorization.substring(7));
        }
        return Result.success();
    }
}
