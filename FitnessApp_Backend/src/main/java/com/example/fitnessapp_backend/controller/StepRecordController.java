package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.entity.StepRecord;
import com.example.fitnessapp_backend.service.StepRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/step")
public class StepRecordController {

    @Autowired
    private StepRecordService stepRecordService;

    @GetMapping("/list")
    public Map<String, Object> getMyStepRecords(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            List<StepRecord> records = stepRecordService.getMyStepRecords(userId);
            result.put("code", 200);
            result.put("data", records);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "加载失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping({"/add", "/add-or-update"})
    public Map<String, Object> addOrUpdateStepRecord(HttpServletRequest request,
                                                     @RequestParam int stepCount,
                                                     @RequestParam int calorie,
                                                     @RequestParam String recordDate) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            StepRecord record = new StepRecord();
            record.setUserId(userId);
            record.setStepCount(stepCount);
            record.setCalorie(calorie);
            record.setRecordDate(parseDate(recordDate));

            int success = stepRecordService.addStepRecord(record);
            result.put("code", success > 0 ? 200 : 500);
            result.put("msg", success > 0 ? "保存成功" : "保存失败");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping("/update")
    public Map<String, Object> updateStepRecord(HttpServletRequest request,
                                                @RequestParam int recordId,
                                                @RequestParam int stepCount,
                                                @RequestParam int calorie,
                                                @RequestParam String recordDate) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            StepRecord record = stepRecordService.getRecordById(recordId);
            if (record == null || !userId.equals(record.getUserId())) {
                result.put("code", 403);
                result.put("msg", "无权修改该记录");
                return result;
            }

            record.setStepCount(stepCount);
            record.setCalorie(calorie);
            record.setRecordDate(parseDate(recordDate));

            int success = stepRecordService.updateStepRecord(record);
            result.put("code", success > 0 ? 200 : 500);
            result.put("msg", success > 0 ? "更新成功" : "更新失败");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping("/delete")
    public Map<String, Object> deleteStepRecord(HttpServletRequest request,
                                                @RequestParam int recordId) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            StepRecord record = stepRecordService.getRecordById(recordId);
            if (record == null || !userId.equals(record.getUserId())) {
                result.put("code", 403);
                result.put("msg", "无权删除该记录");
                return result;
            }

            int success = stepRecordService.deleteStepRecord(recordId);
            result.put("code", success > 0 ? 200 : 500);
            result.put("msg", success > 0 ? "删除成功" : "删除失败");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    private Date parseDate(String dateStr) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setLenient(false);
        return sdf.parse(dateStr);
    }
}
