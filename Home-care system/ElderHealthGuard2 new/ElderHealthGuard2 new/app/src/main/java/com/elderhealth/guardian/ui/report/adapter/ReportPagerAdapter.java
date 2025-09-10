package com.elderhealth.guardian.ui.report.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.ui.report.DailyReportFragment;
import com.elderhealth.guardian.ui.report.HealthAssessmentFragment;
import com.elderhealth.guardian.ui.report.MonthlyReportFragment;
import com.elderhealth.guardian.ui.report.WeeklyReportFragment;

public class ReportPagerAdapter extends FragmentStateAdapter {

    // 定义标签位置常量，提高代码可读性
    private static final int POSITION_DAILY = 0;
    private static final int POSITION_WEEKLY = 1;
    private static final int POSITION_MONTHLY = 2;
    private static final int POSITION_ASSESSMENT = 3;

    public ReportPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // 使用常量替代魔数，提高可读性
        switch (position) {
            case POSITION_DAILY:
                return new DailyReportFragment();
            case POSITION_WEEKLY:
                return new WeeklyReportFragment();
            case POSITION_MONTHLY:
                return new MonthlyReportFragment();
            case POSITION_ASSESSMENT:
            default:
                return new HealthAssessmentFragment();
        }
    }

    @Override
    public int getItemCount() {
        // 使用常量定义标签数量
        return 4;
    }
}