package com.example.fitnessapp_backend.interceptor;

import com.example.fitnessapp_backend.service.UserSessionService;
import com.example.fitnessapp_backend.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserSessionService userSessionService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 从请求头中获取Token
        String token = request.getHeader("Authorization");

        // 2. 校验Token是否存在
        if (token == null || token.trim().isEmpty()) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"未登录，请先登录\"}");
            return false;
        }

        // 3. 去掉Token前面的 "Bearer " 前缀（如果有的话）
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        // 4. 校验Token是否过期
        if (jwtUtil.isTokenExpired(token)) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"登录已过期，请重新登录\"}");
            return false;
        }

        // 5. 从Token中解析出用户ID，放到请求里，方便Controller获取
        Integer userId = jwtUtil.getUserIdFromToken(token);

        // 6. 单设备登录：只允许当前账号最新一次登录的token访问
        boolean isCurrentToken = userSessionService.isCurrentToken(userId, token);
        if (!isCurrentToken) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"账号已在其他设备登录，当前设备已下线\"}");
            return false;
        }

        request.setAttribute("userId", userId);

        // 7. 放行
        return true;
    }
}