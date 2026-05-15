package com.example.fitnessapp;

// 和后端统一返回格式完全对应
public class ApiResponse<T> {
    private int code;
    private String msg;
    private T data;

    // 自动生成Getter和Setter
    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}