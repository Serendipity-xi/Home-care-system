package com.elderhealth.guardian.ui.health;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.data.model.HealthData;
import com.elderhealth.guardian.databinding.FragmentHealthBinding;
import com.elderhealth.guardian.ui.health.adapter.HealthDataAdapter;
import com.elderhealth.guardian.utils.MockDataGenerator;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class HealthFragment extends BaseFragment<FragmentHealthBinding> {

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private String currentDataType = "heartRate";
    private HealthDataAdapter healthDataAdapter;

    // 睡眠时间段常量 (23:00 - 6:00)
    private static final int SLEEP_START_HOUR = 23;
    private static final int SLEEP_END_HOUR = 6;

    // 随机数生成器
    private final Random random = new Random();

    @Override
    protected FragmentHealthBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentHealthBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        setupChart();
        setupTabs();
        setupDataList();
    }

    private void setupDataList() {
        healthDataAdapter = new HealthDataAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(healthDataAdapter);
    }

    @Override
    protected void initData() {
        loadHealthData("heartRate");
    }

    @Override
    protected void initListeners() {
        // Tab切换监听 - 简化为lambda表达式
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0: loadHealthData("heartRate"); break;
                    case 1: loadHealthData("bloodPressure"); break;
                    case 2: loadHealthData("bloodOxygen"); break;
                    case 3: loadHealthData("temperature"); break;
                    case 4: loadHealthData("steps"); break;
                    case 5: loadHealthData("sleep"); break;
                }
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // 时间范围选择 - 简化检查逻辑
        binding.chipToday.setOnClickListener(v -> {
            binding.chipToday.setChecked(true);
            binding.chipWeek.setChecked(false);
            binding.chipMonth.setChecked(false);
            loadHealthData(currentDataType);
        });

        binding.chipWeek.setOnClickListener(v -> {
            binding.chipToday.setChecked(false);
            binding.chipWeek.setChecked(true);
            binding.chipMonth.setChecked(false);
            loadHealthData(currentDataType);
        });

        binding.chipMonth.setOnClickListener(v -> {
            binding.chipToday.setChecked(false);
            binding.chipWeek.setChecked(false);
            binding.chipMonth.setChecked(true);
            loadHealthData(currentDataType);
        });
    }

    private void setupChart() {
        binding.lineChart.getDescription().setEnabled(false);
        binding.lineChart.setTouchEnabled(true);
        binding.lineChart.setDragEnabled(true);
        binding.lineChart.setScaleEnabled(true);
        binding.lineChart.setPinchZoom(true);
        binding.lineChart.setDrawGridBackground(false);
        binding.lineChart.setNoDataText("加载数据中...");
        binding.lineChart.setNoDataTextColor(Color.GRAY);

        // X轴设置
        XAxis xAxis = binding.lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return dateFormat.format(new Date((long) value));
            }
        });

        // Y轴设置
        YAxis leftAxis = binding.lineChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        binding.lineChart.getAxisRight().setEnabled(false);
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("心率"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("血压"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("血氧"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("体温"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("步数"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("睡眠"));
    }

    private void loadHealthData(String dataType) {
        currentDataType = dataType;

        new Thread(() -> {
            // 根据选择的时间范围确定数据量
            int dataCount = binding.chipWeek.isChecked() ? 7 :
                    binding.chipMonth.isChecked() ? 30 : 24;

            boolean includeDetails = dataType.equals("sleep") || dataType.equals("steps");
            List<HealthData> dataList = MockDataGenerator.generateHealthDataList(dataCount, includeDetails);

            // 特殊处理步数和睡眠数据 - 确保符合现实逻辑
            if (binding.chipToday.isChecked()) {
                if (dataType.equals("steps") || dataType.equals("sleep")) {
                    processStepsAndSleepData(dataList, dataType);
                }
            }

            requireActivity().runOnUiThread(() -> {
                if (isAdded() && binding != null) {
                    updateChart(dataList, dataType);
                    updateStatistics(dataList, dataType);
                    updateDataList(dataList);
                }
            });
        }).start();
    }

    /**
     * 处理步数和睡眠数据，确保它们符合现实逻辑
     * - 在睡眠时间段步数为0
     * - 在清醒时间段睡眠时间保持不变
     * - 步数在白天单调递增
     * - 睡眠时间在睡眠时间段单调递增（已移除，不再需要）
     */
    private void processStepsAndSleepData(List<HealthData> dataList, String dataType) {
        if (dataList == null || dataList.isEmpty()) return;

        // 按时间戳排序（从旧到新）
        dataList.sort(Comparator.comparingLong(HealthData::getTimestamp));

        // 步数累计值（用于单调递增）
        int cumulativeSteps = 0;
        // 是否处于睡眠周期
        boolean isSleepPeriod = false;

        for (HealthData data : dataList) {
            // 获取当前数据点的小时
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(data.getTimestamp());
            int hour = cal.get(Calendar.HOUR_OF_DAY);

            // 判断是否在睡眠时间段
            isSleepPeriod = hour >= SLEEP_START_HOUR || hour < SLEEP_END_HOUR;

            if (dataType.equals("steps")) {
                if (isSleepPeriod) {
                    // 睡眠时间段步数为0
                    data.setSteps(0);
                } else {
                    // 清醒时间段：步数单调递增
                    cumulativeSteps += 100 + random.nextInt(500); // 每个时间段增加100-600步
                    data.setSteps(cumulativeSteps);
                }
            }
            // 睡眠分钟数处理已移除，不再需要累加计算
        }
    }

    private void updateDataList(List<HealthData> dataList) {
        healthDataAdapter.setData(dataList);
    }

    private void updateChart(List<HealthData> dataList, String dataType) {
        if (dataList == null || dataList.isEmpty()) {
            binding.lineChart.clear();
            binding.lineChart.setNoDataText("无可用数据");
            binding.lineChart.invalidate();
            return;
        }

        dataList.sort(Comparator.comparingLong(HealthData::getTimestamp));
        List<Entry> entries = new ArrayList<>();

        // 获取Y轴实例（在所有情况下都需要）
        YAxis leftAxis = binding.lineChart.getAxisLeft();

        // 使用时间戳作为x轴值
        for (HealthData data : dataList) {
            float xValue = data.getTimestamp();
            float yValue = getValueFromData(data, dataType);

            // 特殊处理睡眠数据：清醒时间段设为0
            if ("sleep".equals(dataType)) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(data.getTimestamp());
                int hour = cal.get(Calendar.HOUR_OF_DAY);
                boolean isSleepPeriod = hour >= SLEEP_START_HOUR || hour < SLEEP_END_HOUR;

                if (!isSleepPeriod) {
                    yValue = 0; // 清醒时间段睡眠显示为0
                }
            }

            entries.add(new Entry(xValue, yValue));
        }

        // 创建数据集
        LineDataSet dataSet = new LineDataSet(entries, getDataLabel(dataType));
        dataSet.setColor(getDataColor(dataType));
        dataSet.setCircleColor(getDataColor(dataType));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(3f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(9f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(getDataColor(dataType));
        dataSet.setFillAlpha(50);

        LineData lineData = new LineData(dataSet);
        binding.lineChart.setData(lineData);

        // 特殊处理睡眠数据的Y轴标签和范围
        if ("sleep".equals(dataType)) {
            leftAxis.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (value == 0) return "清醒";
                    if (value < 61) return "浅度睡眠";
                    if (value < 91) return "中度睡眠";
                    if (value < 121) return "深度睡眠";
                    return "睡眠状态极好";
                }
            });

            // 设置睡眠数据专用Y轴范围
            leftAxis.setAxisMinimum(0);
            leftAxis.setAxisMaximum(200);
            leftAxis.setGranularity(30f);
        } else {
            // 非睡眠数据：重置Y轴为自动范围
            leftAxis.resetAxisMinimum();
            leftAxis.resetAxisMaximum();
            leftAxis.setGranularity(1f); // 恢复默认粒度
            leftAxis.setValueFormatter(null); // 清除睡眠格式
        }

        binding.lineChart.invalidate();
    }

    private void updateStatistics(List<HealthData> dataList, String dataType) {
        if (dataList == null || dataList.isEmpty()) {
            binding.tvAvgValue.setText("--");
            binding.tvMaxValue.setText("--");
            binding.tvMinValue.setText("--");
            binding.tvCurrentValue.setText("--");
            return;
        }

        float sum = 0;
        float max = Float.MIN_VALUE;
        float min = Float.MAX_VALUE;

        for (HealthData data : dataList) {
            float value = getValueFromData(data, dataType);
            sum += value;
            if (value > max) max = value;
            if (value < min) min = value;
        }

        float avg = sum / dataList.size();
        Locale locale = Locale.getDefault();

        binding.tvAvgValue.setText(String.format(locale, "%.1f", avg));
        binding.tvMaxValue.setText(String.format(locale, "%.1f", max));
        binding.tvMinValue.setText(String.format(locale, "%.1f", min));

        // FIX 4: 使用最新的数据作为当前值（数组中的最后一个）
        binding.tvCurrentValue.setText(String.format(locale, "%.1f",
                getValueFromData(dataList.get(dataList.size() - 1), dataType)));
    }

    private float getValueFromData(HealthData data, String dataType) {
        switch (dataType) {
            case "heartRate": return data.getHeartRate();
            case "bloodPressure": return data.getSystolicPressure();
            case "bloodOxygen": return data.getBloodOxygen();
            case "temperature": return data.getTemperature();
            case "steps": return data.getSteps();
            case "sleep": return data.getSleepMinutes();
            default: return 0;
        }
    }

    private String getDataLabel(String dataType) {
        switch (dataType) {
            case "heartRate": return "心率 (次/分)";
            case "bloodPressure": return "收缩压 (mmHg)";
            case "bloodOxygen": return "血氧 (%)";
            case "temperature": return "体温 (°C)";
            case "steps": return "步数 (步)";
            case "sleep": return "睡眠质量 (0-180)";
            default: return "";
        }
    }

    private int getDataColor(String dataType) {
        switch (dataType) {
            case "heartRate": return Color.parseColor("#E91E63");
            case "bloodPressure": return Color.parseColor("#9C27B0");
            case "bloodOxygen": return Color.parseColor("#3F51B5");
            case "temperature": return Color.parseColor("#795548");
            case "steps": return Color.parseColor("#4CAF50");
            case "sleep": return Color.parseColor("#FF9800");
            default: return Color.BLACK;
        }
    }
}