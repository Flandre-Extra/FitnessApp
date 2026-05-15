package com.example.fitnessapp_backend.mapper;

import com.example.fitnessapp_backend.entity.SportAction;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SportActionMapper {

    // 新增健身动作
    @Insert("INSERT INTO sport_action (action_name, action_desc, action_img) " +
            "VALUES (#{actionName}, #{actionDesc}, #{actionImg})")
    @Options(useGeneratedKeys = true, keyProperty = "actionId")
    int insertSportAction(SportAction sportAction);

    // 更新健身动作
    @Update("UPDATE sport_action SET action_name = #{actionName}, action_desc = #{actionDesc}, " +
            "action_img = #{actionImg} WHERE action_id = #{actionId}")
    int updateSportAction(SportAction sportAction);

    // 查询所有健身动作列表
    @Select("SELECT * FROM sport_action ORDER BY action_id ASC")
    List<SportAction> selectAllActions();

    // 根据动作ID查询单条动作详情
    @Select("SELECT * FROM sport_action WHERE action_id = #{actionId}")
    SportAction selectActionById(Integer actionId);

    // 根据动作ID删除动作
    @Delete("DELETE FROM sport_action WHERE action_id = #{actionId}")
    int deleteActionById(Integer actionId);
}