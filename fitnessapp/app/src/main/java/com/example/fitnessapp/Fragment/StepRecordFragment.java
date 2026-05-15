package com.example.fitnessapp.Fragment;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.app.AlertDialog;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fitnessapp.Activity.AddStepRecordActivity;
import com.example.fitnessapp.Adapter.StepRecordAdapter;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.Entity.StepRecord;
import com.example.fitnessapp.PermissionHelper;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.StepSensorManager;
import com.example.fitnessapp.service.StepForegroundService;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StepRecordFragment extends Fragment {
    private static final String TAG = "StepRecordFragment";
    private static final double CALORIES_PER_STEP = 0.04;
    private static final String STEP_RUNTIME_PREF = "step_runtime_state";
    private static final String KEY_DAY = "day";
    private static final String KEY_BASE_STEPS = "base_steps";
    private static final String KEY_SENSOR_BASELINE = "sensor_baseline";
    private static final String KEY_DISPLAYED_STEPS = "displayed_steps";
    private static final String KEY_SERVICE_SENSOR_STEPS = "service_sensor_steps";
    private static final String KEY_SERVICE_SENSOR_DAY = "service_sensor_day";
    private TextView tvCurrentStep;
    private TextView tvCurrentCalorie;
    private RecyclerView rvStepList;
    private StepRecordAdapter adapter;
    private FloatingActionButton fabAdd;
    private Button btnEditStep;
    private BarChart chartStepCount;
    private LineChart chartCalorieLine;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    private final SimpleDateFormat chartDateFormat = new SimpleDateFormat("MM-dd", Locale.CHINA);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean stepPermissionRequestInFlight = false;
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                stepPermissionRequestInFlight = false;

                Boolean grantedResult = result.get(android.Manifest.permission.ACTIVITY_RECOGNITION);
                boolean granted = grantedResult != null
                        ? grantedResult
                        : (getContext() != null
                        && ContextCompat.checkSelfPermission(getContext(), android.Manifest.permission.ACTIVITY_RECOGNITION)
                        == PackageManager.PERMISSION_GRANTED);

                if (granted || hasStepPermissionsGranted()) {
                    startOrResumeStepSensor();
                } else if (isAdded()) {
                    // 部分机型权限状态回写有延迟：静默重试，避免“已允许仍提示未授权”的误报。
                    mainHandler.postDelayed(this::tryStartStepSensorSilently, 500);
                    mainHandler.postDelayed(this::tryStartStepSensorSilently, 1200);
                }
            });

    private StepSensorManager stepSensorManager;
    private String currentStepDay;
    private int todayBaseSteps = 0;
    private int sensorBaselineSteps = -1;
    private int todayDisplayedSteps = 0;
    private final ActivityResultLauncher<Intent> addStepRecordLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    loadStepListFromBackend();
                }
            });

    public StepRecordFragment() {
    }

    private void tryStartStepSensorSilently() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        if (hasStepPermissionsGranted()) {
            startOrResumeStepSensor();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_step_record, container, false);

        tvCurrentStep = view.findViewById(R.id.tv_current_step);
        tvCurrentCalorie = view.findViewById(R.id.tv_current_calorie);
        rvStepList = view.findViewById(R.id.rv_step_record_list);
        fabAdd = view.findViewById(R.id.fab_add_step);
        btnEditStep = view.findViewById(R.id.btn_edit_step);
        chartStepCount = view.findViewById(R.id.chart_step_count);
        chartCalorieLine = view.findViewById(R.id.chart_calorie_line);

        if (rvStepList != null) {
            rvStepList.setLayoutManager(new LinearLayoutManager(getContext()));
            bindStepRecordList(new ArrayList<>());
        }

        if (chartStepCount != null) {
            initStepCountChart();
        }
        if (chartCalorieLine != null) {
            initCalorieLineChart();
        }

        if (fabAdd != null) {
            fabAdd.setOnClickListener(v -> {
                if (getContext() != null) {
                    addStepRecordLauncher.launch(new Intent(getContext(), AddStepRecordActivity.class));
                }
            });
        }

        View stepCard = view.findViewById(R.id.ll_step_card);
        if (stepCard != null) {
            stepCard.setOnClickListener(v -> saveCurrentStepToBackend());
        }

        if (btnEditStep != null) {
            btnEditStep.setOnClickListener(v -> showEditTodayStepDialog());
        }

        restoreStepRuntimeState();
        startOrResumeStepSensor();
        return view;
    }

    private boolean hasStepPermissionsGranted() {
        if (getContext() == null) {
            return false;
        }

        if (!PermissionHelper.hasPermissions(getContext())) {
            return false;
        }

        return true;
    }

    private void startOrResumeStepSensor() {
        if (getContext() == null) {
            return;
        }

        if (!hasStepPermissionsGranted()) {
            if (!stepPermissionRequestInFlight) {
                stepPermissionRequestInFlight = true;
                permissionLauncher.launch(new String[]{android.Manifest.permission.ACTIVITY_RECOGNITION});
            }
            return;
        }

        StepForegroundService.start(getContext());

        if (stepSensorManager != null && stepSensorManager.isListening()) {
            return;
        }

        stepSensorManager = new StepSensorManager(getContext());
        if (!stepSensorManager.isSensorAvailable()) {
            Toast.makeText(
                    getContext(),
                    "您的设备不支持计步传感器，请使用右下角按钮手动录入步数",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        stepSensorManager.startListening(sensorSessionSteps -> {
            mainHandler.post(() -> {
                if (isAdded() && getView() != null) {
                    updateCurrentDayBySensor(sensorSessionSteps);
                }
            });
        });
    }

    private void applyServiceSensorSnapshotIfAny() {
        if (getContext() == null) {
            return;
        }

        SharedPreferences sp = getContext().getSharedPreferences(STEP_RUNTIME_PREF, android.content.Context.MODE_PRIVATE);
        String serviceDay = sp.getString(KEY_SERVICE_SENSOR_DAY, "");
        int serviceSteps = sp.getInt(KEY_SERVICE_SENSOR_STEPS, -1);
        String today = dateFormat.format(new Date());

        if (!today.equals(serviceDay) || serviceSteps < 0) {
            return;
        }

        updateCurrentDayBySensor(serviceSteps);
    }

    private void updateCurrentDayBySensor(int sensorSessionSteps) {
        String today = dateFormat.format(new Date());
        if (currentStepDay == null || !today.equals(currentStepDay)) {
            currentStepDay = today;
            sensorBaselineSteps = sensorSessionSteps;
            todayBaseSteps = 0;
            todayDisplayedSteps = 0;
        }

        if (sensorBaselineSteps < 0 || sensorSessionSteps < sensorBaselineSteps) {
            sensorBaselineSteps = sensorSessionSteps;
        }

        int liveSteps = todayBaseSteps + Math.max(0, sensorSessionSteps - sensorBaselineSteps);
        if (liveSteps < todayDisplayedSteps) {
            // 同一天内不应倒退；除非用户主动编辑，才会通过 todayBaseSteps 重置。
            liveSteps = todayDisplayedSteps;
        }
        updateStepDisplay(liveSteps);
    }

    private void refreshStepDayBoundary() {
        String today = dateFormat.format(new Date());
        if (currentStepDay == null) {
            currentStepDay = today;
            return;
        }

        if (!today.equals(currentStepDay)) {
            currentStepDay = today;
            sensorBaselineSteps = stepSensorManager != null ? stepSensorManager.getStepCount() : -1;
            todayBaseSteps = 0;
            todayDisplayedSteps = 0;
            updateStepDisplay(todayDisplayedSteps);
        }
    }

    private void updateStepDisplay(int steps) {
        todayDisplayedSteps = Math.max(0, steps);
        tvCurrentStep.setText(String.valueOf(todayDisplayedSteps));
        tvCurrentCalorie.setText(String.format(Locale.CHINA, "%.1f", todayDisplayedSteps * CALORIES_PER_STEP));
        persistStepRuntimeState(todayDisplayedSteps);
    }

    private void restoreStepRuntimeState() {
        if (getContext() == null) {
            updateStepDisplay(0);
            return;
        }

        String today = dateFormat.format(new Date());
        SharedPreferences sp = getContext().getSharedPreferences(STEP_RUNTIME_PREF, android.content.Context.MODE_PRIVATE);
        String savedDay = sp.getString(KEY_DAY, "");

        if (today.equals(savedDay)) {
            currentStepDay = savedDay;
            todayBaseSteps = Math.max(0, sp.getInt(KEY_BASE_STEPS, 0));
            sensorBaselineSteps = sp.getInt(KEY_SENSOR_BASELINE, -1);
            int savedDisplayed = Math.max(0, sp.getInt(KEY_DISPLAYED_STEPS, todayBaseSteps));
            updateStepDisplay(savedDisplayed);
        } else {
            currentStepDay = today;
            sensorBaselineSteps = -1;
            todayBaseSteps = 0;
            updateStepDisplay(0);
        }
    }

    private void persistStepRuntimeState(int todaySteps) {
        if (getContext() == null) {
            return;
        }

        String day = currentStepDay != null ? currentStepDay : dateFormat.format(new Date());
        SharedPreferences sp = getContext().getSharedPreferences(STEP_RUNTIME_PREF, android.content.Context.MODE_PRIVATE);
        sp.edit()
                .putString(KEY_DAY, day)
                .putInt(KEY_BASE_STEPS, Math.max(0, todayBaseSteps))
                .putInt(KEY_SENSOR_BASELINE, sensorBaselineSteps)
                .putInt(KEY_DISPLAYED_STEPS, Math.max(0, todaySteps))
                .apply();
    }

    private void syncTodayStepStateFromBackend(List<StepRecord> recordList) {
        if (getContext() == null) {
            return;
        }

        String today = dateFormat.format(new Date());
        int backendTodaySteps = 0;
        boolean hasTodayRecord = false;

        if (recordList != null) {
            for (StepRecord record : recordList) {
                if (record == null || record.getRecordDate() == null) {
                    continue;
                }
                if (today.equals(dateFormat.format(record.getRecordDate()))) {
                    backendTodaySteps = record.getStepCount() != null ? record.getStepCount() : 0;
                    hasTodayRecord = true;
                    break;
                }
            }
        }

        currentStepDay = today;
        int currentSensor = stepSensorManager != null ? stepSensorManager.getStepCount() : -1;
        if (sensorBaselineSteps < 0 && currentSensor >= 0) {
            sensorBaselineSteps = currentSensor;
        }

        if (todayDisplayedSteps <= 0 && todayBaseSteps <= 0) {
            // 首次进入页面：使用后端今天值作为初始值
            todayBaseSteps = Math.max(0, backendTodaySteps);
            updateStepDisplay(todayBaseSteps);
            return;
        }

        if (backendTodaySteps > todayDisplayedSteps) {
            // 若后端值更大（可能来自其它端保存），以后端为准同步前进。
            todayBaseSteps = Math.max(0, backendTodaySteps);
            if (currentSensor >= 0) {
                sensorBaselineSteps = currentSensor;
            }
            updateStepDisplay(todayBaseSteps);
            return;
        }

        if (!hasTodayRecord && todayDisplayedSteps == 0) {
            todayBaseSteps = 0;
            updateStepDisplay(0);
        }
    }

    private void initStepCountChart() {
        chartStepCount.getDescription().setEnabled(false);
        chartStepCount.setDrawGridBackground(false);
        chartStepCount.setScaleEnabled(true);
        chartStepCount.setPinchZoom(false);
        chartStepCount.setDragEnabled(true);

        XAxis xAxis = chartStepCount.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.GRAY);
        xAxis.setLabelRotationAngle(-30f);

        chartStepCount.getAxisLeft().setDrawGridLines(true);
        chartStepCount.getAxisLeft().setTextColor(Color.GRAY);
        chartStepCount.getAxisLeft().setAxisMinimum(0f);
        chartStepCount.getAxisRight().setEnabled(false);

        chartStepCount.getLegend().setEnabled(true);
        chartStepCount.getLegend().setTextColor(Color.GRAY);
    }

    private void initCalorieLineChart() {
        chartCalorieLine.getDescription().setEnabled(false);
        chartCalorieLine.setDrawGridBackground(false);
        chartCalorieLine.setScaleEnabled(true);
        chartCalorieLine.setPinchZoom(false);
        chartCalorieLine.setDragEnabled(true);

        XAxis xAxis = chartCalorieLine.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.GRAY);
        xAxis.setLabelRotationAngle(-30f);

        chartCalorieLine.getAxisLeft().setDrawGridLines(true);
        chartCalorieLine.getAxisLeft().setTextColor(Color.GRAY);
        chartCalorieLine.getAxisLeft().setAxisMinimum(0f);
        chartCalorieLine.getAxisRight().setEnabled(false);

        chartCalorieLine.getLegend().setEnabled(true);
        chartCalorieLine.getLegend().setTextColor(Color.GRAY);
    }

    private void bindStepRecordList(List<StepRecord> recordList) {
        if (getContext() == null || rvStepList == null) {
            return;
        }

        adapter = new StepRecordAdapter(getContext(), recordList);
        adapter.setOnDataChangeListener(this::loadStepListFromBackend);
        rvStepList.setAdapter(adapter);
    }

    private void renderStepCountChart(List<StepRecord> recordList) {
        if (chartStepCount == null) {
            return;
        }

        if (recordList == null || recordList.isEmpty()) {
            chartStepCount.clear();
            chartStepCount.setNoDataText("暂无步数数据");
            chartStepCount.invalidate();
            return;
        }

        int showCount = recordList.size();
        List<BarEntry> entries = new ArrayList<>();
        List<String> dateLabels = new ArrayList<>();

        for (int i = 0; i < showCount; i++) {
            StepRecord record = recordList.get(showCount - 1 - i);
            entries.add(new BarEntry(i, record.getStepCount()));
            dateLabels.add(chartDateFormat.format(record.getRecordDate()));
        }

        BarDataSet dataSet = new BarDataSet(entries, "每日步数");
        dataSet.setColor(Color.parseColor("#4CAF50"));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(9f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        chartStepCount.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                return index >= 0 && index < dateLabels.size() ? dateLabels.get(index) : "";
            }
        });

        chartStepCount.setData(barData);
        chartStepCount.getXAxis().setLabelCount(Math.min(showCount, 8), false);
        chartStepCount.setVisibleXRangeMaximum(8f);
        chartStepCount.moveViewToX(Math.max(0f, showCount - 8f));
        chartStepCount.animateY(1000);
        chartStepCount.invalidate();
    }

    private void renderCalorieLineChart(List<StepRecord> recordList) {
        if (chartCalorieLine == null) {
            return;
        }

        if (recordList == null || recordList.isEmpty()) {
            chartCalorieLine.clear();
            chartCalorieLine.setNoDataText("暂无卡路里数据");
            chartCalorieLine.invalidate();
            return;
        }

        int showCount = recordList.size();
        List<Entry> entries = new ArrayList<>();
        List<String> dateLabels = new ArrayList<>();

        for (int i = 0; i < showCount; i++) {
            StepRecord record = recordList.get(showCount - 1 - i);
            entries.add(new Entry(i, record.getCalorie()));
            dateLabels.add(chartDateFormat.format(record.getRecordDate()));
        }

        LineDataSet dataSet = new LineDataSet(entries, "每日卡路里消耗（大卡）");
        dataSet.setColor(Color.parseColor("#FF5722"));
        dataSet.setCircleColor(Color.parseColor("#FF5722"));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(9f);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setCubicIntensity(0.2f);

        LineData lineData = new LineData(dataSet);

        chartCalorieLine.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                return index >= 0 && index < dateLabels.size() ? dateLabels.get(index) : "";
            }
        });

        chartCalorieLine.setData(lineData);
        chartCalorieLine.getXAxis().setLabelCount(Math.min(showCount, 8), false);
        chartCalorieLine.setVisibleXRangeMaximum(8f);
        chartCalorieLine.moveViewToX(Math.max(0f, showCount - 8f));
        chartCalorieLine.animateY(1000);
        chartCalorieLine.invalidate();
    }

    private void saveCurrentStepToBackend() {
        if (getContext() == null) {
            return;
        }

        refreshStepDayBoundary();

        int currentStep = Integer.parseInt(tvCurrentStep.getText().toString());
        if (currentStep <= 0) {
            Toast.makeText(getContext(), "暂无步数可保存", Toast.LENGTH_SHORT).show();
            return;
        }

        String today = dateFormat.format(new Date());
        int calorie = Math.max(1, (int) Math.round(currentStep * CALORIES_PER_STEP));

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.addOrUpdateStepRecord(currentStep, calorie, today);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = (String) result.getOrDefault("msg", "保存失败");

                if (code == 200) {
                    Toast.makeText(getContext(), "今日步数已保存（重复点击将更新当日记录）", Toast.LENGTH_SHORT).show();
                    loadStepListFromBackend();
                } else {
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(getContext(), "保存失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showEditTodayStepDialog() {
        if (getContext() == null) {
            return;
        }

        EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("输入今日步数");
        input.setText(tvCurrentStep.getText().toString());

        new AlertDialog.Builder(getContext())
                .setTitle("编辑今日步数")
                .setMessage("这里会同时更新今天的记录和当前实时步数显示")
                .setView(input)
                .setPositiveButton("保存", (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    int editedSteps;
                    try {
                        editedSteps = Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (editedSteps < 0) {
                        Toast.makeText(getContext(), "步数不能为负数", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    applyEditedTodaySteps(editedSteps);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void applyEditedTodaySteps(int editedSteps) {
        String today = dateFormat.format(new Date());
        int calorie = editedSteps <= 0 ? 0 : Math.max(1, (int) Math.round(editedSteps * CALORIES_PER_STEP));

        // 先把本地显示和基线校正到编辑值，避免后续传感器又跳回去。
        int currentSensorCount = resolveCurrentSensorCountForEdit();
        currentStepDay = today;
        todayBaseSteps = editedSteps;
        sensorBaselineSteps = currentSensorCount;
        updateStepDisplay(editedSteps);
        persistStepRuntimeState(editedSteps);

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.addOrUpdateStepRecord(editedSteps, calorie, today);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = (String) result.getOrDefault("msg", "编辑失败");

                if (code == 200) {
                    Toast.makeText(getContext(), "今日步数已更新", Toast.LENGTH_SHORT).show();
                    loadStepListFromBackend();
                } else {
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(getContext(), "编辑失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private int resolveCurrentSensorCountForEdit() {
        if (stepSensorManager != null && stepSensorManager.getStepCount() > 0) {
            return stepSensorManager.getStepCount();
        }

        try {
            return Integer.parseInt(tvCurrentStep.getText().toString().trim());
        } catch (Exception e) {
            return Math.max(0, todayDisplayedSteps);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        startOrResumeStepSensor();
        applyServiceSensorSnapshotIfAny();
        refreshStepDayBoundary();
        loadStepListFromBackend();
    }

    @Override
    public void onDestroyView() {
        if (stepSensorManager != null) {
            stepSensorManager.stopListening();
        }
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroyView();
    }

    private void loadStepListFromBackend() {
        if (getContext() == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.getMyStepRecordList();

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                if (code != 200) {
                    String msg = (String) result.getOrDefault("msg", "加载失败");
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    return;
                }

                List<StepRecord> recordList = new ArrayList<>();
                Object data = result.get("data");
                if (data != null) {
                    try {
                        Gson gson = new Gson();
                        Type listType = new TypeToken<List<StepRecord>>() {}.getType();
                        List<StepRecord> parsedList = gson.fromJson(gson.toJson(data), listType);
                        if (parsedList != null) {
                            recordList = parsedList;
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "解析步数数据失败", e);
                    }
                }

                syncTodayStepStateFromBackend(recordList);
                renderStepCountChart(recordList);
                renderCalorieLineChart(recordList);
                bindStepRecordList(recordList);
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Toast.makeText(getContext(), "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
