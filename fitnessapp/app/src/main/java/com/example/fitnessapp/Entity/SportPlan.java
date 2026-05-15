package com.example.fitnessapp.Entity;

import java.util.Date;
import com.google.gson.annotations.SerializedName;

public class SportPlan {
    private Integer planId;
    private Integer userId;
    private String planName;
    private String sportContent;

    // 【修复】改成 String 类型，让 Gson 直接处理
    @SerializedName("remindTime")
    private String remindTime;

    private String repeatCycle;
    private Integer isFinish;
    private Date createTime;

    // Getter 和 Setter
    public Integer getPlanId() { return planId; }
    public void setPlanId(Integer planId) { this.planId = planId; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }

    public String getSportContent() { return sportContent; }
    public void setSportContent(String sportContent) { this.sportContent = sportContent; }

    // 【修复】返回 String 类型
    public String getRemindTime() { return remindTime; }
    public void setRemindTime(String remindTime) { this.remindTime = remindTime; }

    public String getRepeatCycle() { return repeatCycle; }
    public void setRepeatCycle(String repeatCycle) { this.repeatCycle = repeatCycle; }

    public Integer getIsFinish() { return isFinish; }
    public void setIsFinish(Integer isFinish) { this.isFinish = isFinish; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}