package com.example.fitnessapp.Activity;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.WorkoutRecommendRequest;

import java.util.Map;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.core.CorePlugin;
import io.noties.markwon.core.MarkwonTheme;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AiWorkoutRecommendActivity extends AppCompatActivity {

    private EditText etHeightCm;
    private EditText etWeightKg;
    private EditText etGoal;
    private EditText etDailyMinutes;
    private EditText etWeeklySessions;
    private EditText etPreferredTime;
    private EditText etHealthConstraints;
    private EditText etExtraNotes;
    private Button btnSubmit;
    private ProgressBar progressBar;
    private TextView tvResult;
    private Markwon resultMarkwon;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_workout_recommend);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("智能运动方案");
        }

        resultMarkwon = Markwon.builder(this)
                .usePlugin(CorePlugin.create())
                .usePlugin(new AbstractMarkwonPlugin() {
                    @Override
                    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                        builder.linkColor(Color.parseColor("#5E35B1"));
                        builder.codeBackgroundColor(Color.parseColor("#F3E5F5"));
                        builder.codeTextColor(Color.parseColor("#4A148C"));
                        builder.headingBreakHeight(0);
                    }
                })
                .build();

        etHeightCm = findViewById(R.id.et_height_cm);
        etWeightKg = findViewById(R.id.et_weight_kg);
        etGoal = findViewById(R.id.et_goal);
        etDailyMinutes = findViewById(R.id.et_daily_minutes);
        etWeeklySessions = findViewById(R.id.et_weekly_sessions);
        etPreferredTime = findViewById(R.id.et_preferred_time);
        etHealthConstraints = findViewById(R.id.et_health_constraints);
        etExtraNotes = findViewById(R.id.et_extra_notes);
        btnSubmit = findViewById(R.id.btn_submit_recommend);
        progressBar = findViewById(R.id.progress_recommend);
        tvResult = findViewById(R.id.tv_recommend_result);

        btnSubmit.setOnClickListener(v -> submitRecommend());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void submitRecommend() {
        String h = etHeightCm.getText().toString().trim();
        String w = etWeightKg.getText().toString().trim();
        String goal = etGoal.getText().toString().trim();

        if (TextUtils.isEmpty(h) || TextUtils.isEmpty(w) || TextUtils.isEmpty(goal)) {
            Toast.makeText(this, "请填写身高、体重与运动目标", Toast.LENGTH_SHORT).show();
            return;
        }

        double heightCm;
        double weightKg;
        try {
            heightCm = Double.parseDouble(h);
            weightKg = Double.parseDouble(w);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "身高体重请输入有效数字", Toast.LENGTH_SHORT).show();
            return;
        }

        if (heightCm <= 0 || heightCm > 300 || weightKg <= 0 || weightKg > 500) {
            Toast.makeText(this, "身高体重数值不合理", Toast.LENGTH_SHORT).show();
            return;
        }

        WorkoutRecommendRequest req = new WorkoutRecommendRequest();
        req.setHeightCm(heightCm);
        req.setWeightKg(weightKg);
        req.setGoal(goal);
        req.setDailyFreeMinutes(parseOptionalInt(etDailyMinutes.getText().toString().trim()));
        req.setWeeklySessions(parseOptionalInt(etWeeklySessions.getText().toString().trim()));
        req.setPreferredTimeSlots(emptyToNull(etPreferredTime.getText().toString().trim()));
        req.setHealthConstraints(emptyToNull(etHealthConstraints.getText().toString().trim()));
        req.setExtraNotes(emptyToNull(etExtraNotes.getText().toString().trim()));

        btnSubmit.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        showPlainResult("正在生成，请稍候（可能需要数十秒）…");

        ApiService api = RetrofitClient.getApiService(this);
        api.workoutRecommend(req).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                btnSubmit.setEnabled(true);
                progressBar.setVisibility(View.GONE);

                if (!response.isSuccessful() || response.body() == null) {
                    showPlainResult("请求失败（HTTP " + response.code() + "）");
                    return;
                }

                Map<String, Object> body = response.body();
                int code = ((Number) body.getOrDefault("code", 500)).intValue();
                String msg = String.valueOf(body.getOrDefault("msg", ""));

                if (code == 200 && body.get("data") != null) {
                    showMarkdownResult(String.valueOf(body.get("data")));
                    return;
                }

                showPlainResult(TextUtils.isEmpty(msg) ? "生成失败" : msg);
                Toast.makeText(AiWorkoutRecommendActivity.this, msg, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                btnSubmit.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                showPlainResult("网络错误：" + (t.getMessage() != null ? t.getMessage() : "未知"));
                Toast.makeText(AiWorkoutRecommendActivity.this, "网络请求失败", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** 错误提示、加载中文案：纯文本 */
    private void showPlainResult(CharSequence text) {
        tvResult.setMovementMethod(null);
        tvResult.setText(text);
    }

    /** 成功返回的正文：按 Markdown 渲染标题、加粗、列表、链接等 */
    private void showMarkdownResult(String markdown) {
        tvResult.setMovementMethod(LinkMovementMethod.getInstance());
        resultMarkwon.setMarkdown(tvResult, markdown != null ? markdown : "");
    }

    private static Integer parseOptionalInt(String s) {
        if (TextUtils.isEmpty(s)) {
            return null;
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String emptyToNull(String s) {
        return TextUtils.isEmpty(s) ? null : s;
    }
}
