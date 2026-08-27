package com.aichef.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

@Component
public class ServiceTokenInterceptor implements HandlerInterceptor {
    private final String expectedToken;
    public ServiceTokenInterceptor(@Value("${chef.integration.service-token:}") String expectedToken) { this.expectedToken = expectedToken; }
    @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!StringUtils.hasText(expectedToken)) return true;
        if (expectedToken.equals(request.getHeader("X-Service-Token")) && StringUtils.hasText(request.getHeader("X-Cloud-User-Id"))) return true;
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"message\":\"AI服务身份校验失败\"}");
        return false;
    }
}
