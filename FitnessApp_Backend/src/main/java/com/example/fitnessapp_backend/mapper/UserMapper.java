package com.example.fitnessapp_backend.mapper;

import com.example.fitnessapp_backend.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM user WHERE username = #{username}")
    User selectUserByUsername(String username);

    @Select("SELECT * FROM user WHERE email = #{email}")
    User selectUserByEmail(String email);

    @Insert("INSERT INTO user (username, password, email) VALUES (#{username}, #{password}, #{email})")
    @Options(useGeneratedKeys = true, keyProperty = "userId")
    int insertUser(User user);

    @Update("UPDATE user SET username = #{newUsername} WHERE user_id = #{userId}")
    int updateUsername(@Param("userId") Integer userId, @Param("newUsername") String newUsername);

    @Update("UPDATE user SET email = #{newEmail} WHERE user_id = #{userId}")
    int updateEmail(@Param("userId") Integer userId, @Param("newEmail") String newEmail);

    @Update("UPDATE user SET password = #{newPassword} WHERE user_id = #{userId}")
    int updatePassword(@Param("userId") Integer userId, @Param("newPassword") String newPassword);

    @Update("UPDATE user SET current_token = #{token} WHERE user_id = #{userId}")
    int updateCurrentToken(@Param("userId") Integer userId, @Param("token") String token);

    @Select("SELECT current_token FROM user WHERE user_id = #{userId}")
    String selectCurrentTokenByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM user WHERE user_id = #{userId}")
    User selectUserById(@Param("userId") Integer userId);

    @Select("SELECT * FROM user ORDER BY user_id ASC")
    List<User> selectAllUsers();
}
