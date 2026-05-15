package com.example.fitnessapp.Activity;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TimePicker;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.Entity.SportPlan;
import com.example.fitnessapp.reminder.PlanReminderManager;
import com.google.gson.Gson;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddSportPlanActivity extends AppCompatActivity {
    private EditText etPlanName;
    private EditText etSportContent;
    private EditText etRemindTime;
    private Spinner spinnerRepeatCycle;
    private Button btnSave;
    private Calendar calendar;
    private String selectedRepeatCycle = "每天";

    // 【修复】使用 HH:mm 格式（不要秒）
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.CHINA);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_sport_plan);

        etPlanName = findViewById(R.id.et_plan_name);
        etSportContent = findViewById(R.id.et_sport_content);
        etRemindTime = findViewById(R.id.et_remind_time);
        spinnerRepeatCycle = findViewById(R.id.spinner_repeat_cycle);
        btnSave = findViewById(R.id.btn_save_plan);

        calendar = Calendar.getInstance();
        // 默认显示当前时间（HH:mm格式）
        etRemindTime.setText(timeFormat.format(calendar.getTime()));

        // 设置重复周期下拉框
        String[] cycles = {"每天", "每周", "每月", "自定义N天"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, cycles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRepeatCycle.setAdapter(adapter);
        spinnerRepeatCycle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String option = cycles[position];
                if ("自定义N天".equals(option)) {
                    showCustomDaysDialog();
                } else {
                    selectedRepeatCycle = option;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // 【核心】点击时间输入框弹出时间选择器
        etRemindTime.setOnClickListener(v -> {
            new TimePickerDialog(AddSportPlanActivity.this,
                    (view, hourOfDay, minute) -> {
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        calendar.set(Calendar.MINUTE, minute);
                        calendar.set(Calendar.SECOND, 0);
                        // 【修复】使用 HH:mm 格式显示
                        etRemindTime.setText(String.format("%02d:%02d", hourOfDay, minute));
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true).show();
        });

        // 点击保存按钮
        btnSave.setOnClickListener(v -> saveSportPlan());
    }

    private void saveSportPlan() {
        String planName = etPlanName.getText().toString().trim();
        String sportContent = etSportContent.getText().toString().trim();
        String remindTime = etRemindTime.getText().toString().trim();
        String repeatCycle = selectedRepeatCycle;

        if (TextUtils.isEmpty(planName)) {
            Toast.makeText(this, "请输入计划名称", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(sportContent)) {
            Toast.makeText(this, "请输入运动内容", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(remindTime)) {
            Toast.makeText(this, "请选择提醒时间", Toast.LENGTH_SHORT).show();
            return;
        }

        // 【修复】确保时间格式是 HH:mm
        if (!remindTime.matches("\\d{2}:\\d{2}")) {
            Toast.makeText(this, "时间格式不正确，应为 HH:mm", Toast.LENGTH_SHORT).show();
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(this);
        Call<Map<String, Object>> call = apiService.addSportPlan(planName, sportContent, remindTime, repeatCycle);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();
                    String msg = (String) result.getOrDefault("msg", "保存失败");

                    if (code == 200) {
                        Object data = result.get("data");
                        if (data != null) {
                            try {
                                SportPlan savedPlan = new Gson().fromJson(new Gson().toJson(data), SportPlan.class);
                                PlanReminderManager.schedulePlan(AddSportPlanActivity.this, savedPlan);
                            } catch (Exception e) {
                                Toast.makeText(AddSportPlanActivity.this, "保存成功，但提醒同步失败", Toast.LENGTH_SHORT).show();
                            }
                        }
                        Toast.makeText(AddSportPlanActivity.this, "✅ " + msg, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(AddSportPlanActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(AddSportPlanActivity.this, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showCustomDaysDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("请输入N（如 3）");

        new AlertDialog.Builder(this)
                .setTitle("自定义提醒周期")
                .setMessage("请输入每N天提醒一次")
                .setView(input)
                .setPositiveButton("确定", (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) {
                        Toast.makeText(this, "未输入N，已默认每天", Toast.LENGTH_SHORT).show();
                        selectedRepeatCycle = "每天";
                        spinnerRepeatCycle.setSelection(0);
                        return;
                    }

                    int n;
                    try {
                        n = Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
                        selectedRepeatCycle = "每天";
                        spinnerRepeatCycle.setSelection(0);
                        return;
                    }

                    if (n <= 0) {
                        Toast.makeText(this, "N 必须大于 0", Toast.LENGTH_SHORT).show();
                        selectedRepeatCycle = "每天";
                        spinnerRepeatCycle.setSelection(0);
                        return;
                    }

                    selectedRepeatCycle = "每" + n + "天";
                    Toast.makeText(this, "已设置周期：" + selectedRepeatCycle, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", (dialog, which) -> {
                    selectedRepeatCycle = "每天";
                    spinnerRepeatCycle.setSelection(0);
                })
                .setCancelable(false)
                .show();
    }
}