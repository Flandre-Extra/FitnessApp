package com.example.fitnessapp.Adapter;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.Entity.StepRecord;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StepRecordAdapter extends RecyclerView.Adapter<StepRecordAdapter.ViewHolder> {
    private final Context context;
    private final List<StepRecord> recordList;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    private OnDataChangeListener listener;

    public interface OnDataChangeListener {
        void onDataChanged();
    }

    public StepRecordAdapter(Context context, List<StepRecord> recordList) {
        this.context = context;
        this.recordList = recordList;
    }

    public void setOnDataChangeListener(OnDataChangeListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_step_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StepRecord record = recordList.get(position);

        holder.tvStepCount.setText(record.getStepCount() + " 步");
        holder.tvCalorie.setText(record.getCalorie() + " 大卡");
        holder.tvRecordDate.setText(record.getRecordDate() != null ? dateFormat.format(record.getRecordDate()) : "");

        if (record.getRemark() != null && !record.getRemark().isEmpty()) {
            holder.tvRemark.setVisibility(View.VISIBLE);
            holder.tvRemark.setText(record.getRemark());
        } else {
            holder.tvRemark.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> showEditDialog(record));
        holder.itemView.setOnLongClickListener(v -> {
            int adapterPosition = holder.getAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                showDeleteDialog(record, adapterPosition);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return recordList.size();
    }

    private void showEditDialog(StepRecord record) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("编辑步数记录");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_step_record, null);
        final EditText etStepCount = dialogView.findViewById(R.id.et_step_count);
        final EditText etCalorie = dialogView.findViewById(R.id.et_calorie);
        final EditText etRecordDate = dialogView.findViewById(R.id.et_record_date);
        final EditText etRemark = dialogView.findViewById(R.id.et_remark);

        etStepCount.setText(String.valueOf(record.getStepCount()));
        etCalorie.setText(String.valueOf(record.getCalorie()));
        etRecordDate.setText(record.getRecordDate() != null ? dateFormat.format(record.getRecordDate()) : "");
        etRemark.setText(record.getRemark() != null ? record.getRemark() : "");

        etRecordDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            if (record.getRecordDate() != null) {
                calendar.setTime(record.getRecordDate());
            }
            new DatePickerDialog(
                    context,
                    (view, year, month, dayOfMonth) -> {
                        calendar.set(year, month, dayOfMonth);
                        etRecordDate.setText(dateFormat.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String stepCountStr = etStepCount.getText().toString().trim();
            String calorieStr = etCalorie.getText().toString().trim();
            String recordDate = etRecordDate.getText().toString().trim();
            String remark = etRemark.getText().toString().trim();

            if (stepCountStr.isEmpty() || calorieStr.isEmpty() || recordDate.isEmpty()) {
                Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int stepCount = Integer.parseInt(stepCountStr);
                int calorie = Integer.parseInt(calorieStr);
                if (stepCount <= 0) {
                    Toast.makeText(context, "步数必须大于0", Toast.LENGTH_SHORT).show();
                    return;
                }
                updateStepRecord(record.getStepId(), stepCount, calorie, recordDate, remark);
            } catch (NumberFormatException e) {
                Toast.makeText(context, "步数和卡路里必须是数字", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void updateStepRecord(int recordId, int stepCount, int calorie, String recordDate, String remark) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.updateStepRecord(recordId, stepCount, calorie, recordDate, remark);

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

    private void showDeleteDialog(StepRecord record, int position) {
        new AlertDialog.Builder(context)
                .setTitle("确认删除")
                .setMessage("确定要删除这条步数记录吗？")
                .setPositiveButton("删除", (dialog, which) -> deleteStepRecord(record.getStepId(), position))
                .setNegativeButton("取消", null)
                .show();
    }

    private void deleteStepRecord(int recordId, int position) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.deleteStepRecord(recordId);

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
                    removeLocalRecord(recordId, position);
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

    private void removeLocalRecord(int recordId, int position) {
        int targetIndex = position;
        if (targetIndex < 0 || targetIndex >= recordList.size() || recordList.get(targetIndex).getStepId() == null || recordList.get(targetIndex).getStepId() != recordId) {
            targetIndex = -1;
            for (int i = 0; i < recordList.size(); i++) {
                Integer stepId = recordList.get(i).getStepId();
                if (stepId != null && stepId == recordId) {
                    targetIndex = i;
                    break;
                }
            }
        }

        if (targetIndex >= 0 && targetIndex < recordList.size()) {
            recordList.remove(targetIndex);
            notifyItemRemoved(targetIndex);
            notifyItemRangeChanged(targetIndex, recordList.size() - targetIndex);
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStepCount;
        TextView tvCalorie;
        TextView tvRecordDate;
        TextView tvRemark;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStepCount = itemView.findViewById(R.id.tv_step_count);
            tvCalorie = itemView.findViewById(R.id.tv_calorie);
            tvRecordDate = itemView.findViewById(R.id.tv_record_date);
            tvRemark = itemView.findViewById(R.id.tv_remark);
        }
    }
}
