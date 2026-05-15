package com.example.fitnessapp.Entity;

import java.util.Date;

// 和后端SportRecord实体类100%对应
public class SportRecord {
    private Integer recordId;
    private Integer userId;
    private String sportType;
    private Integer duration;
    private Integer calorie;
    private Date sportDate;
    private String remark;
    private Date createTime;

    // Getter和Setter
    public Integer getRecordId() { return recordId; }
    public void setRecordId(Integer recordId) { this.recordId = recordId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getSportType() { return sportType; }
    public void setSportType(String sportType) { this.sportType = sportType; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
    public Integer getCalorie() { return calorie; }
    public void setCalorie(Integer calorie) { this.calorie = calorie; }
    public Date getSportDate() { return sportDate; }
    public void setSportDate(Date sportDate) { this.sportDate = sportDate; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}