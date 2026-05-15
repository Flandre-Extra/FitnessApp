package com.example.fitnessapp_backend.mapper;

import com.example.fitnessapp_backend.entity.SportRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SportRecordMapper {

    @Select("SELECT * FROM sport_record WHERE user_id = #{userId} ORDER BY sport_date DESC")
    List<SportRecord> selectByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM sport_record WHERE record_id = #{recordId}")
    SportRecord selectById(@Param("recordId") Integer recordId);

    @Select("SELECT * FROM sport_record ORDER BY record_id DESC")
    List<SportRecord> selectAllRecords();

    @Insert("INSERT INTO sport_record (user_id, sport_type, duration, calorie, sport_date, remark, create_time) " +
            "VALUES (#{userId}, #{sportType}, #{duration}, #{calorie}, #{sportDate}, #{remark}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "recordId")
    int insertSportRecord(SportRecord record);

    @Update("UPDATE sport_record SET sport_type = #{sportType}, duration = #{duration}, calorie = #{calorie}, " +
            "sport_date = #{sportDate}, remark = #{remark} WHERE record_id = #{recordId}")
    int updateSportRecord(SportRecord record);

    @Delete("DELETE FROM sport_record WHERE record_id = #{recordId}")
    int deleteSportRecord(@Param("recordId") Integer recordId);
}
