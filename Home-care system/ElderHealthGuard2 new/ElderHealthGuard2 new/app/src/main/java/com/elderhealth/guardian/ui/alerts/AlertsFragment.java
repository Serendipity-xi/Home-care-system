package com.elderhealth.guardian.ui.alerts;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.data.model.Alert;
import com.elderhealth.guardian.databinding.FragmentAlertsBinding;
import com.elderhealth.guardian.ui.alerts.adapter.AlertAdapter;
import com.elderhealth.guardian.utils.MockDataGenerator;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class AlertsFragment extends BaseFragment<FragmentAlertsBinding> {

    private AlertAdapter alertAdapter;
    private final List<Alert> allAlerts = new ArrayList<>();
    private final List<Alert> currentAlerts = new ArrayList<>();
    private String currentFilter = "all";

    @Override
    protected FragmentAlertsBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentAlertsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        // 设置RecyclerView
        alertAdapter = new AlertAdapter(currentAlerts, new AlertAdapter.OnAlertClickListener() {
            @Override
            public void onAlertClick(Alert alert) {
                showAlertDetail(alert);
            }

            @Override
            public void onEmergencyCall(Alert alert) {
                makeEmergencyCall();
            }

            @Override
            public void onMarkHandled(Alert alert) {
                markAlertHandled(alert);
            }
        });

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(alertAdapter);
    }

    @Override
    protected void initData() {
        Bundle args = getArguments();
        if (args != null) {
            String filter = args.getString("filter");
            if ("abnormal".equals(filter)) {
                // 从AI界面进入时，默认显示未处理的告警并选中"未处理"标签
                filterAlerts("unhandled");
                // 使用位置索引选择标签
                selectTab(1);
                return;
            }
        }

        // 默认加载全部告警
        loadAlerts();
        // 默认选中"全部"标签（位置索引0）
        selectTab(0);
    }

    @Override
    protected void initListeners() {
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // 使用tab.getText()而不是位置索引，避免重复问题
                String tabText = tab.getText().toString();

                if (tabText.equals(getString(R.string.tab_all))) {
                    filterAlerts("all");
                } else if (tabText.equals(getString(R.string.tab_unhandled))) {
                    filterAlerts("unhandled");
                } else if (tabText.equals(getString(R.string.tab_handled))) {
                    filterAlerts("handled");
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // 空实现
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // 空实现
            }
        });

        binding.swipeRefresh.setOnRefreshListener(() -> {
            loadAlerts();
            binding.swipeRefresh.setRefreshing(false);
        });
    }

    // 选择指定位置的标签
    private void selectTab(int position) {
        if (binding.tabLayout != null && binding.tabLayout.getTabCount() > position) {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(position);
            if (tab != null) {
                tab.select();
            }
        }
    }

    private void loadAlerts() {
        allAlerts.clear();
        // 使用MockDataGenerator生成告警列表
        allAlerts.addAll(MockDataGenerator.generateAlertList());
        // 不再循环添加，避免重复数据
        filterAlerts(currentFilter);
        updateEmptyView();
    }

    private void filterAlerts(String filter) {
        currentFilter = filter;
        currentAlerts.clear();

        for (Alert alert : allAlerts) {
            if (filter.equals("all")) {
                currentAlerts.add(alert);
            } else if (filter.equals("unhandled") && !alert.isHandled()) {
                currentAlerts.add(alert);
            } else if (filter.equals("handled") && alert.isHandled()) {
                currentAlerts.add(alert);
            }
        }

        // 使用notifyDataSetChanged作为最后手段，因为这里整个数据集都变了
        alertAdapter.notifyDataSetChanged();
        updateEmptyView();
    }

    private void updateEmptyView() {
        View emptyView = binding.getRoot().findViewById(R.id.empty_view);
        if (emptyView != null) {
            if (currentAlerts.isEmpty()) {
                emptyView.setVisibility(View.VISIBLE);
                binding.recyclerView.setVisibility(View.GONE);
            } else {
                emptyView.setVisibility(View.GONE);
                binding.recyclerView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showAlertDetail(Alert alert) {
        alert.setRead(true);

        int position = currentAlerts.indexOf(alert);
        if (position != -1) {
            // 使用局部更新，只更新这一项
            alertAdapter.notifyItemChanged(position);
        }

        // 实际开发中应打开详情页面
        // AlertDetailActivity.start(requireContext(), alert);
        showToast("查看告警详情");
    }

    private void makeEmergencyCall() {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:120"));
        // 检查是否有Activity可以处理该Intent
        if (intent.resolveActivity(requireActivity().getPackageManager()) != null) {
            startActivity(intent);
        } else {
            showToast("未找到拨号应用");
        }
    }

    private void markAlertHandled(Alert alert) {
        alert.setHandled(true);

        boolean isUnhandledFilter = "unhandled".equals(currentFilter);
        int position = currentAlerts.indexOf(alert);

        if (position != -1) {
            if (isUnhandledFilter) {
                // 从当前列表中移除，并通知移除
                currentAlerts.remove(position);
                alertAdapter.notifyItemRemoved(position);
                updateEmptyView();
            } else {
                // 只更新该项
                alertAdapter.notifyItemChanged(position);
            }
            showToast("告警已标记为已处理");
        }
    }
}