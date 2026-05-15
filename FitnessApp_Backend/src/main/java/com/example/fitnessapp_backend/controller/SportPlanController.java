package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.entity.SportPlan;
import com.example.fitnessapp_backend.service.SportPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.sql.Time;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/plan")
public class SportPlanController {
    @Autowired
    private SportPlanService sportPlanService;

    // 【修复】使用 HH:mm 格式
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");

    /**
     * 获取我的运动计划列表
     */
    @GetMapping("/list")
    public Map<String, Object> getMySportPlans(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        List<SportPlan> plans = sportPlanService.getMySportPlans(userId);
        result.put("code", 200);
        result.put("data", plans);
        return result;
    }

    /**
     * 新增运动计划
     */
    @PostMapping("/add")
    public Map<String, Object> addSportPlan(HttpServletRequest request,
                                            @RequestParam String planName,
                                            @RequestParam String sportContent,
                                            @RequestParam String remindTime,
                                            @RequestParam String repeatCycle) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        try {
            // 【调试】打印接收到的时间
            System.out.println("【后端接收】remindTime 参数: " + remindTime);

            SportPlan plan = new SportPlan();
            plan.setUserId(userId);
            plan.setPlanName(planName);
            plan.setSportContent(sportContent);
            plan.setRepeatCycle(repeatCycle);
            plan.setIsFinish(0);
            plan.setCreateTime(new Date());

            // 【核心修复】将 HH:mm 字符串转为 java.sql.Time
            java.util.Date utilDate = timeFormat.parse(remindTime);
            long timeInMillis = utilDate.getTime();
            Time sqlTime = new Time(timeInMillis);
            plan.setRemindTime(sqlTime);

            System.out.println("【后端转换】转换后的 Time: " + sqlTime.toString());

            int success = sportPlanService.addSportPlan(plan);
            if (success > 0) {
                result.put("code", 200);
                result.put("msg", "保存成功");
                result.put("data", plan);
            } else {
                result.put("code", 500);
                result.put("msg", "保存失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "时间格式错误：" + e.getMessage());
        }
        return result;
    }

    /**
     * 编辑运动计划
     */
    @PostMapping("/update")
    public Map<String, Object> updateSportPlan(HttpServletRequest request,
                                               @RequestParam int planId,
                                               @RequestParam String planName,
                                               @RequestParam String sportContent,
                                               @RequestParam String remindTime,
                                               @RequestParam String repeatCycle) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        try {
            System.out.println("【后端接收】编辑 - remindTime 参数: " + remindTime);

            SportPlan plan = sportPlanService.getPlanById(planId);
            if (plan == null || !plan.getUserId().equals(userId)) {
                result.put("code", 403);
                result.put("msg", "无权编辑该计划");
                return result;
            }

            plan.setPlanName(planName);
            plan.setSportContent(sportContent);
            plan.setRepeatCycle(repeatCycle);

            // 【核心修复】
            java.util.Date utilDate = timeFormat.parse(remindTime);
            long timeInMillis = utilDate.getTime();
            Time sqlTime = new Time(timeInMillis);
            plan.setRemindTime(sqlTime);

            System.out.println("【后端转换】编辑后的 Time: " + sqlTime.toString());

            int success = sportPlanService.updateSportPlan(plan);
            if (success > 0) {
                result.put("code", 200);
                result.put("msg", "更新成功");
            } else {
                result.put("code", 500);
                result.put("msg", "更新失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "时间格式错误：" + e.getMessage());
        }
        return result;
    }

    /**
     * 标记运动计划完成/未完成
     */
    @PostMapping("/finish")
    public Map<String, Object> markPlanFinish(HttpServletRequest request,
                                              @RequestParam int planId,
                                              @RequestParam int isFinish) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        // 【权限检查】
        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            SportPlan plan = sportPlanService.getPlanById(planId);

            // 【关键权限检查】
            if (plan == null || !plan.getUserId().equals(userId)) {
                result.put("code", 403);
                result.put("msg", "无权操作该计划");
                return result;
            }

            int success = sportPlanService.updatePlanFinish(planId, isFinish);
            if (success > 0) {
                result.put("code", 200);
                result.put("msg", isFinish == 1 ? "已标记为完成" : "已取消完成标记");
            } else {
                result.put("code", 500);
                result.put("msg", "操作失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    /**
     * 删除运动计划
     */
    @PostMapping("/delete")
    public Map<String, Object> deleteSportPlan(HttpServletRequest request,
                                               @RequestParam int planId) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        // 【权限检查】
        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            SportPlan plan = sportPlanService.getPlanById(planId);

            // 【关键权限检查】
            if (plan == null || !plan.getUserId().equals(userId)) {
                result.put("code", 403);
                result.put("msg", "无权删除该计划");
                return result;
            }

            int success = sportPlanService.deleteSportPlan(planId);
            if (success > 0) {
                result.put("code", 200);
                result.put("msg", "删除成功");
            } else {
                result.put("code", 500);
                result.put("msg", "删除失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }
}