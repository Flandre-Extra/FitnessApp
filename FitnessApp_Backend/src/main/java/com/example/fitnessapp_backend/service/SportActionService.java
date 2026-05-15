package com.example.fitnessapp_backend.service;

import com.example.fitnessapp_backend.entity.SportAction;
import com.example.fitnessapp_backend.mapper.SportActionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SportActionService {

    @Autowired
    private SportActionMapper sportActionMapper;

    // 新增健身动作
    public int addSportAction(SportAction sportAction) {
        if (sportAction.getActionName() == null || sportAction.getActionDesc() == null) {
            return 0;
        }
        return sportActionMapper.insertSportAction(sportAction);
    }

    // 更新健身动作
    public int updateSportAction(SportAction sportAction) {
        if (sportAction.getActionId() == null) {
            return 0;
        }
        return sportActionMapper.updateSportAction(sportAction);
    }

    // 获取所有健身动作列表（公共资源，不需要用户ID）
    public List<SportAction> getAllActions() {
        return sportActionMapper.selectAllActions();
    }

    // 获取单条动作详情
    public SportAction getActionDetail(Integer actionId) {
        if (actionId == null) {
            return null;
        }
        return sportActionMapper.selectActionById(actionId);
    }

    // 删除健身动作
    public boolean deleteAction(Integer actionId) {
        if (actionId == null) {
            return false;
        }
        return sportActionMapper.deleteActionById(actionId) > 0;
    }
}