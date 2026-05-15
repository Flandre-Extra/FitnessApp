package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.entity.SportAction;
import com.example.fitnessapp_backend.service.SportActionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/action")
public class SportActionController {

    // 【关键修复1】加上@Autowired自动注入
    @Autowired
    private SportActionService sportActionService;

    /**
     * 1. 新增健身动作（管理员接口，演示用）
     */
    @PostMapping("/add")
    public Map<String, Object> addAction(@RequestParam String actionName,
                                         @RequestParam String actionDesc,
                                         @RequestParam(required = false, defaultValue = "") String actionImg) {
        Map<String, Object> result = new HashMap<>();

        SportAction action = new SportAction();
        action.setActionName(actionName);
        action.setActionDesc(actionDesc);
        action.setActionImg(actionImg);

        // 【关键修复2】方法名和Service对齐
        int success = sportActionService.addSportAction(action);
        if (success > 0) {
            result.put("code", 200);
            result.put("msg", "健身动作添加成功");
            result.put("data", action);
        } else {
            result.put("code", 400);
            result.put("msg", "添加失败，请检查必填参数是否完整");
        }
        return result;
    }

    /**
     * 2. 获取所有健身动作列表（公共接口，不需要登录就能看）
     */
    @GetMapping("/list")
    public Map<String, Object> getAllActions() {
        Map<String, Object> result = new HashMap<>();
        List<SportAction> actions = sportActionService.getAllActions();
        result.put("code", 200);
        result.put("msg", "获取成功");
        result.put("data", actions);
        return result;
    }

    /**
     * 3. 获取单条健身动作详情（公共接口，不需要登录就能看）
     */
    @GetMapping("/detail")
    public Map<String, Object> getActionDetail(@RequestParam Integer actionId) {
        Map<String, Object> result = new HashMap<>();
        if (actionId == null) {
            result.put("code", 400);
            result.put("msg", "动作ID不能为空");
            return result;
        }

        SportAction action = sportActionService.getActionDetail(actionId);
        if (action == null) {
            result.put("code", 404);
            result.put("msg", "该动作不存在");
            return result;
        }

        result.put("code", 200);
        result.put("msg", "获取成功");
        result.put("data", action);
        return result;
    }

    /**
     * 4. 更新健身动作（管理员接口，演示用）
     */
    @PostMapping("/update")
    public Map<String, Object> updateAction(@RequestParam Integer actionId,
                                            @RequestParam String actionName,
                                            @RequestParam String actionDesc,
                                            @RequestParam(required = false, defaultValue = "") String actionImg) {
        Map<String, Object> result = new HashMap<>();

        SportAction action = new SportAction();
        action.setActionId(actionId);
        action.setActionName(actionName);
        action.setActionDesc(actionDesc);
        action.setActionImg(actionImg);

        // 【关键修复3】方法名和Service对齐
        int success = sportActionService.updateSportAction(action);
        if (success > 0) {
            result.put("code", 200);
            result.put("msg", "健身动作更新成功");
        } else {
            result.put("code", 400);
            result.put("msg", "更新失败，请检查参数");
        }
        return result;
    }

    /**
     * 5. 删除健身动作（管理员接口，演示用）
     */
    @DeleteMapping("/delete")
    public Map<String, Object> deleteAction(@RequestParam Integer actionId) {
        Map<String, Object> result = new HashMap<>();
        if (actionId == null) {
            result.put("code", 400);
            result.put("msg", "动作ID不能为空");
            return result;
        }

        boolean success = sportActionService.deleteAction(actionId);
        if (success) {
            result.put("code", 200);
            result.put("msg", "删除成功");
        } else {
            result.put("code", 500);
            result.put("msg", "删除失败，服务器异常");
        }
        return result;
    }
}