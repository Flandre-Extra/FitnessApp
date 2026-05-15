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

public class AddSportRecordActivity extends AppCompatActivity {
    private EditText etSportType;
    private EditText etDuration;
    private EditText etCalorie;
    private EditText etSportDate;
    private EditText etRemark;
    private Button btnSave;
    private Calendar calendar;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_sport_record);

        etSportType = findViewById(R.id.et_sport_type);
        etDuration = findViewById(R.id.et_duration);
        etCalorie = findViewById(R.id.et_calorie);
        etSportDate = findViewById(R.id.et_sport_date);
        etRemark = findViewById(R.id.et_remark);
        btnSave = findViewById(R.id.btn_save_record);

        calendar = Calendar.getInstance();
        // 默认显示今天的日期
        etSportDate.setText(dateFormat.format(calendar.getTime()));

        // 点击日期输入框弹出日期选择器
        etSportDate.setOnClickListener(v -> {
            new DatePickerDialog(AddSportRecordActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        calendar.set(year, month, dayOfMonth);
                        etSportDate.setText(dateFormat.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)).show();
        });

        // 点击保存按钮
        btnSave.setOnClickListener(v -> saveSportRecord());
    }

    private void saveSportRecord() {
        String sportType = etSportType.getText().toString().trim();
        String durationStr = etDuration.getText().toString().trim();
        String calorieStr = etCalorie.getText().toString().trim();
        String sportDate = etSportDate.getText().toString().trim();
        String remark = etRemark.getText().toString().trim();

        // 前端预校验
        if (TextUtils.isEmpty(sportType)) {
            Toast.makeText(this, "请输入运动类型", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(durationStr)) {
            Toast.makeText(this, "请输入运动时长", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(calorieStr)) {
            Toast.makeText(this, "请输入消耗卡路里", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(sportDate)) {
            Toast.makeText(this, "请选择运动日期", Toast.LENGTH_SHORT).show();
            return;
        }

        int duration = Integer.parseInt(durationStr);
        int calorie = Integer.parseInt(calorieStr);

        // 调用后端接口保存
        ApiService apiService = RetrofitClient.getApiService(this);
        Call<Map<String, Object>> call = apiService.addSportRecord(sportType, duration, calorie, sportDate, remark);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();
                    String msg = (String) result.getOrDefault("msg", "保存失败");

                    if (code == 200) {
                        Toast.makeText(AddSportRecordActivity.this, msg, Toast.LENGTH_SHORT).show();
                        setResult(Activity.RESULT_OK);
                        finish(); // 保存成功，关闭当前页
                    } else {
                        Toast.makeText(AddSportRecordActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(AddSportRecordActivity.this, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}