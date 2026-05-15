package com.example.fitnessapp;

/**
 * 与后端 {@code WorkoutRecommendRequest} JSON 字段一致，供 Gson 序列化。
 */
public class WorkoutRecommendRequest {

    private Double heightCm;
    private Double weightKg;
    private String goal;
    private Integer dailyFreeMinutes;
    private Integer weeklySessions;
    private String preferredTimeSlots;
    private String healthConstraints;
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
