package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.dto.WorkoutRecommendRequest;
import com.example.fitnessapp_backend.service.AiWorkoutRecommendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiWorkoutController {

    @Autowired
    private AiWorkoutRecommendService aiWorkoutRecommendService;

    /**
     * 智能运动方案推荐（需登录 JWT；密钥仅在后端调用大模型）。
     */
    @PostMapping("/workout-recommend")
    public Map<String, Object> workoutRecommend(@RequestBody WorkoutRecommendRequest request,
                                                 HttpServletRequest httpRequest) {
        Map<String, Object> result = new HashMap<String, Object>();
        Integer userId = (Integer) httpRequest.getAttribute("userId");
        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        if (request == null) {
            result.put("code", 400);
            result.put("msg", "请求体不能为空");
            return result;
        }
        if (request.getHeightCm() == null || request.getHeightCm() <= 0) {
            result.put("code", 400);
            result.put("msg", "请填写有效身高（cm）");
            return result;
        }
        if (request.getWeightKg() == null || request.getWeightKg() <= 0) {
            result.put("code", 400);
            result.put("msg", "请填写有效体重（kg）");
            return result;
        }
        if (!StringUtils.hasText(request.getGoal())) {
            result.put("code", 400);
            result.put("msg", "请填写运动目标");
            return result;
        }

        try {
            String text = aiWorkoutRecommendService.recommend(request);
            result.put("code", 200);
            result.put("msg", "生成成功");
            result.put("data", text);
        } catch (IllegalStateException e) {
            String msg = e.getMessage() != null ? e.getMessage() : "生成失败";
            if (msg.contains("未配置") || msg.contains("未开启")) {
                result.put("code", 503);
            } else {
                result.put("code", 500);
            }
            result.put("msg", msg);
        }
        return result;
    }
}
