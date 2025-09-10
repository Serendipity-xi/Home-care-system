package com.elderhealth.guardian.ui.report;

import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.databinding.FragmentDailyReportBinding;
import com.elderhealth.guardian.data.model.HealthData;
import com.elderhealth.guardian.ui.health.adapter.HealthDataAdapter;
import com.elderhealth.guardian.utils.MockDataGenerator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DailyReportFragment extends Fragment {

    private FragmentDailyReportBinding binding;
    private HealthDataAdapter adapter;
    private Handler dateUpdateHandler;
    private final Runnable dateUpdateRunnable = new Runnable() {
        @Override
        public void run() {
            updateDate();
            dateUpdateHandler.postDelayed(this, 1000);
        }
    };

    // 日期格式
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy年MM月dd日 HH:mm:ss", Locale.getDefault());

    // 统计卡片视图
    private final View[] summaryCards = new View[5];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDailyReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 修复1: 使用正确的ID binding.textTitle
        binding.textTitle.setText(R.string.daily_health_report_title);

        // 修复2: 使用正确的ID binding.textDateRange
        binding.textDateRange.setVisibility(View.GONE);

        updateDate();
        setupSummaryCards();
        setupDataList();
        loadData();
    }

    /**
     * 设置统计卡片布局
     */
    private void setupSummaryCards() {
        // 修复3: 使用正确的容器ID binding.cardContainer
        binding.cardContainer.removeAllViews();

        // 创建卡片数组
        summaryCards[0] = createSummaryCard(
                R.string.avg_heart_rate,
                getString(R.string.default_value),
                R.drawable.ic_heart_rate
        );

        summaryCards[1] = createSummaryCard(
                R.string.max_heart_rate,
                getString(R.string.default_value),
                R.drawable.ic_heart_rate_max
        );

        summaryCards[2] = createSummaryCard(
                R.string.min_heart_rate,
                getString(R.string.default_value),
                R.drawable.ic_heart_rate_min
        );

        summaryCards[3] = createSummaryCard(
                R.string.total_steps,
                getString(R.string.default_value),
                R.drawable.ic_steps
        );

        summaryCards[4] = createSummaryCard(
                R.string.sleep_duration,
                getString(R.string.default_value),
                R.drawable.ic_sleep
        );

        // 修复4: 使用正确的容器ID binding.cardContainer
        for (View card : summaryCards) {
            binding.cardContainer.addView(card);
        }
    }

    /**
     * 创建单个统计卡片
     */
    private View createSummaryCard(int titleRes, String valueText, int iconRes) {
        // 修复5: 使用正确的容器ID binding.cardContainer
        View cardView = LayoutInflater.from(requireContext())
                .inflate(R.layout.summary_card_item, binding.cardContainer, false);

        TextView title = cardView.findViewById(R.id.summary_title);
        TextView value = cardView.findViewById(R.id.summary_value);
        ImageView icon = cardView.findViewById(R.id.summary_icon);

        title.setText(titleRes);
        value.setText(valueText);
        icon.setImageResource(iconRes);

        return cardView;
    }

    private void setupDataList() {
        adapter = new HealthDataAdapter();

        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext()) {
            @Override
            public RecyclerView.LayoutParams generateDefaultLayoutParams() {
                return new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
            }
        };

        binding.dataList.setLayoutManager(layoutManager);
        binding.dataList.setAdapter(adapter);
        binding.dataList.addItemDecoration(
                new DividerItemDecoration(requireContext(), layoutManager.getOrientation())
        );
    }

    private void loadData() {
        List<HealthData> dataList = MockDataGenerator.generateHealthDataList(24, true);

        if (adapter != null) {
            adapter.setData(dataList);
        }

        updateDate();
        calculateAndDisplaySummary(dataList);
    }

    private void calculateAndDisplaySummary(List<HealthData> dataList) {
        if (dataList == null || dataList.isEmpty()) {
            setDefaultSummaryValues();
            return;
        }

        float heartRateSum = 0;
        int stepsTotal = 0;
        int sleepDuration = 0;

        for (HealthData data : dataList) {
            heartRateSum += data.getHeartRate();
            stepsTotal += data.getSteps();
            sleepDuration += data.getSleepMinutes();
        }

        float avgHeartRate = heartRateSum / dataList.size();
        Locale locale = Locale.getDefault();

        int minHeartRate = Integer.MAX_VALUE;
        int maxHeartRate = Integer.MIN_VALUE;

        for (HealthData data : dataList) {
            int hr = data.getHeartRate();
            if (hr < minHeartRate) minHeartRate = hr;
            if (hr > maxHeartRate) maxHeartRate = hr;
        }

        // 直接更新卡片值
        updateSummaryCard(0, String.format(locale, "%.1f bpm", avgHeartRate));
        updateSummaryCard(3, String.format(locale, "%d", stepsTotal));
        updateSummaryCard(4, String.format(locale, "%d小时%d分钟", sleepDuration / 60, sleepDuration % 60));
        updateSummaryCard(1, String.format(locale, "%d bpm", maxHeartRate));
        updateSummaryCard(2, String.format(locale, "%d bpm", minHeartRate));
    }

    private void setDefaultSummaryValues() {
        for (int i = 0; i < summaryCards.length; i++) {
            updateSummaryCard(i, "--");
        }
    }

    /**
     * 更新统计卡片的值
     */
    private void updateSummaryCard(int cardIndex, String valueText) {
        if (summaryCards[cardIndex] != null) {
            TextView value = summaryCards[cardIndex].findViewById(R.id.summary_value);
            value.setText(valueText);
        }
    }

    /**
     * 更新日期显示
     */
    private void updateDate() {
        if (getActivity() != null && binding != null) {
            String currentDate = dateFormat.format(new Date());
            // 使用正确的日期视图ID
            binding.tvCurrentDate.setText(String.format(Locale.getDefault(),
                    getString(R.string.current_date),
                    currentDate));
        }
    }

    private void startDateUpdates() {
        if (dateUpdateHandler == null) {
            dateUpdateHandler = new Handler();
        }
        dateUpdateHandler.removeCallbacks(dateUpdateRunnable);
        dateUpdateHandler.post(dateUpdateRunnable);
    }

    private void stopDateUpdates() {
        if (dateUpdateHandler != null) {
            dateUpdateHandler.removeCallbacks(dateUpdateRunnable);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        startDateUpdates();
        updateDate();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopDateUpdates();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopDateUpdates();
        binding = null;
    }
}