package com.example.fitnessapp.Adapter;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.fitnessapp.Entity.SportAction;
import com.example.fitnessapp.R;
import com.example.fitnessapp.ServerConfig;

import java.util.List;

public class ActionAdapter extends RecyclerView.Adapter<ActionAdapter.ViewHolder> {
    private Context context;
    private List<SportAction> actionList;

    public ActionAdapter(Context context, List<SportAction> actionList) {
        this.context = context;
        this.actionList = actionList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_action, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SportAction action = actionList.get(position);

        holder.tvName.setText(action.getActionName());

        holder.tvDesc.setText(action.getActionDesc());
        holder.tvDesc.setMaxLines(3);
        holder.tvDesc.setEllipsize(TextUtils.TruncateAt.END);

        holder.tvDesc.setOnClickListener(v -> {
            if (holder.tvDesc.getMaxLines() == 3) {
                holder.tvDesc.setMaxLines(Integer.MAX_VALUE);
                holder.tvDesc.setEllipsize(null);
            } else {
                holder.tvDesc.setMaxLines(3);
                holder.tvDesc.setEllipsize(TextUtils.TruncateAt.END);
            }
        });

        String correctedUrl = ServerConfig.normalizeMediaUrl(action.getActionImg());

        Glide.with(context)
                .asGif()
                .load(correctedUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_close_clear_cancel)
                .into(holder.ivImg);
    }

    @Override
    public int getItemCount() {
        return actionList != null ? actionList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImg;
        TextView tvName;
        TextView tvDesc;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImg = itemView.findViewById(R.id.iv_action_img);
            tvName = itemView.findViewById(R.id.tv_action_name);
            tvDesc = itemView.findViewById(R.id.tv_action_desc);
        }
    }
}
