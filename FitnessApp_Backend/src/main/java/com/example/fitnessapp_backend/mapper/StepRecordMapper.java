package com.example.fitnessapp_backend.mapper;

import com.example.fitnessapp_backend.entity.StepRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Date;
import java.util.List;

@Mapper
public interface StepRecordMapper {

    @Insert("INSERT INTO step_record (user_id, step_count, calorie, record_date) " +
            "VALUES (#{userId}, #{stepCount}, #{calorie}, #{recordDate})")
    @Options(useGeneratedKeys = true, keyProperty = "stepId")
    int insertStepRecord(StepRecord stepRecord);

    @Update("UPDATE step_record SET step_count = #{stepCount}, calorie = #{calorie}, record_date = #{recordDate} " +
            "WHERE step_id = #{stepId}")
    int updateStepRecord(StepRecord stepRecord);

    @Select("SELECT * FROM step_record WHERE user_id = #{userId} AND record_date = #{recordDate}")
    StepRecord selectRecordByUserAndDate(@Param("userId") Integer userId, @Param("recordDate") Date recordDate);

    @Select("SELECT * FROM step_record WHERE user_id = #{userId} ORDER BY record_date DESC")
    List<StepRecord> selectRecordsByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM step_record ORDER BY step_id DESC")
    List<StepRecord> selectAllRecords();

    @Select("SELECT * FROM step_record WHERE step_id = #{stepId}")
    StepRecord selectRecordById(@Param("stepId") Integer stepId);

    @Delete("DELETE FROM step_record WHERE step_id = #{stepId}")
    int deleteRecordById(@Param("stepId") Integer stepId);
}
