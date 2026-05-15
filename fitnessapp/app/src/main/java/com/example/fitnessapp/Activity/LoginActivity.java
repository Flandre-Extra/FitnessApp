package com.example.fitnessapp.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.SPUtils;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private TextView tvToRegister;
    private CheckBox cbAutoLogin;  // 【新增】记住我选框

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.et_login_email);
        etPassword = findViewById(R.id.et_login_password);
        btnLogin = findViewById(R.id.btn_login);
        tvToRegister = findViewById(R.id.tv_to_register);
        cbAutoLogin = findViewById(R.id.cb_auto_login);  // 【新增】

        // 【新增】检查是否启用了自动登录，如果启用则直接跳转到主页
        if (SPUtils.isAutoLoginEnabled(this) && SPUtils.isLoggedIn(this)) {
            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // 登录按钮点击
        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                Toast.makeText(LoginActivity.this, "请输入邮箱", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(password)) {
                Toast.makeText(LoginActivity.this, "请输入密码", Toast.LENGTH_SHORT).show();
                return;
            }
            login(email, password);
        });

        // 跳转到注册页
        tvToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    /**
     * 调用后端登录接口
     */
    private void login(String email, String password) {
        ApiService apiService = RetrofitClient.getApiService(this);
        Call<Map<String, Object>> call = apiService.login(email, password);
        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isFinishing() && !isDestroyed() && response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();
                    String msg = (String) result.getOrDefault("msg", "登录失败");
                    if (code == 200) {
                        // 登录成功：保存Token和邮箱
                        String token = (String) result.get("data");
                        if (token != null && !token.isEmpty()) {
                            SPUtils.saveToken(LoginActivity.this, token);
                            SPUtils.saveEmail(LoginActivity.this, email);

                            // 【新增】根据记住我复选框状态保存自动登录设置
                            if (cbAutoLogin.isChecked()) {
                                SPUtils.enableAutoLogin(LoginActivity.this);
                            } else {
                                SPUtils.disableAutoLogin(LoginActivity.this);
                            }

                            Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_SHORT).show();
                            // 跳转到主页面
                            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(LoginActivity.this, "登录失败，未获取到Token", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(LoginActivity.this, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}