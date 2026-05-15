package com.example.fitnessapp.Fragment;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fitnessapp.Activity.AddSportPlanActivity;
import com.example.fitnessapp.Adapter.SportPlanAdapter;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.Entity.SportPlan;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.reminder.PlanReminderManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SportPlanFragment extends Fragment {
    private static final String TAG = "SportPlanFragment";

    private RecyclerView rvPlanList;
    private SportPlanAdapter adapter;
    private FloatingActionButton fabAdd;
    private final Handler uiRefreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable uiRefreshTask = new Runnable() {
        @Override
        public void run() {
            if (adapter != null && isAdded()) {
                adapter.refreshTimeSensitiveUi();
            }
            uiRefreshHandler.postDelayed(this, 15_000);
        }
    };

    public SportPlanFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sport_plan, container, false);

        rvPlanList = view.findViewById(R.id.rv_sport_plan_list);
        fabAdd = view.findViewById(R.id.fab_add_plan);

        rvPlanList.setLayoutManager(new LinearLayoutManager(getContext()));
        bindPlanList(new ArrayList<>());

        fabAdd.setOnClickListener(v -> {
            if (getContext() != null) {
                startActivity(new Intent(getContext(), AddSportPlanActivity.class));
            }
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadPlanListFromBackend();
        uiRefreshHandler.postDelayed(uiRefreshTask, 15_000);
    }

    @Override
    public void onPause() {
        super.onPause();
        uiRefreshHandler.removeCallbacks(uiRefreshTask);
    }

    private void bindPlanList(List<SportPlan> planList) {
        if (getContext() == null || rvPlanList == null) {
            return;
        }

        adapter = new SportPlanAdapter(getContext(), planList);
        adapter.setOnDataChangeListener(this::loadPlanListFromBackend);
        rvPlanList.setAdapter(adapter);
    }

    private void loadPlanListFromBackend() {
        if (getContext() == null) {
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.getMySportPlanList();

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

                List<SportPlan> planList = new ArrayList<>();
                Object data = result.get("data");
                if (data != null) {
                    try {
                        Gson gson = new Gson();
                        Type listType = new TypeToken<List<SportPlan>>() {}.getType();
                        List<SportPlan> parsedList = gson.fromJson(gson.toJson(data), listType);
                        if (parsedList != null) {
                            planList = parsedList;
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "解析运动计划失败", e);
                        Toast.makeText(getContext(), "数据解析失败，请重试", Toast.LENGTH_SHORT).show();
                    }
                }

                PlanReminderManager.syncPlans(getContext(), planList);
                bindPlanList(planList);
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                if (isAdded() && getActivity() != null) {
                    Log.e(TAG, "加载运动计划失败", t);
                    Toast.makeText(getContext(), "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
