package com.elderhealth.guardian.ui.report;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView; // 添加必要的导入
import android.widget.TextView;  // 添加必要的导入

import androidx.annotation.NonNull;
import androidx.viewpager2.widget.ViewPager2;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.databinding.FragmentHealthReportBinding;
import com.elderhealth.guardian.ui.report.adapter.ReportPagerAdapter;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class HealthReportFragment extends BaseFragment<FragmentHealthReportBinding> {

    // 标签图标资源数组
    private final int[] tabIcons = {
            R.drawable.ic_report_daily,      // 当日报告
            R.drawable.ic_report_weekly,     // 近一周
            R.drawable.ic_report_monthly,    // 近一月
            R.drawable.ic_report_assessment  // 健康评估
    };

    @Override
    protected FragmentHealthReportBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentHealthReportBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        setupViewPager();
        setupPageTransformer();
    }

    @Override
    protected void initData() {
        // 初始化数据
    }

    @Override
    protected void initListeners() {
        // 设置标签选择监听器
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                updateTabAppearance(tab, true);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                updateTabAppearance(tab, false);
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // 不需要处理
            }
        });
    }

    /**
     * 更新标签的外观
     */
    private void updateTabAppearance(TabLayout.Tab tab, boolean selected) {
        View customView = tab.getCustomView();
        if (customView != null) {
            float scale = selected ? 1.1f : 1.0f;
            float alpha = selected ? 1.0f : 0.7f;

            customView.setAlpha(alpha);
            customView.setScaleX(scale);
            customView.setScaleY(scale);
        }
    }

    private void setupViewPager() {
        ReportPagerAdapter adapter = new ReportPagerAdapter(requireActivity());
        binding.viewPager.setAdapter(adapter);
        binding.viewPager.setOffscreenPageLimit(3); // 预加载所有页面

        // 获取标签标题资源
        String[] tabTitles = getResources().getStringArray(R.array.report_tab_titles);

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            // 为每个标签设置自定义视图（图标+文字）
            // 使用布局的父容器避免传递null
            View customView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.custom_tab, binding.tabLayout, false);

            TextView textView = customView.findViewById(R.id.tab_text);
            ImageView iconView = customView.findViewById(R.id.tab_icon);

            textView.setText(tabTitles[position]);
            iconView.setImageResource(tabIcons[position]);

            // 设置初始状态（仅第一个标签选中）
            if (position == 0) {
                customView.setAlpha(1.0f);
                customView.setScaleX(1.1f);
                customView.setScaleY(1.1f);
            } else {
                customView.setAlpha(0.7f);
            }

            tab.setCustomView(customView);
        }).attach();
    }

    // 添加页面切换动画效果 - 使用lambda表达式替代匿名内部类
    private void setupPageTransformer() {
        binding.viewPager.setPageTransformer((page, position) -> {
            if (position < -1) { // [-Infinity,-1)
                page.setAlpha(0);
            } else if (position <= 0) { // [-1,0]
                page.setAlpha(1 + position);
                page.setScaleX(1 + 0.1f * position);
                page.setScaleY(1 + 0.1f * position);
            } else if (position <= 1) { // (0,1]
                page.setAlpha(1 - position);
                page.setScaleX(1 - 0.1f * position);
                page.setScaleY(1 - 0.1f * position);
            } else { // (1,+Infinity]
                page.setAlpha(0);
            }
        });
    }
}