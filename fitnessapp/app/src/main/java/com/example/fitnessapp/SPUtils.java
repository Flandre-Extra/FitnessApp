package com.example.fitnessapp;

import android.content.Context;
import android.content.SharedPreferences;

public class SPUtils {
    private static final String SP_NAME = "fitness_sp";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_USERNAME = "user_username";
    private static final String KEY_AUTO_LOGIN = "auto_login";  // 【新增】自动登录开关

    // 保存用户名
    public static void saveUsername(Context context, String username) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_USERNAME, username).apply();
    }

    // 读取用户名
    public static String getUsername(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_USERNAME, "");
    }

    // 保存登录后的Token
    public static void saveToken(Context context, String token) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_TOKEN, token).apply();
    }

    // 读取本地保存的Token
    public static String getToken(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_TOKEN, "");
    }

    // 清除Token（退出登录时用）
    public static void clearToken(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_TOKEN).apply();
    }

    // 保存用户邮箱
    public static void saveEmail(Context context, String email) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_EMAIL, email).apply();
    }

    // 读取用户邮箱
    public static String getEmail(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_EMAIL, "");
    }

    // 清空用户邮箱
    public static void clearEmail(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_EMAIL).apply();
    }

    // 【新增���启用自动登录
    public static void enableAutoLogin(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().putBoolean(KEY_AUTO_LOGIN, true).apply();
    }

    // 【新增】禁用自动登录
    public static void disableAutoLogin(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().putBoolean(KEY_AUTO_LOGIN, false).apply();
    }

    // 【新增】检查是否启用了自动登录
    public static boolean isAutoLoginEnabled(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_AUTO_LOGIN, false);
    }

    // 【新增】检查是否已登录（有有效的Token）
    public static boolean isLoggedIn(Context context) {
        String token = getToken(context);
        return token != null && !token.isEmpty();
    }

    // 清空所有数据（退出登录）
    public static void clearAll(Context context) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit().clear().apply();
    }
}