package com.example.fitnessapp.Entity;

import java.util.Date;

// 和后端StepRecord实体类100%对应
public class StepRecord {
    private Integer stepId;
    private Integer userId;
    private Integer stepCount;
    private Integer calorie;
    private Date recordDate;
    private String remark;  // 【新增】备注字段
    private Date createTime;  // 【新增】创建时间字段

    // Getter和Setter
    public Integer getStepId() { return stepId; }
    public void setStepId(Integer stepId) { this.stepId = stepId; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public Integer getStepCount() { return stepCount; }
    public void setStepCount(Integer stepCount) { this.stepCount = stepCount; }

    public Integer getCalorie() { return calorie; }
    public void setCalorie(Integer calorie) { this.calorie = calorie; }

    public Date getRecordDate() { return recordDate; }
    public void setRecordDate(Date recordDate) { this.recordDate = recordDate; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}