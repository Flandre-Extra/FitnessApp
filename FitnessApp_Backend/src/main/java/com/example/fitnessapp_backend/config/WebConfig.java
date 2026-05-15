package com.example.fitnessapp_backend.config;

import com.example.fitnessapp_backend.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/api/user/login",
                        "/api/user/register",
                        "/api/user/send-code",
                        "/api/action/list",
                        "/api/action/detail",
                        "/exercise_gifs/**",
                        "/**.gif",
                        "/**.jpg",
                        "/**.png",
                        "/**.jpeg",
                        "/**.webp",
                        "/admin/**",
                        "/api/admin/**"
                );
    }
}
