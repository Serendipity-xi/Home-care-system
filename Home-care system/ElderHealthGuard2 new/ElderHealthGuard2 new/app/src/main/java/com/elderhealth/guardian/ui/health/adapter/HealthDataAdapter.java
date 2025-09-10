package com.elderhealth.guardian.ui.health.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.data.model.HealthData;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HealthDataAdapter extends RecyclerView.Adapter<HealthDataAdapter.ViewHolder> {

    // 颜色常量
    private static final int COLOR_NORMAL = Color.BLACK;
    private static final int COLOR_HIGH = Color.RED;
    private static final int COLOR_LOW = Color.BLUE;
    private static final int COLOR_SLEEP_PERIOD = Color.parseColor("#F0F8FF"); // 淡蓝色背景
    private static final int COLOR_GRAY = Color.parseColor("#808080"); // 灰色文字

    // 睡眠质量颜色常量
    private static final int COLOR_SLEEP_EXCELLENT = Color.parseColor("#4CAF50"); // 绿色 - 优
    private static final int COLOR_SLEEP_GOOD = Color.parseColor("#FFC107");     // 黄色 - 良
    private static final int COLOR_SLEEP_POOR = Color.parseColor("#F44336");    // 红色 - 差

    // 健康指标阈值
    private static final int HEART_RATE_MIN = 60;
    private static final int HEART_RATE_MAX = 100;
    private static final int SYSTOLIC_MIN = 90;
    private static final int SYSTOLIC_MAX = 140;
    private static final int DIASTOLIC_MIN = 60;
    private static final int DIASTOLIC_MAX = 90;
    private static final int BLOOD_OXYGEN_MIN = 95;
    private static final float TEMPERATURE_MIN = 36.0f;
    private static final float TEMPERATURE_MAX = 37.5f;

    // 睡眠时间段常量 (23:00 - 6:00)
    private static final int SLEEP_START_HOUR = 23;
    private static final int SLEEP_END_HOUR = 6;

    private final List<HealthData> dataList = new ArrayList<>();

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_health_data, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HealthData data = dataList.get(position);
        holder.bind(data);
    }

    @Override
    public int getItemCount() {
        return dataList.size();
    }

    public void setData(List<HealthData> newData) {
        int oldSize = dataList.size();
        dataList.clear();
        if (oldSize > 0) {
            notifyItemRangeRemoved(0, oldSize);
        }

        dataList.addAll(newData);
        notifyItemRangeInserted(0, newData.size());
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvHeartRate, tvBloodPressure, tvBloodOxygen,
                tvTemperature, tvSteps, tvSleep;

        ViewHolder(View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvHeartRate = itemView.findViewById(R.id.tv_heart_rate);
            tvBloodPressure = itemView.findViewById(R.id.tv_blood_pressure);
            tvBloodOxygen = itemView.findViewById(R.id.tv_blood_oxygen);
            tvTemperature = itemView.findViewById(R.id.tv_temperature);
            tvSteps = itemView.findViewById(R.id.tv_steps);
            tvSleep = itemView.findViewById(R.id.tv_sleep);
        }

        void bind(HealthData data) {
            Locale locale = Locale.getDefault();

            // 日期格式化
            SimpleDateFormat dateFormatter = new SimpleDateFormat("MM-dd HH:mm", locale);
            tvTime.setText(dateFormatter.format(new Date(data.getTimestamp())));

            // 获取当前数据点的小时
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(data.getTimestamp());
            int hour = cal.get(Calendar.HOUR_OF_DAY);

            // 判断是否在睡眠时间段
            boolean isSleepPeriod = (hour >= SLEEP_START_HOUR) || (hour < SLEEP_END_HOUR);

            // 设置背景色：睡眠时间段使用淡蓝色背景
            if (isSleepPeriod) {
                itemView.setBackgroundColor(COLOR_SLEEP_PERIOD);
            } else {
                itemView.setBackgroundColor(Color.TRANSPARENT);
            }

            // 设置心率值及颜色
            int heartRate = data.getHeartRate();
            tvHeartRate.setText(String.format(locale, "%d bpm", heartRate));
            setColorBasedOnValue(tvHeartRate, heartRate, HEART_RATE_MIN, HEART_RATE_MAX);

            // 设置血压值及颜色
            int systolic = data.getSystolicPressure();
            int diastolic = data.getDiastolicPressure();
            tvBloodPressure.setText(String.format(locale, "%d/%d mmHg", systolic, diastolic));
            setBloodPressureColor(systolic, diastolic);

            // 设置血氧值及颜色
            int bloodOxygen = (int) data.getBloodOxygen();
            tvBloodOxygen.setText(String.format(locale, "%d%%", bloodOxygen));
            setColorBasedOnValue(tvBloodOxygen, bloodOxygen, BLOOD_OXYGEN_MIN, 100);

            // 设置体温值及颜色
            float temperature = data.getTemperature();
            tvTemperature.setText(String.format(locale, "%.1f°C", temperature));
            setColorBasedOnValue(tvTemperature, temperature, TEMPERATURE_MIN, TEMPERATURE_MAX);

            // 设置步数和睡眠质量
            if (isSleepPeriod) {
                // 睡眠时间段：步数强制显示0，灰色文字
                tvSteps.setText("0 步");
                tvSteps.setTextColor(COLOR_GRAY);
            } else {
                // 清醒时间段：正常显示步数
                tvSteps.setText(String.format(locale, "%d 步", data.getSteps()));
                setColorBasedOnValue(tvSteps, data.getSteps(), 0, Integer.MAX_VALUE);
            }

            // 设置睡眠质量显示及颜色（替换原来的睡眠分钟数显示）
            String sleepQuality = data.getSleepQuality();
            tvSleep.setText(sleepQuality);

            // 根据睡眠质量设置不同颜色
            switch (sleepQuality) {
                case "优":
                    tvSleep.setTextColor(COLOR_SLEEP_EXCELLENT);
                    break;
                case "良":
                    tvSleep.setTextColor(COLOR_SLEEP_GOOD);
                    break;
                case "差":
                    tvSleep.setTextColor(COLOR_SLEEP_POOR);
                    break;
                default:
                    tvSleep.setTextColor(COLOR_NORMAL);
            }
        }

        /**
         * 根据值设置文本颜色
         */
        private void setColorBasedOnValue(TextView view, float value, float min, float max) {
            if (value < min) {
                view.setTextColor(COLOR_LOW);
            } else if (value > max) {
                view.setTextColor(COLOR_HIGH);
            } else {
                view.setTextColor(COLOR_NORMAL);
            }
        }

        /**
         * 特殊处理血压颜色
         */
        private void setBloodPressureColor(int systolic, int diastolic) {
            if (systolic < SYSTOLIC_MIN || diastolic < DIASTOLIC_MIN) {
                tvBloodPressure.setTextColor(COLOR_LOW);
            } else if (systolic > SYSTOLIC_MAX || diastolic > DIASTOLIC_MAX) {
                tvBloodPressure.setTextColor(COLOR_HIGH);
            } else {
                tvBloodPressure.setTextColor(COLOR_NORMAL);
            }
        }
    }
}