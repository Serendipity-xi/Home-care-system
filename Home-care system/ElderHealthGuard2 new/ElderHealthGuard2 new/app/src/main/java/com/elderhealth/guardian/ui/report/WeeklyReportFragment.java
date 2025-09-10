package com.elderhealth.guardian.ui.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.databinding.FragmentWeeklyReportBinding;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class WeeklyReportFragment extends Fragment {

    private FragmentWeeklyReportBinding binding;
    private MaterialDatePicker<Long> datePicker;
    private final SimpleDateFormat weekFormat = new SimpleDateFormat("MM/dd", Locale.getDefault());
    private final SimpleDateFormat rangeFormat = new SimpleDateFormat("MM/dd - MM/dd", Locale.getDefault());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWeeklyReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 初始化周选择器
        setupDatePicker();

        // 设置周选择按钮点击事件
        binding.selectWeekButton.setOnClickListener(v -> {
            if (datePicker != null) {
                datePicker.show(getParentFragmentManager(), "WEEK_PICKER");
            }
        });

        // 设置默认周范围（当前周）
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        updateWeekRange(calendar);
    }

    /**
     * 设置周选择器
     */
    private void setupDatePicker() {
        // 创建日期选择约束
        CalendarConstraints.Builder constraintsBuilder = new CalendarConstraints.Builder()
                .setStart(System.currentTimeMillis() - 1000L * 60 * 60 * 24 * 90) // 90天前
                .setEnd(System.currentTimeMillis()) // 到今天
                .setValidator(DateValidatorPointForward.now()); // 只能选择今天及之前的日期

        // 构建日期选择器
        datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("选择周")
                .setCalendarConstraints(constraintsBuilder.build())
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds()) // 默认选择今天
                .build();

        // 设置选择器选中监听
        datePicker.addOnPositiveButtonClickListener(selection -> {
            Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            calendar.setTimeInMillis(selection);
            updateWeekRange(calendar);
        });
    }

    /**
     * 更新周范围显示
     */
    private void updateWeekRange(Calendar selectedDate) {
        // 计算周起始日（周一）
        Calendar start = (Calendar) selectedDate.clone();
        start.setFirstDayOfWeek(Calendar.MONDAY);
        start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        // 计算周结束日（周日）
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_WEEK, 6);

        // 格式化周范围
        String rangeText = rangeFormat.format(start.getTime())
                .replace("-", weekFormat.format(start.getTime()) + " - " + weekFormat.format(end.getTime()));

        // 更新UI显示
        binding.weekRangeText.setText(rangeText);

        // 更新每日按钮标签
        updateDayButtons(start);

        // 加载周数据
        loadWeeklyData(start.getTimeInMillis(), end.getTimeInMillis());
    }

    /**
     * 更新每日按钮标签
     */
    private void updateDayButtons(Calendar weekStart) {
        // 临时克隆日历对象
        Calendar day = (Calendar) weekStart.clone();

        // 设置每日按钮文本
        binding.btnMonday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnTuesday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnWednesday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnThursday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnFriday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnSaturday.setText(getDayLabel(day));
        day.add(Calendar.DAY_OF_WEEK, 1);

        binding.btnSunday.setText(getDayLabel(day));
    }

    /**
     * 获取每日标签（周几+日期）
     */
    private String getDayLabel(Calendar day) {
        String dayName = "";
        switch (day.get(Calendar.DAY_OF_WEEK)) {
            case Calendar.MONDAY: dayName = "周一"; break;
            case Calendar.TUESDAY: dayName = "周二"; break;
            case Calendar.WEDNESDAY: dayName = "周三"; break;
            case Calendar.THURSDAY: dayName = "周四"; break;
            case Calendar.FRIDAY: dayName = "周五"; break;
            case Calendar.SATURDAY: dayName = "周六"; break;
            case Calendar.SUNDAY: dayName = "周日"; break;
        }
        return dayName + "\n" + weekFormat.format(day.getTime());
    }

    /**
     * 加载周数据
     */
    private void loadWeeklyData(long startTime, long endTime) {
        // 这里实现实际的数据加载逻辑
        // 示例：显示加载状态
        binding.loadingProgress.setVisibility(View.VISIBLE);
        binding.dailyDataRecycler.setVisibility(View.GONE);

        // 模拟数据加载
        binding.getRoot().postDelayed(() -> {
            binding.loadingProgress.setVisibility(View.GONE);
            binding.dailyDataRecycler.setVisibility(View.VISIBLE);

            // 实际开发中这里应加载数据并更新RecyclerView
            // adapter.setData(dataList);
        }, 1500);
    }
}