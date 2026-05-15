package com.example.fitnessapp.Fragment;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fitnessapp.Activity.AiWorkoutRecommendActivity;
import com.example.fitnessapp.Activity.LoginActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.SPUtils;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserFragment extends Fragment {

    private TextView tvUsername;
    private TextView tvUserEmail;
    private TextView tvCreateTime;
    private Button btnEditUsername;
    private Button btnEditEmail;
    private Button btnEditPassword;
    private Button btnAiWorkoutRecommend;
    private Button btnLogout;

    public UserFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user, container, false);

        tvUsername = view.findViewById(R.id.tv_user_username);
        tvUserEmail = view.findViewById(R.id.tv_user_email);
        tvCreateTime = view.findViewById(R.id.tv_user_create_time);
        btnEditUsername = view.findViewById(R.id.btn_edit_username);
        btnEditEmail = view.findViewById(R.id.btn_edit_email);
        btnEditPassword = view.findViewById(R.id.btn_edit_password);
        btnAiWorkoutRecommend = view.findViewById(R.id.btn_ai_workout_recommend);
        btnLogout = view.findViewById(R.id.btn_logout);

        loadUserInfoFromBackend();

        btnEditUsername.setOnClickListener(v -> showEditUsernameDialog());
        btnEditEmail.setOnClickListener(v -> showEditEmailDialog());
        btnEditPassword.setOnClickListener(v -> showEditPasswordDialog());
        btnAiWorkoutRecommend.setOnClickListener(v -> {
            Context ctx = getContext();
            if (ctx != null) {
                startActivity(new Intent(ctx, AiWorkoutRecommendActivity.class));
            }
        });
        btnLogout.setOnClickListener(v -> logoutUser());

        return view;
    }

    private void loadUserInfoFromBackend() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.getUserInfo().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null) {
                    return;
                }

                if (!response.isSuccessful() || response.body() == null) {
                    loadLocalUserInfo();
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                if (code != 200) {
                    loadLocalUserInfo();
                    return;
                }

                Object data = result.get("data");
                if (data == null) {
                    loadLocalUserInfo();
                    return;
                }

                Gson gson = new Gson();
                JsonObject userJson = gson.toJsonTree(data).getAsJsonObject();

                String username = userJson.has("username") && !userJson.get("username").isJsonNull()
                        ? userJson.get("username").getAsString()
                        : "健身用户";
                String email = userJson.has("email") && !userJson.get("email").isJsonNull()
                        ? userJson.get("email").getAsString()
                        : "";
                String createTime = userJson.has("createTime") && !userJson.get("createTime").isJsonNull()
                        ? userJson.get("createTime").getAsString()
                        : "";

                SPUtils.saveUsername(context, username);
                SPUtils.saveEmail(context, email);

                tvUsername.setText(username);
                tvUserEmail.setText(TextUtils.isEmpty(email) ? "未绑定邮箱" : email);
                tvCreateTime.setText(TextUtils.isEmpty(createTime)
                        ? "注册时间：暂无"
                        : "注册时间：" + createTime);
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                loadLocalUserInfo();
            }
        });
    }

    private void loadLocalUserInfo() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        String email = SPUtils.getEmail(context);
        String username = SPUtils.getUsername(context);

        if (TextUtils.isEmpty(username)) {
            if (!TextUtils.isEmpty(email) && email.contains("@")) {
                username = email.substring(0, email.indexOf("@"));
            } else {
                username = "健身用户";
            }
        }

        tvUsername.setText(username);
        tvUserEmail.setText(TextUtils.isEmpty(email) ? "未绑定邮箱" : email);
        tvCreateTime.setText("注册时间：网络不可用时显示本地信息");
    }

    private void showEditUsernameDialog() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("修改用户名");

        final EditText input = new EditText(context);
        input.setHint("请输入新用户名");
        input.setText(tvUsername.getText().toString());
        builder.setView(input);

        builder.setPositiveButton("确定", (dialog, which) -> {
            String newUsername = input.getText().toString().trim();
            if (TextUtils.isEmpty(newUsername)) {
                Toast.makeText(context, "用户名不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            updateUsername(newUsername);
        });

        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void updateUsername(String newUsername) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.updateUsername(newUsername).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = String.valueOf(result.getOrDefault("msg", "用户名修改失败"));

                if (code == 200) {
                    loadUserInfoFromBackend();
                    Toast.makeText(context, "用户名修改成功", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showEditEmailDialog() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("修改绑定邮箱");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_email, null);
        final EditText etNewEmail = dialogView.findViewById(R.id.et_new_email);
        final EditText etEmailCode = dialogView.findViewById(R.id.et_email_code);
        final Button btnSendCode = dialogView.findViewById(R.id.btn_send_code);

        builder.setView(dialogView);

        final CountDownTimer[] countDownTimer = {null};
        btnSendCode.setOnClickListener(v -> {
            String newEmail = etNewEmail.getText().toString().trim();
            if (TextUtils.isEmpty(newEmail)) {
                Toast.makeText(context, "请先输入新邮箱", Toast.LENGTH_SHORT).show();
                return;
            }
            sendEmailCode(newEmail, btnSendCode, countDownTimer);
        });

        builder.setPositiveButton("确定", (dialog, which) -> {
            String newEmail = etNewEmail.getText().toString().trim();
            String emailCode = etEmailCode.getText().toString().trim();
            if (TextUtils.isEmpty(newEmail) || TextUtils.isEmpty(emailCode)) {
                Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;
            }
            updateEmail(newEmail, emailCode);
        });

        builder.setNegativeButton("取消", (dialog, which) -> {
            if (countDownTimer[0] != null) {
                countDownTimer[0].cancel();
            }
            dialog.cancel();
        });

        builder.show();
    }

    private void showEditPasswordDialog() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("修改密码");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_password, null);
        final EditText etOldPassword = dialogView.findViewById(R.id.et_old_password);
        final EditText etNewPassword = dialogView.findViewById(R.id.et_new_password);
        final EditText etConfirmPassword = dialogView.findViewById(R.id.et_confirm_password);
        builder.setView(dialogView);

        builder.setPositiveButton("确定", (dialog, which) -> {
            String oldPassword = etOldPassword.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (TextUtils.isEmpty(oldPassword) || TextUtils.isEmpty(newPassword) || TextUtils.isEmpty(confirmPassword)) {
                Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;
            }
            if (newPassword.length() < 6) {
                Toast.makeText(context, "新密码至少需要 6 位", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(context, "两次输入的新密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }

            updatePassword(oldPassword, newPassword);
        });

        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void sendEmailCode(String email, Button btnSendCode, CountDownTimer[] countDownTimer) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.sendEmailCode(email).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = String.valueOf(result.getOrDefault("msg", "验证码发送失败"));

                if (code == 200) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                    btnSendCode.setEnabled(false);
                    countDownTimer[0] = new CountDownTimer(60000, 1000) {
                        @Override
                        public void onTick(long millisUntilFinished) {
                            if (!isAdded() || getActivity() == null) {
                                return;
                            }
                            btnSendCode.setText(millisUntilFinished / 1000 + "秒后重发");
                        }

                        @Override
                        public void onFinish() {
                            if (!isAdded() || getActivity() == null) {
                                return;
                            }
                            btnSendCode.setEnabled(true);
                            btnSendCode.setText("发送验证码");
                        }
                    }.start();
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateEmail(String newEmail, String emailCode) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.updateEmail(newEmail, emailCode).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = String.valueOf(result.getOrDefault("msg", "邮箱修改失败"));

                if (code == 200) {
                    loadUserInfoFromBackend();
                    Toast.makeText(context, "邮箱修改成功", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updatePassword(String oldPassword, String newPassword) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.updatePassword(oldPassword, newPassword).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = String.valueOf(result.getOrDefault("msg", "密码修改失败"));

                if (code == 200) {
                    navigateToLogin("密码修改成功，请重新登录", true);
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void logoutUser() {
        navigateToLogin("已安全退出登录", false);
    }

    private void navigateToLogin(String message, boolean keepEmail) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        String rememberedEmail = keepEmail ? SPUtils.getEmail(context) : "";
        SPUtils.clearAll(context);
        if (keepEmail && !TextUtils.isEmpty(rememberedEmail)) {
            SPUtils.saveEmail(context, rememberedEmail);
        }

        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(context, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
