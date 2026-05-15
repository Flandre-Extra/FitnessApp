package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.StepRecord;
import com.example.fitnessapp_backend.mapper.StepRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StepRecordService {

    @Autowired
    private StepRecordMapper stepRecordMapper;

    /**
     * 添加或更新步数记录
     * 核心逻辑：如果当天已有记录，就更新；如果没有，就新增
     */
    public int addStepRecord(StepRecord stepRecord) {
        if (stepRecord.getUserId() == null || stepRecord.getRecordDate() == null) {
            return 0;
        }

        // 1. 先查询当天是否已有记录
        StepRecord existRecord = stepRecordMapper.selectRecordByUserAndDate(
                stepRecord.getUserId(),
                stepRecord.getRecordDate()
        );

        if (existRecord != null) {
            // 2. 如果已有记录，更新步数和卡路里
            existRecord.setStepCount(stepRecord.getStepCount());
            existRecord.setCalorie(stepRecord.getCalorie());
            return stepRecordMapper.updateStepRecord(existRecord);
        } else {
            // 3. 如果没有记录，新增
            return stepRecordMapper.insertStepRecord(stepRecord);
        }
    }

    /**
     * 获取用户的所有步数记录
     */
    public List<StepRecord> getMyStepRecords(Integer userId) {
        if (userId == null) {
            return null;
        }
        return stepRecordMapper.selectRecordsByUserId(userId);
    }

    /**
     * 根据记录ID获取单条记录
     */
    public StepRecord getRecordById(Integer stepId) {
        if (stepId == null) {
            return null;
        }
        return stepRecordMapper.selectRecordById(stepId);
    }

    /**
     * 更新步数记录
     */
    public int updateStepRecord(StepRecord stepRecord) {
        if (stepRecord == null || stepRecord.getStepId() == null) {
            return 0;
        }
        return stepRecordMapper.updateStepRecord(stepRecord);
    }

    /**
     * 删除步数记录
     */
    public int deleteStepRecord(Integer stepId) {
        if (stepId == null) {
            return 0;
        }
        return stepRecordMapper.deleteRecordById(stepId);
    }
}