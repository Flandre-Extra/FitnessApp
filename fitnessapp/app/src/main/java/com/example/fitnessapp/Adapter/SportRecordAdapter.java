package com.example.fitnessapp.Adapter;

import android.app.AlertDialog;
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
import com.example.fitnessapp.Entity.SportRecord;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SportRecordAdapter extends RecyclerView.Adapter<SportRecordAdapter.ViewHolder> {
    private final Context context;
    private final List<SportRecord> recordList;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    private OnDataChangeListener listener;

    public interface OnDataChangeListener {
        void onDataChanged();
    }

    public SportRecordAdapter(Context context, List<SportRecord> recordList) {
        this.context = context;
        this.recordList = recordList;
    }

    public void setOnDataChangeListener(OnDataChangeListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_sport_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SportRecord record = recordList.get(position);

        holder.tvSportType.setText(record.getSportType());
        holder.tvDuration.setText(record.getDuration() + "分钟");
        holder.tvCalorie.setText(record.getCalorie() + "大卡");
        holder.tvSportDate.setText(record.getSportDate() != null ? dateFormat.format(record.getSportDate()) : "");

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

    private void showEditDialog(SportRecord record) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("编辑运动记录");

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_sport_record, null);
        final EditText etSportType = dialogView.findViewById(R.id.et_sport_type);
        final EditText etDuration = dialogView.findViewById(R.id.et_duration);
        final EditText etCalorie = dialogView.findViewById(R.id.et_calorie);
        final EditText etSportDate = dialogView.findViewById(R.id.et_sport_date);
        final EditText etRemark = dialogView.findViewById(R.id.et_remark);

        etSportType.setText(record.getSportType());
        etDuration.setText(String.valueOf(record.getDuration()));
        etCalorie.setText(String.valueOf(record.getCalorie()));
        etSportDate.setText(record.getSportDate() != null ? dateFormat.format(record.getSportDate()) : "");
        etRemark.setText(record.getRemark() != null ? record.getRemark() : "");

        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String sportType = etSportType.getText().toString().trim();
            String durationStr = etDuration.getText().toString().trim();
            String calorieStr = etCalorie.getText().toString().trim();
            String sportDate = etSportDate.getText().toString().trim();
            String remark = etRemark.getText().toString().trim();

            if (sportType.isEmpty() || durationStr.isEmpty() || calorieStr.isEmpty() || sportDate.isEmpty()) {
                Toast.makeText(context, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int duration = Integer.parseInt(durationStr);
                int calorie = Integer.parseInt(calorieStr);
                updateSportRecord(record.getRecordId(), sportType, duration, calorie, sportDate, remark);
            } catch (NumberFormatException e) {
                Toast.makeText(context, "时长和卡路里必须是数字", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void updateSportRecord(int recordId, String sportType, int duration, int calorie, String sportDate, String remark) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.updateSportRecord(recordId, sportType, duration, calorie, sportDate, remark);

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

    private void showDeleteDialog(SportRecord record, int position) {
        new AlertDialog.Builder(context)
                .setTitle("确认删除")
                .setMessage("确定要删除这条运动记录吗？")
                .setPositiveButton("删除", (dialog, which) -> deleteSportRecord(record.getRecordId(), position))
                .setNegativeButton("取消", null)
                .show();
    }

    private void deleteSportRecord(int recordId, int position) {
        ApiService apiService = RetrofitClient.getApiService(context);
        Call<Map<String, Object>> call = apiService.deleteSportRecord(recordId);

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
        if (targetIndex < 0
                || targetIndex >= recordList.size()
                || recordList.get(targetIndex).getRecordId() == null
                || recordList.get(targetIndex).getRecordId() != recordId) {
            targetIndex = -1;
            for (int i = 0; i < recordList.size(); i++) {
                Integer currentRecordId = recordList.get(i).getRecordId();
                if (currentRecordId != null && currentRecordId == recordId) {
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
        TextView tvSportType;
        TextView tvDuration;
        TextView tvCalorie;
        TextView tvSportDate;
        TextView tvRemark;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSportType = itemView.findViewById(R.id.tv_sport_type);
            tvDuration = itemView.findViewById(R.id.tv_duration);
            tvCalorie = itemView.findViewById(R.id.tv_calorie);
            tvSportDate = itemView.findViewById(R.id.tv_sport_date);
            tvRemark = itemView.findViewById(R.id.tv_remark);
        }
    }
}
