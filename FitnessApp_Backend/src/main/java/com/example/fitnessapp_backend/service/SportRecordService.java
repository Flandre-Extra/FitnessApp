package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.SportRecord;
import com.example.fitnessapp_backend.mapper.SportRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class SportRecordService {
    @Autowired
    private SportRecordMapper sportRecordMapper;

    /**
     * 查询用户的所有运动记录
     */
    public List<SportRecord> getMySportRecords(Integer userId) {
        return sportRecordMapper.selectByUserId(userId);
    }

    /**
     * 根据ID查询单条记录
     */
    public SportRecord getRecordById(Integer recordId) {
        return sportRecordMapper.selectById(recordId);
    }

    /**
     * 新增运动记录
     */
    public int addSportRecord(SportRecord record) {
        return sportRecordMapper.insertSportRecord(record);
    }

    /**
     * 更新运动记录
     */
    public int updateSportRecord(SportRecord record) {
        return sportRecordMapper.updateSportRecord(record);
    }

    /**
     * 删除运动记录
     */
    public int deleteSportRecord(Integer recordId) {
        return sportRecordMapper.deleteSportRecord(recordId);
    }
}