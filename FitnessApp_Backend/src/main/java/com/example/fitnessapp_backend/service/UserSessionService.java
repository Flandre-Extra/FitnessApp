package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserSessionService {

    @Autowired
    private UserMapper userMapper;

    public void onLogin(Integer userId, String token) {
        if (userId == null || token == null || token.trim().isEmpty()) {
            return;
        }
        userMapper.updateCurrentToken(userId, token);
    }

    public boolean isCurrentToken(Integer userId, String token) {
        if (userId == null || token == null || token.trim().isEmpty()) {
            return false;
        }

        String activeToken = userMapper.selectCurrentTokenByUserId(userId);
        return token.equals(activeToken);
    }
}
