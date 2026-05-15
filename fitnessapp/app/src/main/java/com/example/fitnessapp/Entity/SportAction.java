package com.example.fitnessapp.Entity;

// 和后端的SportAction实体类字段完全一致
public class SportAction {
    private Integer actionId;
    private String actionName;
    private String actionDesc;
    private String actionImg;

    // Getter和Setter
    public Integer getActionId() {
        return actionId;
    }

    public void setActionId(Integer actionId) {
        this.actionId = actionId;
    }

    public String getActionName() {
        return actionName;
    }

    public void setActionName(String actionName) {
        this.actionName = actionName;
    }

    public String getActionDesc() {
        return actionDesc;
    }

    public void setActionDesc(String actionDesc) {
        this.actionDesc = actionDesc;
    }

    public String getActionImg() {
        return actionImg;
    }

    public void setActionImg(String actionImg) {
        this.actionImg = actionImg;
    }
}