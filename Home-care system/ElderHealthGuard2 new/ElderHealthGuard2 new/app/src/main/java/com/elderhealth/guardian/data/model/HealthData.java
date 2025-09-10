package com.elderhealth.guardian.data.model;

import java.util.Locale;

public class HealthData {
    private long timestamp;
    private float weight;           // 体重 kg
    private int heartRate;          // 心率 次/分钟
    private int systolicPressure;   // 收缩压
    private int diastolicPressure;  // 舒张压
    private float bloodOxygen;      // 血氧饱和度 %
    private float temperature;      // 体温 ℃
    private int steps;              // 步数
    private int sleepMinutes;       // 睡眠时长 分钟
    private String sleepQuality;    // 睡眠质量：优/良/差
    // 新增：睡眠质量指数 (0-100)
    private float sleepQualityIndex;

    // 构造方法
    public HealthData() {
        this.timestamp = System.currentTimeMillis();
    }

    // Getter 和 Setter
    public float getSleepQualityIndex() {
        return sleepQualityIndex;
    }

    public void setSleepQualityIndex(float sleepQualityIndex) {
        this.sleepQualityIndex = sleepQualityIndex;
    }
    // Getters and Setters
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public float getWeight() { return weight; }
    public void setWeight(float weight) { this.weight = weight; }

    public int getHeartRate() { return heartRate; }
    public void setHeartRate(int heartRate) { this.heartRate = heartRate; }

    public int getSystolicPressure() { return systolicPressure; }
    public void setSystolicPressure(int systolicPressure) { this.systolicPressure = systolicPressure; }

    public int getDiastolicPressure() { return diastolicPressure; }
    public void setDiastolicPressure(int diastolicPressure) { this.diastolicPressure = diastolicPressure; }

    public float getBloodOxygen() { return bloodOxygen; }
    public void setBloodOxygen(float bloodOxygen) { this.bloodOxygen = bloodOxygen; }

    public float getTemperature() { return temperature; }
    public void setTemperature(float temperature) { this.temperature = temperature; }

    public int getSteps() { return steps; }
    public void setSteps(int steps) { this.steps = steps; }

    public int getSleepMinutes() { return sleepMinutes; }
    public void setSleepMinutes(int sleepMinutes) { this.sleepMinutes = sleepMinutes; }

    public String getSleepQuality() { return sleepQuality; }
    public void setSleepQuality(String sleepQuality) { this.sleepQuality = sleepQuality; }

    // 健康指标评估方法
    public boolean isBloodPressureNormal() {
        return systolicPressure >= 90 && systolicPressure <= 140
                && diastolicPressure >= 60 && diastolicPressure <= 90;
    }

    public boolean isHeartRateNormal() {
        return heartRate >= 60 && heartRate <= 110;
    }

    public boolean isBloodOxygenNormal() {
        return bloodOxygen >= 95;
    }

    // 体温是否正常 (正常范围: 36.0°C - 37.5°C)
    public boolean isTemperatureNormal() {
        return temperature >= 36.0f && temperature <= 37.5f;
    }

    // 睡眠是否充足 (根据WHO标准，老年人每天应睡7-8小时)
    public boolean isSleepSufficient() {
        int sleepHours = sleepMinutes / 60;
        return sleepHours >= 7 && sleepHours <= 9;
    }

    // 健康指标带单位格式化方法
    public String getHeartRateWithUnit() {
        return heartRate + " bpm";
    }

    public String getBloodPressureWithUnit() {
        return systolicPressure + "/" + diastolicPressure + " mmHg";
    }

    public String getBloodOxygenWithUnit() {
        return String.format(Locale.getDefault(), "%.1f%%", bloodOxygen);
    }

    public String getTemperatureWithUnit() {
        return String.format(Locale.getDefault(), "%.1f°C", temperature);
    }

    public String getWeightWithUnit() {
        return String.format(Locale.getDefault(), "%.1f kg", weight);
    }

    public String getStepsWithUnit() {
        return String.format(Locale.getDefault(), "%,d 步", steps);
    }

    // 睡眠时间格式化（分钟→小时+分钟）
    public String getFormattedSleepTime() {
        int hours = sleepMinutes / 60;
        int minutes = sleepMinutes % 60;

        if (hours > 0 && minutes > 0) {
            return String.format(Locale.getDefault(), "%d小时%d分钟", hours, minutes);
        } else if (hours > 0) {
            return String.format(Locale.getDefault(), "%d小时", hours);
        } else {
            return String.format(Locale.getDefault(), "%d分钟", minutes);
        }
    }

    // 健康评分计算（简易版）
    public int calculateHealthScore() {
        int score = 0;

        // 血压评分（0-30分）
        if (isBloodPressureNormal()) score += 30;
        else if (systolicPressure <= 180 && diastolicPressure <= 100) score += 20;
        else score += 10;

        // 心率评分（0-20分）
        if (isHeartRateNormal()) score += 20;
        else if (heartRate >= 50 && heartRate <= 110) score += 15;
        else score += 5;

        // 血氧评分（0-15分）
        if (isBloodOxygenNormal()) score += 15;
        else if (bloodOxygen >= 90) score += 10;
        else score += 5;

        // 睡眠评分（0-20分）
        if (isSleepSufficient()) {
            if ("优".equals(sleepQuality)) score += 20;
            else if ("良".equals(sleepQuality)) score += 15;
            else score += 10;
        } else {
            score += 5;
        }

        // 活动评分（0-15分）
        if (steps >= 8000) score += 15;
        else if (steps >= 5000) score += 10;
        else if (steps >= 3000) score += 5;

        return Math.min(score, 100); // 确保不超过100分
    }
}