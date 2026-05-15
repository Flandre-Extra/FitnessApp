package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.SportPlan;
import com.example.fitnessapp_backend.mapper.SportPlanMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class SportPlanService {
    @Autowired
    private SportPlanMapper sportPlanMapper;

    /**
     * 查询用户的所有运动计划
     */
    public List<SportPlan> getMySportPlans(Integer userId) {
        return sportPlanMapper.selectByUserId(userId);
    }

    /**
     * 根据ID查询单条计划
     */
    public SportPlan getPlanById(Integer planId) {
        return sportPlanMapper.selectById(planId);
    }

    /**
     * 新增运动计划
     */
    public int addSportPlan(SportPlan plan) {
        return sportPlanMapper.insertSportPlan(plan);
    }

    /**
     * 更新运动计划
     */
    public int updateSportPlan(SportPlan plan) {
        return sportPlanMapper.updateSportPlan(plan);
    }

    /**
     * 更新计划完成状态
     */
    public int updatePlanFinish(Integer planId, Integer isFinish) {
        return sportPlanMapper.updatePlanFinish(planId, isFinish);
    }

    /**
     * 删除运动计划
     */
    public int deleteSportPlan(Integer planId) {
        return sportPlanMapper.deleteSportPlan(planId);
    }
}