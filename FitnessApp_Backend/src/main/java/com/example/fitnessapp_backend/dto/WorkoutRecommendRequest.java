package com.example.fitnessapp_backend.dto;

/**
 * 智能运动方案推荐：客户端提交的问卷字段（JSON 与 Android 端字段名保持一致）。
 */
public class WorkoutRecommendRequest {

    private Double heightCm;
    private Double weightKg;
    private String goal;
    /** 平均每天可用于运动的分钟数，可空 */
    private Integer dailyFreeMinutes;
    /** 每周打算运动几次，可空 */
    private Integer weeklySessions;
    /** 更希望锻炼的时段描述，如「工作日晚上、周末上午」 */
    private String preferredTimeSlots;
    /** 伤病、医嘱禁忌等 */
    private String healthConstraints;
    /** 其他补充 */
    private String extraNotes;

    public Double getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Double heightCm) {
        this.heightCm = heightCm;
    }

    public Double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(Double weightKg) {
        this.weightKg = weightKg;
    }

    public String getGoal() {
        return goal;
    }

    public void setGoal(String goal) {
        this.goal = goal;
    }

    public Integer getDailyFreeMinutes() {
        return dailyFreeMinutes;
    }

    public void setDailyFreeMinutes(Integer dailyFreeMinutes) {
        this.dailyFreeMinutes = dailyFreeMinutes;
    }

    public Integer getWeeklySessions() {
        return weeklySessions;
    }

    public void setWeeklySessions(Integer weeklySessions) {
        this.weeklySessions = weeklySessions;
    }

    public String getPreferredTimeSlots() {
        return preferredTimeSlots;
    }

    public void setPreferredTimeSlots(String preferredTimeSlots) {
        this.preferredTimeSlots = preferredTimeSlots;
    }

    public String getHealthConstraints() {
        return healthConstraints;
    }

    public void setHealthConstraints(String healthConstraints) {
        this.healthConstraints = healthConstraints;
    }

    public String getExtraNotes() {
        return extraNotes;
    }

    public void setExtraNotes(String extraNotes) {
        this.extraNotes = extraNotes;
    }
}
