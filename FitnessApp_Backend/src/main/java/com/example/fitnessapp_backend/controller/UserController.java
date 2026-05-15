package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.entity.User;
import com.example.fitnessapp_backend.service.EmailService;
import com.example.fitnessapp_backend.service.UserService;
import com.example.fitnessapp_backend.service.UserSessionService;
import com.example.fitnessapp_backend.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private UserSessionService userSessionService;

    @PostMapping("/send-code")
    public Map<String, Object> sendEmailCode(@RequestParam String email) {
        Map<String, Object> result = new HashMap<>();
        if (email == null || email.trim().isEmpty()) {
            result.put("code", 400);
            result.put("msg", "邮箱不能为空");
            return result;
        }

        boolean sendSuccess = emailService.sendEmailCode(email.trim());
        if (sendSuccess) {
            result.put("code", 200);
            result.put("msg", "验证码已发送到邮箱，有效期 5 分钟");
        } else {
            result.put("code", 500);
            result.put("msg", "验证码发送失败，请检查邮箱地址");
        }
        return result;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestParam String email,
                                        @RequestParam String password,
                                        @RequestParam String emailCode) {
        Map<String, Object> result = new HashMap<>();
        int code = userService.registerByEmail(email, password, emailCode);
        switch (code) {
            case 1:
                result.put("code", 200);
                result.put("msg", "注册成功");
                break;
            case 0:
                result.put("code", 400);
                result.put("msg", "该邮箱已被注册");
                break;
            case -1:
                result.put("code", 400);
                result.put("msg", "邮箱格式错误");
                break;
            case -2:
                result.put("code", 400);
                result.put("msg", "验证码错误或已过期");
                break;
            case -3:
                result.put("code", 400);
                result.put("msg", "参数不能为空");
                break;
            default:
                result.put("code", 500);
                result.put("msg", "注册失败，服务器异常");
        }
        return result;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestParam String email,
                                     @RequestParam String password) {
        Map<String, Object> result = new HashMap<>();
        int code = userService.loginByEmail(email, password);
        switch (code) {
            case 1:
                User user = userService.getUserByEmail(email);
                String token = jwtUtil.generateToken(user.getUserId(), user.getUsername());
                userSessionService.onLogin(user.getUserId(), token);
                result.put("code", 200);
                result.put("msg", "登录成功");
                result.put("data", token);
                break;
            case 0:
                result.put("code", 400);
                result.put("msg", "密码错误");
                break;
            case -1:
                result.put("code", 400);
                result.put("msg", "账号不存在");
                break;
            default:
                result.put("code", 500);
                result.put("msg", "登录失败，服务器异常");
        }
        return result;
    }

    @GetMapping("/info")
    public Map<String, Object> getUserInfo(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        User user = userService.getUserById(userId);
        if (user == null) {
            result.put("code", 404);
            result.put("msg", "用户不存在");
            return result;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getUserId());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        data.put("createTime", user.getCreateTime());

        result.put("code", 200);
        result.put("data", data);
        return result;
    }

    @PostMapping("/update-username")
    public Map<String, Object> updateUsername(HttpServletRequest request,
                                              @RequestParam String newUsername) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        if (newUsername == null || newUsername.trim().isEmpty()) {
            result.put("code", 400);
            result.put("msg", "用户名不能为空");
            return result;
        }

        int success = userService.updateUsername(userId, newUsername.trim());
        if (success > 0) {
            result.put("code", 200);
            result.put("msg", "用户名修改成功");
        } else {
            result.put("code", 500);
            result.put("msg", "用户名修改失败");
        }
        return result;
    }

    @PostMapping("/update-email")
    public Map<String, Object> updateEmail(HttpServletRequest request,
                                           @RequestParam String newEmail,
                                           @RequestParam String emailCode) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        int code = userService.updateEmail(userId, newEmail, emailCode);
        switch (code) {
            case 1:
                result.put("code", 200);
                result.put("msg", "邮箱修改成功");
                break;
            case 0:
                result.put("code", 400);
                result.put("msg", "该邮箱已被其他用户使用");
                break;
            case -1:
                result.put("code", 400);
                result.put("msg", "邮箱格式错误");
                break;
            case -2:
                result.put("code", 400);
                result.put("msg", "验证码错误或已过期");
                break;
            case -3:
                result.put("code", 400);
                result.put("msg", "参数不能为空");
                break;
            default:
                result.put("code", 500);
                result.put("msg", "邮箱修改失败");
        }
        return result;
    }

    @PostMapping("/update-password")
    public Map<String, Object> updatePassword(HttpServletRequest request,
                                              @RequestParam String oldPassword,
                                              @RequestParam String newPassword) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        int code = userService.changePassword(userId, oldPassword, newPassword);
        switch (code) {
            case 1:
                result.put("code", 200);
                result.put("msg", "密码修改成功");
                break;
            case 0:
                result.put("code", 400);
                result.put("msg", "原密码错误");
                break;
            case -1:
                result.put("code", 404);
                result.put("msg", "用户不存在");
                break;
            case -3:
                result.put("code", 400);
                result.put("msg", "参数不能为空");
                break;
            case -4:
                result.put("code", 400);
                result.put("msg", "新密码至少需要 6 位");
                break;
            case -5:
                result.put("code", 400);
                result.put("msg", "新密码不能与原密码相同");
                break;
            default:
                result.put("code", 500);
                result.put("msg", "密码修改失败");
        }
        return result;
    }
}
