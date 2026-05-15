package com.example.fitnessapp_backend.mapper;

import com.example.fitnessapp_backend.entity.SportPlan;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SportPlanMapper {

    @Select("SELECT * FROM sport_plan WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<SportPlan> selectByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM sport_plan WHERE plan_id = #{planId}")
    SportPlan selectById(@Param("planId") Integer planId);

    @Select("SELECT * FROM sport_plan ORDER BY plan_id DESC")
    List<SportPlan> selectAllPlans();

    @Insert("INSERT INTO sport_plan (user_id, plan_name, sport_content, remind_time, repeat_cycle, is_finish, create_time) " +
            "VALUES (#{userId}, #{planName}, #{sportContent}, #{remindTime}, #{repeatCycle}, #{isFinish}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "planId")
    int insertSportPlan(SportPlan plan);

    @Update("UPDATE sport_plan SET plan_name = #{planName}, sport_content = #{sportContent}, " +
            "remind_time = #{remindTime}, repeat_cycle = #{repeatCycle} WHERE plan_id = #{planId}")
    int updateSportPlan(SportPlan plan);

    @Update("UPDATE sport_plan SET is_finish = #{isFinish} WHERE plan_id = #{planId}")
    int updatePlanFinish(@Param("planId") Integer planId, @Param("isFinish") Integer isFinish);

    @Delete("DELETE FROM sport_plan WHERE plan_id = #{planId}")
    int deleteSportPlan(@Param("planId") Integer planId);
}
