package com.example.fitnessapp;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface ApiService {

    @FormUrlEncoded
    @POST("api/user/send-code")
    Call<Map<String, Object>> sendEmailCode(@Field("email") String email);

    @FormUrlEncoded
    @POST("api/user/register")
    Call<Map<String, Object>> register(
            @Field("email") String email,
            @Field("password") String password,
            @Field("emailCode") String emailCode
    );

    @FormUrlEncoded
    @POST("api/user/login")
    Call<Map<String, Object>> login(
            @Field("email") String email,
            @Field("password") String password
    );

    @GET("api/user/info")
    Call<Map<String, Object>> getUserInfo();

    @FormUrlEncoded
    @POST("api/user/update-username")
    Call<Map<String, Object>> updateUsername(@Field("newUsername") String newUsername);

    @FormUrlEncoded
    @POST("api/user/update-email")
    Call<Map<String, Object>> updateEmail(
            @Field("newEmail") String newEmail,
            @Field("emailCode") String emailCode
    );

    @FormUrlEncoded
    @POST("api/user/update-password")
    Call<Map<String, Object>> updatePassword(
            @Field("oldPassword") String oldPassword,
            @Field("newPassword") String newPassword
    );

    @GET("api/action/list")
    Call<Map<String, Object>> getActionList();

    @GET("api/step/list")
    Call<Map<String, Object>> getMyStepRecordList();

    @FormUrlEncoded
    @POST("api/step/add")
    Call<Map<String, Object>> addOrUpdateStepRecord(
            @Field("stepCount") int stepCount,
            @Field("calorie") int calorie,
            @Field("recordDate") String recordDate
    );

    @FormUrlEncoded
    @POST("api/step/update")
    Call<Map<String, Object>> updateStepRecord(
            @Field("recordId") int recordId,
            @Field("stepCount") int stepCount,
            @Field("calorie") int calorie,
            @Field("recordDate") String recordDate,
            @Field("remark") String remark
    );

    @FormUrlEncoded
    @POST("api/step/delete")
    Call<Map<String, Object>> deleteStepRecord(@Field("recordId") int recordId);

    @GET("api/sport/list")
    Call<Map<String, Object>> getMySportRecordList();

    @FormUrlEncoded
    @POST("api/sport/add")
    Call<Map<String, Object>> addSportRecord(
            @Field("sportType") String sportType,
            @Field("duration") int duration,
            @Field("calorie") int calorie,
            @Field("sportDate") String sportDate,
            @Field("remark") String remark
    );

    @FormUrlEncoded
    @POST("api/sport/update")
    Call<Map<String, Object>> updateSportRecord(
            @Field("recordId") int recordId,
            @Field("sportType") String sportType,
            @Field("duration") int duration,
            @Field("calorie") int calorie,
            @Field("sportDate") String sportDate,
            @Field("remark") String remark
    );

    @FormUrlEncoded
    @POST("api/sport/delete")
    Call<Map<String, Object>> deleteSportRecord(@Field("recordId") int recordId);

    @GET("api/plan/list")
    Call<Map<String, Object>> getMySportPlanList();

    @FormUrlEncoded
    @POST("api/plan/add")
    Call<Map<String, Object>> addSportPlan(
            @Field("planName") String planName,
            @Field("sportContent") String sportContent,
            @Field("remindTime") String remindTime,
            @Field("repeatCycle") String repeatCycle
    );

    @FormUrlEncoded
    @POST("api/plan/update")
    Call<Map<String, Object>> updateSportPlan(
            @Field("planId") int planId,
            @Field("planName") String planName,
            @Field("sportContent") String sportContent,
            @Field("remindTime") String remindTime,
            @Field("repeatCycle") String repeatCycle
    );

    @FormUrlEncoded
    @POST("api/plan/finish")
    Call<Map<String, Object>> markPlanFinish(
            @Field("planId") int planId,
            @Field("isFinish") int isFinish
    );

    @FormUrlEncoded
    @POST("api/plan/delete")
    Call<Map<String, Object>> deleteSportPlan(@Field("planId") int planId);

    @POST("api/ai/workout-recommend")
    Call<Map<String, Object>> workoutRecommend(@Body WorkoutRecommendRequest body);
}
