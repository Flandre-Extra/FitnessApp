package com.example.fitnessapp.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {
    private EditText etEmail;
    private EditText etEmailCode;
    private EditText etPassword;
    private Button btnSendCode;
    private Button btnRegister;
    private TextView tvToLogin;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etEmail = findViewById(R.id.et_reg_email);
        etEmailCode = findViewById(R.id.et_reg_email_code);
        etPassword = findViewById(R.id.et_reg_password);
        btnSendCode = findViewById(R.id.btn_send_code);
        btnRegister = findViewById(R.id.btn_register);
        tvToLogin = findViewById(R.id.tv_to_login);

        // 发送验证码按钮点击
        btnSendCode.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                Toast.makeText(RegisterActivity.this, "请先输入邮箱", Toast.LENGTH_SHORT).show();
                return;
            }
            sendEmailCode(email);
        });

        // 注册按钮点击
        btnRegister.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String emailCode = etEmailCode.getText().toString().trim();

            // 邮箱格式正则校验
            String emailRegex = "^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$";
            if (TextUtils.isEmpty(email)) {
                Toast.makeText(RegisterActivity.this, "请输入邮箱", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!email.matches(emailRegex)) {
                Toast.makeText(RegisterActivity.this, "请输入正确的邮箱格式", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(password)) {
                Toast.makeText(RegisterActivity.this, "请输入密码", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6 || password.length() > 20) {
                Toast.makeText(RegisterActivity.this, "密码长度需为6-20位", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(emailCode)) {
                Toast.makeText(RegisterActivity.this, "请输入验证码", Toast.LENGTH_SHORT).show();
                return;
            }
            if (emailCode.length() != 6) {
                Toast.makeText(RegisterActivity.this, "验证码为6位数字", Toast.LENGTH_SHORT).show();
                return;
            }

            register(email, password, emailCode);
        });

        // 跳转到登录页
        tvToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    /**
     * 发送邮箱验证码
     */
    private void sendEmailCode(String email) {
        ApiService apiService = RetrofitClient.getApiService(this);
        Call<Map<String, Object>> call = apiService.sendEmailCode(email);
        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                // 先判空，避免空指针
                if (!isFinishing() && !isDestroyed() && response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    // 修复类型转换崩溃：先转Number再转int，避免JSON解析的Double转int报错
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();
                    String msg = (String) result.getOrDefault("msg", "请求失败");

                    if (code == 200) {
                        Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                        startCountDown();
                    } else {
                        Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(RegisterActivity.this, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * 发送验证码倒计时，修复Activity销毁后崩溃的问题
     */
    private void startCountDown() {
        btnSendCode.setEnabled(false);
        countDownTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (!isFinishing() && !isDestroyed()) {
                    btnSendCode.setText(millisUntilFinished / 1000 + "秒后重发");
                }
            }

            @Override
            public void onFinish() {
                if (!isFinishing() && !isDestroyed()) {
                    btnSendCode.setEnabled(true);
                    btnSendCode.setText("发送验证码");
                }
            }
        }.start();
    }

    /**
     * 调用后端注册接口
     */
    private void register(String email, String password, String emailCode) {
        ApiService apiService = RetrofitClient.getApiService(this);
        Call<Map<String, Object>> call = apiService.register(email, password, emailCode);
        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isFinishing() && !isDestroyed() && response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();
                    String msg = (String) result.getOrDefault("msg", "注册失败");
                    if (code == 200) {
                        Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(RegisterActivity.this, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Activity销毁时取消倒计时，避免内存泄漏崩溃
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}