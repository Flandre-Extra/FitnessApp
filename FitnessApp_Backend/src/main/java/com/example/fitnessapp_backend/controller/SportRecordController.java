package com.example.fitnessapp_backend.controller;

import com.example.fitnessapp_backend.entity.SportRecord;
import com.example.fitnessapp_backend.service.SportRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/sport", "/api/record"})
public class SportRecordController {

    @Autowired
    private SportRecordService sportRecordService;

    @GetMapping("/list")
    public Map<String, Object> getMySportRecords(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            List<SportRecord> records = sportRecordService.getMySportRecords(userId);
            result.put("code", 200);
            result.put("data", records);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "加载失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping("/add")
    public Map<String, Object> addSportRecord(HttpServletRequest request,
                                              @RequestParam String sportType,
                                              @RequestParam int duration,
                                              @RequestParam int calorie,
                                              @RequestParam String sportDate,
                                              @RequestParam(required = false, defaultValue = "") String remark) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            SportRecord record = new SportRecord();
            record.setUserId(userId);
            record.setSportType(sportType);
            record.setDuration(duration);
            record.setCalorie(calorie);
            record.setSportDate(parseDate(sportDate));
            record.setRemark(remark);
            record.setCreateTime(new Date());

            int success = sportRecordService.addSportRecord(record);
            result.put("code", success > 0 ? 200 : 500);
            result.put("msg", success > 0 ? "添加成功" : "添加失败");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping("/update")
    public Map<String, Object> updateSportRecord(HttpServletRequest request,
                                                 @RequestParam int recordId,
                                                 @RequestParam String sportType,
                                                 @RequestParam int duration,
                                                 @RequestParam int calorie,
                                                 @RequestParam String sportDate,
                                                 @RequestParam(required = false, defaultValue = "") String remark) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            SportRecord record = sportRecordService.getRecordById(recordId);
            if (record == null || !userId.equals(record.getUserId())) {
                result.put("code", 403);
                result.put("msg", "无权修改该记录");
                return result;
            }

            record.setSportType(sportType);
            record.setDuration(duration);
            record.setCalorie(calorie);
            record.setSportDate(parseDate(sportDate));
            record.setRemark(remark);

            int success = sportRecordService.updateSportRecord(record);
            result.put("code", success > 0 ? 200 : 500);
            result.put("msg", success > 0 ? "更新成功" : "更新失败");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "操作失败：" + e.getMessage());
        }
        return result;
    }

    @PostMapping("/delete")
    public Map<String, Object> deleteSportRecord(HttpServletRequest request,
                                                 @RequestParam int recordId) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId == null) {
            result.put("code", 401);
            result.put("msg", "未授权访问");
            return result;
        }

        try {
            SportRecord record = sportRecordService.getRecordById(recordId);
            if (record == null || !userId.equals(record.getUserId())) {
                result.put("code", 403);
                result.put("msg", "无权删除该记录");
                return result;
            }

            int success = sportRecordService.deleteSportRecord(recordId);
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
