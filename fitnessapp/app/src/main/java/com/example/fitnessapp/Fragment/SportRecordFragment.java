package com.example.fitnessapp.Fragment;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fitnessapp.Activity.AddSportRecordActivity;
import com.example.fitnessapp.Adapter.SportRecordAdapter;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.Entity.SportRecord;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SportRecordFragment extends Fragment {
    private BarChart calorieChart;
    private RecyclerView rvRecordList;
    private SportRecordAdapter adapter;
    private FloatingActionButton fabAdd;
    private final ActivityResultLauncher<Intent> addSportRecordLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    loadRecordListFromBackend();
                }
            });

    private final SimpleDateFormat chartDateFormat = new SimpleDateFormat("MM-dd", Locale.CHINA);

    public SportRecordFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sport_record, container, false);

        calorieChart = view.findViewById(R.id.chart_calorie);
        rvRecordList = view.findViewById(R.id.rv_sport_record_list);
        fabAdd = view.findViewById(R.id.fab_add_record);

        rvRecordList.setLayoutManager(new LinearLayoutManager(getContext()));
        bindRecordList(new ArrayList<>());
        initChart();

        fabAdd.setOnClickListener(v -> {
            if (getContext() != null) {
                addSportRecordLauncher.launch(new Intent(getContext(), AddSportRecordActivity.class));
            }
        });

        return view;
    }

    private void initChart() {
        calorieChart.getDescription().setEnabled(false);
        calorieChart.setDrawGridBackground(false);
        calorieChart.setScaleEnabled(true);
        calorieChart.setPinchZoom(false);
        calorieChart.setDragEnabled(true);

        XAxis xAxis = calorieChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.GRAY);
        xAxis.setLabelRotationAngle(-35f);

        calorieChart.getAxisLeft().setDrawGridLines(true);
        calorieChart.getAxisLeft().setTextColor(Color.GRAY);
        calorieChart.getAxisLeft().setAxisMinimum(0f);
        calorieChart.getAxisRight().setEnabled(false);

        calorieChart.getLegend().setEnabled(true);
        calorieChart.getLegend().setTextColor(Color.GRAY);
    }

    private void bindRecordList(List<SportRecord> recordList) {
        if (getContext() == null || rvRecordList == null) {
            return;
        }

        adapter = new SportRecordAdapter(getContext(), recordList);
        adapter.setOnDataChangeListener(this::loadRecordListFromBackend);
        rvRecordList.setAdapter(adapter);
    }

    private void renderCalorieChart(List<SportRecord> recordList) {
        if (recordList == null || recordList.isEmpty()) {
            calorieChart.clear();
            calorieChart.setNoDataText("暂无运动数据，无法生成图表");
            calorieChart.invalidate();
            return;
        }

        int showCount = recordList.size();
        List<BarEntry> entries = new ArrayList<>();
        List<String> xLabels = new ArrayList<>();

        for (int i = 0; i < showCount; i++) {
            SportRecord record = recordList.get(showCount - 1 - i);
            entries.add(new BarEntry(i, record.getCalorie()));
            String dateText = record.getSportDate() != null
                ? chartDateFormat.format(record.getSportDate())
                : "--";
            String sportText = record.getSportType() != null && !record.getSportType().trim().isEmpty()
                ? record.getSportType().trim()
                : "运动";
            xLabels.add(dateText + " " + sportText);
        }

        BarDataSet dataSet = new BarDataSet(entries, "运动消耗卡路里（大卡）");
        dataSet.setColor(Color.parseColor("#FF5722"));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        calorieChart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                return index >= 0 && index < xLabels.size() ? xLabels.get(index) : "";
            }
        });

        calorieChart.getXAxis().setLabelCount(Math.min(showCount, 6), false);
        calorieChart.setVisibleXRangeMaximum(6f);
        calorieChart.moveViewToX(Math.max(0f, showCount - 6f));

        calorieChart.setData(barData);
        calorieChart.animateY(1000);
        calorieChart.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRecordListFromBackend();
    }

    private void loadRecordListFromBackend() {
        if (getContext() == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.getMySportRecordList();

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null || response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = (String) result.getOrDefault("msg", "加载失败");

                if (code != 200) {
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    return;
                }

                List<SportRecord> recordList = new ArrayList<>();
                Object data = result.get("data");
                if (data != null) {
                    Gson gson = new Gson();
                    Type listType = new TypeToken<List<SportRecord>>() {}.getType();
                    List<SportRecord> parsedList = gson.fromJson(gson.toJson(data), listType);
                    if (parsedList != null) {
                        recordList = parsedList;
                    }
                }

                renderCalorieChart(recordList);
                bindRecordList(recordList);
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
