package com.elderhealth.guardian;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.elderhealth.guardian.base.BaseActivity;
import com.elderhealth.guardian.databinding.ActivityMainBinding;
import com.elderhealth.guardian.network.NetworkManager;
import com.elderhealth.guardian.network.MqttManager;
import com.elderhealth.guardian.ui.ai.AiSuggestionFragment;
import com.elderhealth.guardian.ui.alerts.AlertsFragment;
import com.elderhealth.guardian.ui.health.HealthFragment;
import com.elderhealth.guardian.ui.home.HomeFragment;
import com.elderhealth.guardian.ui.monitor.MonitorFragment;
import com.elderhealth.guardian.ui.profile.ProfileFragment;
import com.google.android.material.navigation.NavigationBarView;

public class MainActivity extends BaseActivity<ActivityMainBinding> {
    private static final String TAG = "MainActivity";

    private FragmentManager fragmentManager;
    private Fragment currentFragment;
    private int lastSelectedNavId = R.id.navigation_home;

    // Fragment实例
    private HomeFragment homeFragment;
    private HealthFragment healthFragment;
    private MonitorFragment monitorFragment;
    private AlertsFragment alertsFragment;
    private ProfileFragment profileFragment;
    private AiSuggestionFragment aiSuggestionFragment;

    @Override
    protected ActivityMainBinding getViewBinding() {
        return ActivityMainBinding.inflate(getLayoutInflater());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 添加返回栈监听
        getSupportFragmentManager().addOnBackStackChangedListener(this::onBackStackChanged);
    }

    @Override
    protected void initView() {
        fragmentManager = getSupportFragmentManager();

        // 初始化网络管理器
        NetworkManager.getInstance().init(this);
        MqttManager.getInstance().init(this);

        // 初始化Fragment
        homeFragment = new HomeFragment();
        healthFragment = new HealthFragment();
        monitorFragment = new MonitorFragment();
        alertsFragment = new AlertsFragment();
        profileFragment = new ProfileFragment();
        aiSuggestionFragment = new AiSuggestionFragment();

        // 设置默认Fragment
        switchToFragment(homeFragment, false);
        binding.navView.setSelectedItemId(R.id.navigation_home);
        lastSelectedNavId = R.id.navigation_home;

        // 初始化AI入口按钮（根据图片设计）
        initAIFab();
    }

    @Override
    protected void initData() {
        // 连接MQTT
        MqttManager.getInstance().connect("elder_health_client_" + System.currentTimeMillis(), null);
    }

    @Override
    protected void initListeners() {
        // 底部导航栏点击监听
        binding.navView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull android.view.MenuItem item) {
                int itemId = item.getItemId();
                Fragment targetFragment = null;

                // 清除所有返回栈并回到根fragment
                fragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

                if (itemId == R.id.navigation_home) {
                    targetFragment = homeFragment;
                    lastSelectedNavId = itemId;
                } else if (itemId == R.id.navigation_health) {
                    targetFragment = healthFragment;
                    lastSelectedNavId = itemId;
                } else if (itemId == R.id.navigation_monitor) {
                    targetFragment = monitorFragment;
                    lastSelectedNavId = itemId;
                } else if (itemId == R.id.navigation_alerts) {
                    targetFragment = alertsFragment;
                    lastSelectedNavId = itemId;
                } else if (itemId == R.id.navigation_profile) {
                    targetFragment = profileFragment;
                    lastSelectedNavId = itemId;
                }

                if (targetFragment != null) {
                    switchToFragment(targetFragment, false);
                    return true;
                }

                return false;
            }
        });
    }

    /**
     * 初始化AI入口悬浮按钮（根据图片设计）
     */
    private void initAIFab() {
        // 确保布局文件中添加了AI入口按钮
        if (binding.aiFab != null) {
            // 设置按钮外观（根据图片中的紫色设计）
            binding.aiFab.setBackgroundResource(R.drawable.bg_ai_fab);
            binding.aiFab.setImageResource(R.drawable.ic_ai_24);

            // 点击事件处理
            binding.aiFab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchToFragment(aiSuggestionFragment, true);
                    // 清除底部导航栏选中状态
                    binding.navView.setSelectedItemId(-1);
                    Toast.makeText(MainActivity.this, "进入AI健康助手", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    /**
     * 切换到目标Fragment（添加可选的返回栈支持）
     */
    private void switchToFragment(Fragment targetFragment, boolean addToBackStack) {
        if (currentFragment == targetFragment) {
            return;
        }

        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.nav_host_fragment, targetFragment);

        if (addToBackStack) {
            // 添加当前fragment到返回栈，并设置名称用于识别
            transaction.addToBackStack("current");
        }

        transaction.commit();
        currentFragment = targetFragment;
    }

    /**
     * 返回栈变化监听回调
     */
    private void onBackStackChanged() {
        int backStackCount = fragmentManager.getBackStackEntryCount();
        // 获取当前显示的Fragment
        Fragment current = fragmentManager.findFragmentById(R.id.nav_host_fragment);

        if (backStackCount == 0) {
            // 当返回栈为空时，恢复到底部导航栏对应页面
            binding.navView.setSelectedItemId(lastSelectedNavId);
        } else if (current instanceof AiSuggestionFragment) {
            // 当返回到AI界面时，清除底部导航栏选中状态
            binding.navView.setSelectedItemId(-1);
        }
    }

    /**
     * 通过导航ID切换Fragment
     */
    public void switchToFragmentByNavId(int navId, boolean addToBackStack) {
        Fragment targetFragment = null;

        if (navId == R.id.navigation_home) {
            targetFragment = homeFragment;
        } else if (navId == R.id.navigation_health) {
            targetFragment = healthFragment;
        } else if (navId == R.id.navigation_monitor) {
            targetFragment = monitorFragment;
        } else if (navId == R.id.navigation_alerts) {
            targetFragment = alertsFragment;
        } else if (navId == R.id.navigation_profile) {
            targetFragment = profileFragment;
        }

        if (targetFragment != null) {
            switchToFragment(targetFragment, addToBackStack);
            // 更新底部导航选中项
            binding.navView.setSelectedItemId(navId);
            lastSelectedNavId = navId; // 更新最后选中的导航ID
        }
    }

    /**
     * 设置底部导航栏选中状态
     *
     * @param navId 导航项ID
     */
    public void setSelectedNavItem(int navId) {
        if (binding != null) {
            binding.navView.setSelectedItemId(navId);
            lastSelectedNavId = navId; // 更新最后选中的导航ID
        }
    }

    @Override
    public void onBackPressed() {
        int backStackCount = fragmentManager.getBackStackEntryCount();
        if (backStackCount > 0) {
            // 如果有返回栈记录，则执行默认返回操作
            fragmentManager.popBackStack();
        } else if (lastSelectedNavId != R.id.navigation_home) {
            // 如果不在首页，则返回首页
            switchToFragmentByNavId(R.id.navigation_home, false);
        } else {
            // 在首页，执行默认返回操作
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 断开MQTT连接
        MqttManager.getInstance().disconnect();
    }
}