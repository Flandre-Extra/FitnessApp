package com.example.fitnessapp;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.example.fitnessapp.Activity.LoginActivity;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONObject;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    private static Retrofit retrofit;

    /**
     * 大模型等接口可能数十秒才返回；OkHttp 默认读超时约 10s，会导致「网络错误: timeout」。
     */
    private static final int CONNECT_TIMEOUT_SEC = 30;
    private static final int WRITE_TIMEOUT_SEC = 30;
    private static final int READ_TIMEOUT_SEC = 180;

    public static Retrofit getClient(Context context) {
        if (retrofit == null) {
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
                    .writeTimeout(WRITE_TIMEOUT_SEC, TimeUnit.SECONDS)
                    .readTimeout(READ_TIMEOUT_SEC, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request originalRequest = chain.request();
                        Request.Builder requestBuilder = originalRequest.newBuilder();

                        // 自动添加Token
                        String token = SPUtils.getToken(context);
                        if (token != null && !token.isEmpty()) {
                            requestBuilder.addHeader("Authorization", token);
                        }

                        Response response = chain.proceed(requestBuilder.build());

                        // 全局处理401未登录：Token过期/无效/被其他设备挤下线，提示原因后自动跳登录页
                        if (response.code() == 401) {
                            String message = extractServerMessage(response, "登录状态已失效，请重新登录");
                            postToast(context, message);
                            SPUtils.clearToken(context);
                            Intent intent = new Intent(context, LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            context.startActivity(intent);
                        }
                        return response;
                    })
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(ServerConfig.BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static ApiService getApiService(Context context) {
        return getClient(context).create(ApiService.class);
    }

    private static void postToast(Context context, String message) {
        new Handler(Looper.getMainLooper()).post(() -> android.widget.Toast.makeText(
                context.getApplicationContext(),
                message,
                android.widget.Toast.LENGTH_SHORT
        ).show());
    }

    private static String extractServerMessage(Response response, String fallbackMessage) {
        try {
            String body = response.peekBody(2048).string();
            if (body == null || body.trim().isEmpty()) {
                return fallbackMessage;
            }

            JSONObject jsonObject = new JSONObject(body);
            String serverMessage = jsonObject.optString("msg", fallbackMessage);
            if (serverMessage == null || serverMessage.trim().isEmpty()) {
                return fallbackMessage;
            }
            return serverMessage;
        } catch (Exception ignored) {
            return fallbackMessage;
        }
    }
}
