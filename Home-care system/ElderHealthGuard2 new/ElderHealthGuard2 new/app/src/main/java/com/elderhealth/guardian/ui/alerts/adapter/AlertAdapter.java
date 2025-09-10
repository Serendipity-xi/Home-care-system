package com.elderhealth.guardian.ui.alerts.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.elderhealth.guardian.data.model.Alert;
import com.elderhealth.guardian.databinding.ItemAlertBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertViewHolder> {

    private final  List<Alert> alerts;
    private final  OnAlertClickListener listener;
    private final  SimpleDateFormat dateFormat = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());

    public interface OnAlertClickListener {
        void onAlertClick(Alert alert);
        void onEmergencyCall(Alert alert);
        void onMarkHandled(Alert alert);
    }

    public AlertAdapter(List<Alert> alerts, OnAlertClickListener listener) {
        this.alerts = alerts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAlertBinding binding = ItemAlertBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new AlertViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        Alert alert = alerts.get(position);
        holder.bind(alert);
    }

    @Override
    public int getItemCount() {
        return alerts.size();
    }

    class AlertViewHolder extends RecyclerView.ViewHolder {
        private final ItemAlertBinding binding;

        AlertViewHolder(ItemAlertBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Alert alert) {
            // 设置告警级别图标和颜色
            binding.ivAlertLevel.setColorFilter(Color.parseColor(alert.getLevel().getColor()));

            // 设置标题和消息
            binding.tvTitle.setText(alert.getTitle());
            binding.tvMessage.setText(alert.getMessage());

            // 设置时间
            binding.tvTime.setText(dateFormat.format(new Date(alert.getTimestamp())));

            // 设置类型标签
            binding.tvType.setText(alert.getType().getDescription());

            // 设置已读/未读状态
            if (!alert.isRead()) {
                binding.getRoot().setBackgroundColor(Color.parseColor("#FFF3E0"));
            } else {
                binding.getRoot().setBackgroundColor(Color.WHITE);
            }

            // 设置处理状态
            if (alert.isHandled()) {
                binding.btnHandle.setText("已处理");
                binding.btnHandle.setEnabled(false);
            } else {
                binding.btnHandle.setText("标记处理");
                binding.btnHandle.setEnabled(true);
            }

            // 紧急呼叫按钮显示逻辑
            if (alert.getLevel() == Alert.AlertLevel.CRITICAL) {
                binding.btnEmergencyCall.setVisibility(View.VISIBLE);
            } else {
                binding.btnEmergencyCall.setVisibility(View.GONE);
            }

            // 点击事件
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAlertClick(alert);
                }
            });

            binding.btnEmergencyCall.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEmergencyCall(alert);
                }
            });

            binding.btnHandle.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMarkHandled(alert);
                }
            });
        }
    }
}