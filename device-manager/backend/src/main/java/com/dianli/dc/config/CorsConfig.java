package com.dianli.dc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域配置：token 经请求头传递、不使用 Cookie，故不开启 allowCredentials，
 * 直接放行全部来源（同源/域名/IP 直连/本地开发均可）
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 放行全部来源（allowCredentials 为 false 时允许 *）
        config.addAllowedOriginPattern("*");
        config.setAllowCredentials(false);
        // 允许的请求头，必须包含 Authorization
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        // 暴露响应头
        config.addExposedHeader("Authorization");
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
