package com.example.fitnessapp.Adapter;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.Entity.SportPlan;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.reminder.PlanReminderManager;

import java.util.List;
import java.util.Map;
import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SportPlanAdapter extends RecyclerView.Adapter<SportPlanAdapter.ViewHolder> {
    private static final String TAG = "SportPlanAdapter";
    private static final String[] REPEAT_CYCLE_OPTIONS = {"每天", "每周", "每月", "自定义N天"};
    private static final Pattern EVERY_N_DAYS_PATTERN = Pattern.compile("^每(\\d+)天$");

    private final Context context;
    private final List<SportPlan> planList;
    private OnDataChangeListener listener;

    public interface OnDataChangeListener {
        void onDataChanged();
    }

    public SportPlanAdapter(Context context, List<SportPlan> planList) {
        this.context = context;
        this.planList = planList;
    }

    public void setOnDataChangeListener(OnDataChangeListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_sport_plan, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SportPlan plan = planList.get(position);
        boolean isFinish = PlanReminderManager.isPlanCycleCompleted(context, plan);

        if (isFinish) {
            holder.itemView.setBackgroundColor(Color.parseColor("#F5F5F5"));
            holder.tvPlanName.setTextColor(Color.parseColor("#999999"));
            holder.tvPlanName.getPaint().setFlags(Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvSportContent.setTextColor(Color.parseColor("#999999"));
            holder.btnPlanFinish.setText("已完成");
            holder.btnPlanFinish.setBackgroundColor(Color.parseColor("#4CAF50"));
        } else {
            holder.itemView.setBackgroundColor(Color.WHITE);
            holder.tvPlanName.setTextColor(Color.parseColor("#333333"));
            holder.tvPlanName.getPaint().setFlags(0);
            holder.tvSportContent.setTextColor(Color.parseColor("#666666"));
            holder.btnPlanFinish.setText("未完成");
            holder.btnPlanFinish.setBackgroundColor(Color.parseColor("#FF5722"));
        }

        holder.tvPlanName.setText(plan.getPlanName());
        holder.tvSportContent.setText(plan.getSportContent());
        holder.tvRepeatCycle.setText(plan.getRepeatCycle());
        holder.tvRemindTime.setText(formatRemindTime(plan.getRemindTime()));

        boolean showStopButton = !isFinish
                && plan.getPlanId() != null
                && PlanReminderManager.hasPlanReminderFired(context, plan.getPlanId());
        holder.btnStopReminder.setVisibility(showStopButton ? View.VISIBLE : View.GONE);
        holder.btnStopReminder.setOnClickListener(v -> {
            if (plan.getPlanId() == null) {
                return;
            }
            PlanReminderManager.stopPlanReminder(context, plan.getPlanId());
            int adapterPosition = holder.getAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                notifyItemChanged(adapterPosition);
            }
            Toast.makeText(context, "该计划提醒已终止", Toast.LENGTH_SHORT).show();
        });

        holder.btnPlanFinish.setOnClickListener(v -> {
            int adapterPosition = holder.getAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                toggleCycleCompleted(plan, adapterPosition, isFinish);
            }
        });

        holder.itemView.setOnClickListener(v -> showEditDialog(plan));
        holder.itemView.setOnLongClickListener(v -> {
            int adapterPosition = holder.getAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                showDeleteDialog(plan, adapterPosition);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return planList != null ? planList.size() : 0;
    }

    private String formatRemindTime(String remindTime) {
        if (remindTime == null || remindTime.isEmpty()) {
            return "--:--";
        }
        return remindTime.length() > 5 ? remindTime.substring(0, 5) : remindTime;
    }

    private void toggleCycleCompleted(SportPlan plan, int position, boolean currentlyCompleted) {
        if (plan == null || plan.getPlanId() == null) {
            return;
        }

        if (currentlyCompleted) {
            PlanReminderManager.clearPlanCycleCompleted(context, plan.getPlanId());
            syncPlanFinishStateToBackend(plan.getPlanId(), 0);
            Toast.makeText(context, "已取消本轮完成标记", Toast.LENGTH_SHORT).show();
        } else {
            PlanReminderManager.markPlanCycleCompleted(context, plan);
            syncPlanFinishStateToBackend(plan.getPlanId(), 1);
            Toast.makeText(context, "本轮已完成，下一轮会自动恢复未完成", Toast.LENGTH_SHORT).show();
        }
        notifyItemChanged(position);
    }

    private void syncPlanFinishStateToBackend(int planId, int isFinish) {
        ApiService apiService = RetrofitClient.getApiService(context);
        apiService.markPlanFinish(planId, isFinish).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.body() == null) {
                    return;
                }
                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                if (code != 200) {
                    Log.w(TAG, "同步计划完成状态失败, planId=" + planId + ", isFinish=" + isFinish
                            + ", msg=" + result.getOrDefault("msg", "未知错误"));
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Log.w(TAG, "同步计划完成状态网络失败, planId=" + planId + ", isFinish=" + isFinish, t);
            }
        });
    }

    private void showEditDialog(SportPlan plan) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("编辑运动计划");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_sport_plan, null);
        final EditText etPlanName = dialogView.findViewById(R.id.et_plan_name);
        final EditText etSportContent = dialogView.findViewById(R.id.et_sport_content);
        final EditText etRemindTime = dialogView.findViewById(R.id.et_remind_time);
        final Spinner spinnerRepeatCycle = dialogView.findViewById(R.id.spinner_repeat_cycle);
        final EditText etCustomRepeatDays = dialogView.findViewById(R.id.et_custom_repeat_days);

        etPlanName.setText(plan.getPlanName());
        etSportContent.setText(plan.getSportContent());
        etRemindTime.setText(formatRemindTime(plan.getRemindTime()));

        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, REPEAT_CYCLE_OPTIONS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRepeatCycle.setAdapter(adapter);

        RepeatCycleUiState repeatCycleUiState = mapRepeatCycle(plan.getRepeatCycle());
        spinnerRepeatCycle.setSelection(repeatCycleUiState.selectionIndex);
        if (repeatCycleUiState.customDaysText != null) {
            etCustomRepeatDays.setText(repeatCycleUiState.customDaysText);
        }
        etCustomRepeatDays.setVisibility(repeatCycleUiState.showCustomDays ? View.VISIBLE : View.GONE);

        spinnerRepeatCycle.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                boolean showCustomDays = position == 3;
                etCustomRepeatDays.setVisibility(showCustomDays ? View.VISIBLE : View.GONE);
                if (showCustomDays && etCustomRepeatDays.getText().toString().trim().isEmpty() && repeatCycleUiState.customDaysText != null) {
                    etCustomRepeatDays.setText(repeatCycleUiState.customDaysText);
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        etRemindTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            String currentTime = formatRemindTime(plan.getRemindTime());
            try {
                String[] parts = currentTime.split(":");
                if (parts.length >= 2) {
                    calendar.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
                    calendar.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
                }
            } catch (Exception e) {
                Log.e(TAG, "解析提醒时间失败", e);
            }

            new TimePickerDialog(
                    context,
                    (view, hourOfDay, minute) -> etRemindTime.setText(String.format("%02d:%02d", hourOfDay, minute)),
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
            ).show();
        });

        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String planName = etPlanName.getText().toString().trim();
            String sportContent = etSportContent.getText().toString().trim();
            String remindTime = etRemindTime.getText().toString().trim();
            String repeatCycle = resolveRepeatCycle(spinnerRepeatCycle.getSelectedItemPosition(), etCustomRepeatDays);

            if (planName.isEmpty() || sportContent.isEmpty() || remindTime.isEmpty() || repeatCycle.isEmpty()) {
                Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!remindTime.matches("\\d{2}:\\d{2}")) {
                Toast.makeText(context, "时间格式不正确，应为 HH:mm", Toast.LENGTH_SHORT).show();
                return;
            }

            updateSportPlan(plan, planName, sportContent, remindTime, repeatCycle);
        });
        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private RepeatCycleUiState mapRepeatCycle(String repeatCycle) {
        RepeatCycleUiState state = new RepeatCycleUiState();
        String safeRepeatCycle = repeatCycle == null ? "每天" : repeatCycle.trim();

        if ("每天".equals(safeRepeatCycle)) {
            state.selectionIndex = 0;
            return state;
        }
        if ("每周".equals(safeRepeatCycle) || safeRepeatCycle.startsWith("每周")) {
            state.selectionIndex = 1;
            return state;
        }
        if ("每月".equals(safeRepeatCycle)) {
            state.selectionIndex = 2;
            return state;
        }

        Matcher matcher = EVERY_N_DAYS_PATTERN.matcher(safeRepeatCycle);
        if (matcher.matches()) {
            state.selectionIndex = 3;
            state.showCustomDays = true;
            state.customDaysText = matcher.group(1);
            return state;
        }

        state.selectionIndex = 0;
        return state;
    }

    private String resolveRepeatCycle(int selectionIndex, EditText etCustomRepeatDays) {
        if (selectionIndex == 3) {
            String text = etCustomRepeatDays.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(context, "请输入自定义天数", Toast.LENGTH_SHORT).show();
                return "";
            }

            int days;
            try {
                days = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                Toast.makeText(context, "自定义天数必须是数字", Toast.LENGTH_SHORT).show();
                return "";
            }

            if (days <= 0) {
                Toast.makeText(context, "自定义天数必须大于 0", Toast.LENGTH_SHORT).show();
                return "";
            }

            return "每" + days + "天";
        }

        if (selectionIndex >= 0 && selectionIndex < REPEAT_CYCLE_OPTIONS.length) {
            return REPEAT_CYCLE_OPTIONS[selectionIndex];
        }

        return "每天";
    }

    private static final class RepeatCycleUiState {
        int selectionIndex;
        boolean showCustomDays;
        String customDaysText;
    }

    private void updateSportPlan(SportPlan plan, String planName, String sportContent, String remindTime, String repeatCycle) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.updateSportPlan(plan.getPlanId(), planName, sportContent, remindTime, repeatCycle);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = (String) result.getOrDefault("msg", "更新失败");

                if (code == 200) {
                    plan.setPlanName(planName);
                    plan.setSportContent(sportContent);
                    plan.setRemindTime(remindTime);
                    plan.setRepeatCycle(repeatCycle);
                    if (plan.getPlanId() != null) {
                        PlanReminderManager.clearPlanCycleCompleted(context, plan.getPlanId());
                        PlanReminderManager.clearPlanReminderFired(context, plan.getPlanId());
                    }
                    PlanReminderManager.schedulePlan(context, plan);
                    Toast.makeText(context, "更新成功", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onDataChanged();
                    }
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDeleteDialog(SportPlan plan, int position) {
        new AlertDialog.Builder(context)
                .setTitle("确认删除")
                .setMessage("确定要删除这条运动计划吗？")
                .setPositiveButton("删除", (dialog, which) -> deleteSportPlan(plan.getPlanId(), position))
                .setNegativeButton("取消", null)
                .show();
    }

    private void deleteSportPlan(int planId, int position) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.deleteSportPlan(planId);

        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.body() == null) {
                    return;
                }

                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                String msg = (String) result.getOrDefault("msg", "删除失败");

                if (code == 200) {
                    PlanReminderManager.cancelPlan(context, planId);
                    PlanReminderManager.clearPlanCycleCompleted(context, planId);
                    PlanReminderManager.clearPlanReminderFired(context, planId);
                    removeLocalPlan(planId, position);
                    Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onDataChanged();
                    }
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(context, "网络请求失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void removeLocalPlan(int planId, int position) {
        int targetIndex = position;
        if (targetIndex < 0 || targetIndex >= planList.size() || planList.get(targetIndex).getPlanId() == null || planList.get(targetIndex).getPlanId() != planId) {
            targetIndex = -1;
            for (int i = 0; i < planList.size(); i++) {
                Integer currentPlanId = planList.get(i).getPlanId();
                if (currentPlanId != null && currentPlanId == planId) {
                    targetIndex = i;
                    break;
                }
            }
        }

        if (targetIndex >= 0 && targetIndex < planList.size()) {
            planList.remove(targetIndex);
            notifyItemRemoved(targetIndex);
            notifyItemRangeChanged(targetIndex, planList.size() - targetIndex);
        }
    }

    public void refreshTimeSensitiveUi() {
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPlanName;
        TextView tvSportContent;
        TextView tvRemindTime;
        TextView tvRepeatCycle;
        Button btnPlanFinish;
        Button btnStopReminder;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPlanName = itemView.findViewById(R.id.tv_plan_name);
            tvSportContent = itemView.findViewById(R.id.tv_sport_content);
            tvRemindTime = itemView.findViewById(R.id.tv_remind_time);
            tvRepeatCycle = itemView.findViewById(R.id.tv_repeat_cycle);
            btnPlanFinish = itemView.findViewById(R.id.btn_plan_finish);
            btnStopReminder = itemView.findViewById(R.id.btn_stop_reminder);
        }
    }
}
