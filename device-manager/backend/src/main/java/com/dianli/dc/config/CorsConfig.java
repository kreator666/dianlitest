package com.dianli.dc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域配置：允许前端开发服务器访问
 * （前端实际运行在 5200 端口，5173 备用；127.0.0.1 与 localhost 视为不同源，都放行）
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 允许的前端来源
        config.addAllowedOrigin("http://localhost:5173");
        config.addAllowedOrigin("http://localhost:5200");
        config.addAllowedOrigin("http://127.0.0.1:5200");
        // 允许携带凭证（如 Cookie）
        config.setAllowCredentials(true);
        // 允许的请求头，必须包含 Authorization
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        // 明确暴露 Authorization 头
        config.addExposedHeader("Authorization");
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
