package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.dto.WorkoutRecommendRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiWorkoutRecommendService {

    private static final String SYSTEM_PROMPT =
            "你是一位熟悉运动科学与大众健身的教练。请根据用户提供的身体数据、运动目标、每周/每天可用时间、偏好时段与健康状况，"
                    + "给出一份「可执行的」运动方案建议。\n"
                    + "写作要求：\n"
                    + "1) 先用 2～4 句话概括整体思路；\n"
                    + "2) 用分级小标题（如「每周安排」「单次结构」「强度与进阶」「热身与放松」「饮食与睡眠提示」）组织内容；\n"
                    + "3) 专业表述需配通俗解释（括号简短说明即可），避免堆砌英文缩写，必要时可写中文全称；\n"
                    + "4) 若用户填写了伤病或禁忌，必须在方案中体现规避动作与替代训练；若信息不足，先列出合理假设再给建议；\n"
                    + "5) 结尾必须包含固定免责声明：「本建议仅供参考，不能替代医生或康复治疗师面诊；如有不适请停止运动并就医。」\n"
                    + "6) 全文使用简体中文。";

    @Value("${fitness.ai.enabled:false}")
    private boolean aiEnabled;

    @Value("${fitness.ai.api-key:}")
    private String apiKey;

    @Value("${fitness.ai.base-url:https://api.openai.com}")
    private String baseUrl;

    @Value("${fitness.ai.chat-path:/v1/chat/completions}")
    private String chatPath;

    @Value("${fitness.ai.model:gpt-4o-mini}")
    private String model;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    public String recommend(WorkoutRecommendRequest req) {
        if (!aiEnabled) {
            throw new IllegalStateException("AI 功能未开启（fitness.ai.enabled=false）");
        }
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("未配置大模型 API Key（fitness.ai.api-key）");
        }

        String userContent = buildUserPrompt(req);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("model", model);
        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
        Map<String, String> sys = new HashMap<String, String>();
        sys.put("role", "system");
        sys.put("content", SYSTEM_PROMPT);
        messages.add(sys);
        Map<String, String> user = new HashMap<String, String>();
        user.put("role", "user");
        user.put("content", userContent);
        messages.add(user);
        body.put("messages", messages);
        body.put("temperature", 0.6);

        String url = trimTrailingSlash(baseUrl) + normalizePath(chatPath);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey.trim());

        HttpEntity<Map<String, Object>> entity = new HttpEntity<Map<String, Object>>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new IllegalStateException("大模型接口返回异常 HTTP 状态");
            }
            return parseChatContent(response.getBody());
        } catch (RestClientException e) {
            throw new IllegalStateException("调用大模型失败：" + e.getMessage(), e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException) {
                throw (IllegalStateException) e;
            }
            throw new IllegalStateException("解析大模型响应失败：" + e.getMessage(), e);
        }
    }

    private static String buildUserPrompt(WorkoutRecommendRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append("请根据以下信息为我推荐运动方案：\n");
        sb.append("- 身高：").append(req.getHeightCm() != null ? req.getHeightCm() + " cm" : "未填").append('\n');
        sb.append("- 体重：").append(req.getWeightKg() != null ? req.getWeightKg() + " kg" : "未填").append('\n');
        sb.append("- 运动目标：").append(trimToEmpty(req.getGoal())).append('\n');
        sb.append("- 平均每天可运动时间（分钟）：")
                .append(req.getDailyFreeMinutes() != null ? String.valueOf(req.getDailyFreeMinutes()) : "未填")
                .append('\n');
        sb.append("- 每周计划运动次数：")
                .append(req.getWeeklySessions() != null ? String.valueOf(req.getWeeklySessions()) : "未填")
                .append('\n');
        sb.append("- 更希望运动的时段：").append(trimToEmpty(req.getPreferredTimeSlots())).append('\n');
        sb.append("- 伤病/禁忌/医嘱：").append(trimToEmpty(req.getHealthConstraints())).append('\n');
        sb.append("- 其他说明：").append(trimToEmpty(req.getExtraNotes()));
        return sb.toString();
    }

    private static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private String parseChatContent(String json) throws java.io.IOException {
        JsonNode root = objectMapper.readTree(json);
        if (root.has("error")) {
            JsonNode err = root.get("error");
            String msg = err.has("message") ? err.get("message").asText() : err.toString();
            throw new IllegalStateException("大模型返回错误：" + msg);
        }
        JsonNode choices = root.get("choices");
        if (choices == null || !choices.isArray() || choices.size() == 0) {
            throw new IllegalStateException("大模型响应缺少 choices");
        }
        JsonNode message = choices.get(0).get("message");
        if (message == null || !message.has("content")) {
            throw new IllegalStateException("大模型响应缺少 message.content");
        }
        return message.get("content").asText();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        String u = url.trim();
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        return u;
    }

    private static String normalizePath(String path) {
        if (path == null || path.trim().isEmpty()) {
            return "/v1/chat/completions";
        }
        String p = path.trim();
        return p.startsWith("/") ? p : "/" + p;
    }
}
