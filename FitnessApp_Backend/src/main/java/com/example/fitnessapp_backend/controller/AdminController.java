package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final String ADMIN_LOGIN_KEY = "fitness_admin_logged_in";
    private static final String ADMIN_USERNAME_KEY = "fitness_admin_username";

    @Autowired
    private AdminService adminService;

    @PostMapping("/login")
    public Map<String, Object> login(@RequestParam String username,
                                     @RequestParam String password,
                                     HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            result.put("code", 400);
            result.put("msg", "管理员账号和密码不能为空");
            return result;
        }

        if (!adminService.authenticate(username.trim(), password.trim())) {
            result.put("code", 400);
            result.put("msg", "管理员账号或密码错误");
            return result;
        }

        session.setAttribute(ADMIN_LOGIN_KEY, true);
        session.setAttribute(ADMIN_USERNAME_KEY, username.trim());

        Map<String, Object> data = new HashMap<>();
        data.put("username", username.trim());
        result.put("code", 200);
        result.put("msg", "管理员登录成功");
        result.put("data", data);
        return result;
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        session.invalidate();
        result.put("code", 200);
        result.put("msg", "已退出管理员后台");
        return result;
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }

        Map<String, Object> result = new HashMap<>();
        Map<String, Object> data = new HashMap<>();
        data.put("username", String.valueOf(session.getAttribute(ADMIN_USERNAME_KEY)));
        result.put("code", 200);
        result.put("data", data);
        return result;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getOverview());
    }

    @GetMapping("/users")
    public Map<String, Object> users(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getAllUsers());
    }

    @GetMapping("/sport-records")
    public Map<String, Object> sportRecords(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getAllSportRecords());
    }

    @GetMapping("/step-records")
    public Map<String, Object> stepRecords(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getAllStepRecords());
    }

    @GetMapping("/plans")
    public Map<String, Object> plans(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getAllSportPlans());
    }

    @GetMapping("/actions")
    public Map<String, Object> actions(HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return ok(adminService.getAllSportActions());
    }

    @PostMapping("/sport-records/delete")
    public Map<String, Object> deleteSportRecord(@RequestParam Integer recordId,
                                                 HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return deleteResult(adminService.deleteSportRecord(recordId), "运动记录删除成功", "运动记录删除失败");
    }

    @PostMapping("/step-records/delete")
    public Map<String, Object> deleteStepRecord(@RequestParam Integer stepId,
                                                HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return deleteResult(adminService.deleteStepRecord(stepId), "步数记录删除成功", "步数记录删除失败");
    }

    @PostMapping("/plans/delete")
    public Map<String, Object> deleteSportPlan(@RequestParam Integer planId,
                                               HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return deleteResult(adminService.deleteSportPlan(planId), "运动计划删除成功", "运动计划删除失败");
    }

    @PostMapping("/actions/delete")
    public Map<String, Object> deleteSportAction(@RequestParam Integer actionId,
                                                 HttpSession session) {
        if (!isAdminLoggedIn(session)) {
            return unauthorized();
        }
        return deleteResult(adminService.deleteSportAction(actionId), "健身动作删除成功", "健身动作删除失败");
    }

    private boolean isAdminLoggedIn(HttpSession session) {
        Object loggedIn = session.getAttribute(ADMIN_LOGIN_KEY);
        return loggedIn instanceof Boolean && (Boolean) loggedIn;
    }

    private Map<String, Object> unauthorized() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 401);
        result.put("msg", "请先登录管理员后台");
        return result;
    }

    private Map<String, Object> ok(Object data) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> deleteResult(int affectedRows, String successMsg, String failMsg) {
        Map<String, Object> result = new HashMap<>();
        if (affectedRows > 0) {
            result.put("code", 200);
            result.put("msg", successMsg);
        } else {
            result.put("code", 500);
            result.put("msg", failMsg);
        }
        return result;
    }
}
