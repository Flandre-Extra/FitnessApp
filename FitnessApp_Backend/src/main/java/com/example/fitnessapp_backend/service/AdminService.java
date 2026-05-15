package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.SportAction;
import com.example.fitnessapp_backend.entity.SportPlan;
import com.example.fitnessapp_backend.entity.SportRecord;
import com.example.fitnessapp_backend.entity.StepRecord;
import com.example.fitnessapp_backend.entity.User;
import com.example.fitnessapp_backend.mapper.SportActionMapper;
import com.example.fitnessapp_backend.mapper.SportPlanMapper;
import com.example.fitnessapp_backend.mapper.SportRecordMapper;
import com.example.fitnessapp_backend.mapper.StepRecordMapper;
import com.example.fitnessapp_backend.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    @Value("${fitness.admin.username:admin}")
    private String adminUsername;

    @Value("${fitness.admin.password:admin123456}")
    private String adminPassword;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SportRecordMapper sportRecordMapper;

    @Autowired
    private StepRecordMapper stepRecordMapper;

    @Autowired
    private SportPlanMapper sportPlanMapper;

    @Autowired
    private SportActionMapper sportActionMapper;

    public boolean authenticate(String username, String password) {
        return adminUsername.equals(username) && adminPassword.equals(password);
    }

    public Map<String, Object> getOverview() {
        List<User> users = userMapper.selectAllUsers();
        List<SportRecord> sportRecords = sportRecordMapper.selectAllRecords();
        List<StepRecord> stepRecords = stepRecordMapper.selectAllRecords();
        List<SportPlan> sportPlans = sportPlanMapper.selectAllPlans();
        List<SportAction> sportActions = sportActionMapper.selectAllActions();

        int finishedPlanCount = 0;
        long totalStepCount = 0L;
        long totalSportCalories = 0L;
        long totalStepCalories = 0L;

        for (SportPlan plan : sportPlans) {
            if (plan.getIsFinish() != null && plan.getIsFinish() == 1) {
                finishedPlanCount++;
            }
        }

        for (SportRecord record : sportRecords) {
            if (record.getCalorie() != null) {
                totalSportCalories += record.getCalorie();
            }
        }

        for (StepRecord record : stepRecords) {
            if (record.getStepCount() != null) {
                totalStepCount += record.getStepCount();
            }
            if (record.getCalorie() != null) {
                totalStepCalories += record.getCalorie();
            }
        }

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("userCount", users.size());
        overview.put("sportRecordCount", sportRecords.size());
        overview.put("stepRecordCount", stepRecords.size());
        overview.put("planCount", sportPlans.size());
        overview.put("actionCount", sportActions.size());
        overview.put("finishedPlanCount", finishedPlanCount);
        overview.put("totalStepCount", totalStepCount);
        overview.put("totalSportCalories", totalSportCalories);
        overview.put("totalStepCalories", totalStepCalories);
        return overview;
    }

    public List<Map<String, Object>> getAllUsers() {
        List<User> users = userMapper.selectAllUsers();
        List<Map<String, Object>> safeUsers = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("userId", user.getUserId());
            item.put("username", user.getUsername());
            item.put("email", user.getEmail());
            item.put("createTime", user.getCreateTime());
            safeUsers.add(item);
        }
        return safeUsers;
    }

    public List<SportRecord> getAllSportRecords() {
        return sportRecordMapper.selectAllRecords();
    }

    public List<StepRecord> getAllStepRecords() {
        return stepRecordMapper.selectAllRecords();
    }

    public List<SportPlan> getAllSportPlans() {
        return sportPlanMapper.selectAllPlans();
    }

    public List<SportAction> getAllSportActions() {
        return sportActionMapper.selectAllActions();
    }

    public int deleteSportRecord(Integer recordId) {
        if (recordId == null) {
            return 0;
        }
        return sportRecordMapper.deleteSportRecord(recordId);
    }

    public int deleteStepRecord(Integer stepId) {
        if (stepId == null) {
            return 0;
        }
        return stepRecordMapper.deleteRecordById(stepId);
    }

    public int deleteSportPlan(Integer planId) {
        if (planId == null) {
            return 0;
        }
        return sportPlanMapper.deleteSportPlan(planId);
    }

    public int deleteSportAction(Integer actionId) {
        if (actionId == null) {
            return 0;
        }
        return sportActionMapper.deleteActionById(actionId);
    }
}
