package com.example.fitnessapp.Activity;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddStepRecordActivity extends AppCompatActivity {
    private EditText etStepCount;
    private EditText etCalorie;
    private EditText etRecordDate;
    private Button btnSave;
    private Calendar calendar;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_step_record);

        etStepCount = findViewById(R.id.et_step_count);
        etCalorie = findViewById(R.id.et_step_calorie);
        etRecordDate = findViewById(R.id.et_record_date);
        btnSave = findViewById(R.id.btn_save_step);

        calendar = Calendar.getInstance();
        // 默认显示今天的日期
        etRecordDate.setText(dateFormat.format(calendar.getTime()));

        // 【修复】点击日期输入框弹出日期选择器
        etRecordDate.setOnClickListener(v -> {
            new DatePickerDialog(AddStepRecordActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        calendar.set(year, month, dayOfMonth);
                        etRecordDate.setText(dateFormat.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)).show();
        });

        // 【修复】点击保存按钮
        btnSave.setOnClickListener(v -> saveStepRecord());
    }

    private void saveStepRecord() {
        String stepCountStr = etStepCount.getText().toString().trim();
        String calorieStr = etCalorie.getText().toString().trim();
        String recordDate = etRecordDate.getText().toString().trim();

        // 前端校验
        if (TextUtils.isEmpty(stepCountStr)) {
            Toast.makeText(this, "请输入步数", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(calorieStr)) {
            Toast.makeText(this, "请输入消耗卡路里", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(recordDate)) {
            Toast.makeText(this, "请选择记录日期", Toast.LENGTH_SHORT).show();
            return;
        }

        // 数字校验
        try {
            int stepCount = Integer.parseInt(stepCountStr);
            int calorie = Integer.parseInt(calorieStr);

            if (stepCount <= 0) {
                Toast.makeText(this, "步数必须大于0", Toast.LENGTH_SHORT).show();
                return;
            }
            if (calorie < 0) {
                Toast.makeText(this, "卡路里不能为负数", Toast.LENGTH_SHORT).show();
                return;
            }

            // 调用后端接口保存
            ApiService apiService = RetrofitClient.getApiService(this);
            Call<Map<String, Object>> call = apiService.addOrUpdateStepRecord(stepCount, calorie, recordDate);

            call.enqueue(new Callback<Map<String, Object>>() {
                @Override
                public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        Map<String, Object> result = response.body();
                        int code = ((Number) result.getOrDefault("code", 500)).intValue();
                        String msg = (String) result.getOrDefault("msg", "保存失败");

                        if (code == 200) {
                            Toast.makeText(AddStepRecordActivity.this, "✅ " + msg, Toast.LENGTH_SHORT).show();
                            setResult(Activity.RESULT_OK);
                            finish(); // 保存成功，关闭当前页
                        } else {
                            Toast.makeText(AddStepRecordActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }
                }

                @Override
                public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                    Toast.makeText(AddStepRecordActivity.this,
                            "网络请求失败：" + t.getMessage(),
                            Toast.LENGTH_SHORT).show();
                }
            });
        } catch (NumberFormatException e) {
            Toast.makeText(this, "步数和卡路里必须是数字", Toast.LENGTH_SHORT).show();
        }
    }
}