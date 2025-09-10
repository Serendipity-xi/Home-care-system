package com.elderhealth.guardian.ui.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.data.model.HealthData;
import com.elderhealth.guardian.databinding.FragmentMonthlyReportBinding;
import com.elderhealth.guardian.ui.health.adapter.HealthDataAdapter;
import com.elderhealth.guardian.utils.MockDataGenerator;

import java.util.List;
import java.util.Locale;

public class MonthlyReportFragment extends Fragment {

    private FragmentMonthlyReportBinding binding;
    private HealthDataAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMonthlyReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        loadData();
    }

    private void setupRecyclerView() {
        adapter = new HealthDataAdapter();
        // 修复1: 使用正确的RecyclerView ID (binding.dataRecyclerView)
        binding.dataRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.dataRecyclerView.setAdapter(adapter);
    }

    private void loadData() {
        // 修复2: 使用正确的方法名 (generateHealthDataList)
        List<HealthData> monthlyData = MockDataGenerator.generateHealthDataList(4, true);
        adapter.setData(monthlyData);

        calculateAndDisplaySummary(monthlyData);
    }

    private void calculateAndDisplaySummary(List<HealthData> monthlyData) {
        if (monthlyData == null || monthlyData.isEmpty()) {
            setDefaultSummaryValues();
            return;
        }

        float heartRateSum = 0;
        int sleepMinutesSum = 0; // 修复4: 使用分钟而不是小时
        int stepsSum = 0;

        for (HealthData weekData : monthlyData) {
            // 修复3: 使用正确的方法名 (getHeartRate)
            heartRateSum += weekData.getHeartRate();
            // 修复4: 使用分钟而不是小时 (getSleepMinutes)
            sleepMinutesSum += weekData.getSleepMinutes();
            stepsSum += weekData.getSteps();
        }

        Locale locale = Locale.getDefault();
        float avgHeartRate = heartRateSum / monthlyData.size();
        float avgSleepHours = (float) sleepMinutesSum / monthlyData.size() / 60; // 分钟转小时

        // 修复5: 使用正确的ID (binding.tvAvgHeartRate, binding.tvSleepQuality, binding.tvStepsTotal)
        binding.tvAvgHeartRate.setText(String.format(locale, "%.1f", avgHeartRate));
        binding.tvSleepQuality.setText(String.format(locale, "%.1f小时", avgSleepHours));
        binding.tvStepsTotal.setText(String.format(locale, "%d", stepsSum));
    }

    private void setDefaultSummaryValues() {
        Locale locale = Locale.getDefault();
        binding.tvAvgHeartRate.setText(String.format(locale, "--"));
        binding.tvSleepQuality.setText(String.format(locale, "--小时"));
        binding.tvStepsTotal.setText(String.format(locale, "--"));
    }
}