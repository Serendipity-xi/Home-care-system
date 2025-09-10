package com.elderhealth.guardian.ui.home;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.data.model.HealthData;
import com.elderhealth.guardian.databinding.FragmentHomeBinding;
import com.elderhealth.guardian.service.MQTTService;
import com.elderhealth.guardian.utils.MockDataGenerator;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeFragment extends BaseFragment<FragmentHomeBinding> {

    private static final String TAG = "HomeFragment";
    private static final String EMERGENCY_PHONE_NUMBER = "13547234107";
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    startEmergencyCallCountdown();
                } else {
                    showToast("需要电话权限才能紧急呼叫");
                    showPermissionSettings();
                }
            });

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm", Locale.US);
    private boolean isActive = true;
    private CountDownTimer emergencyCallTimer;
    private AlertDialog countdownDialog;

    // 使用lambda表达式代替匿名Runnable
    private final Runnable updateTimeRunnable = this::updateTime;

    private final BroadcastReceiver mqttStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("MQTT_CONNECTION_STATUS".equals(intent.getAction())) {
                boolean connected = intent.getBooleanExtra("connected", false);
                updateConnectionStatus(connected);
            }
        }
    };

    private final BroadcastReceiver healthDataReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("HEALTH_DATA_UPDATE".equals(intent.getAction())) {
                try {
                    String jsonString = intent.getStringExtra("data");
                    JSONObject json = new JSONObject(jsonString);

                    // 解析ESP32数据格式
                    HealthData data = parseEsp32HealthData(json);

                    // 补充其他虚拟数据
                    completeMissingData(data);

                    updateHealthCard(data);
                } catch (JSONException e) {
                    Log.e(TAG, "JSON解析错误", e);
                    showToast("数据格式错误");
                }
            }
        }
    };

    @Override
    protected FragmentHomeBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentHomeBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull android.view.View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        updateTime();

        // 注册广播接收器
        LocalBroadcastManager lbm = LocalBroadcastManager.getInstance(requireContext());
        lbm.registerReceiver(mqttStatusReceiver, new IntentFilter("MQTT_CONNECTION_STATUS"));
        lbm.registerReceiver(healthDataReceiver, new IntentFilter("HEALTH_DATA_UPDATE"));

        // 启动MQTT服务
        startMQTTService();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        isActive = false;
        if (binding != null) {
            binding.getRoot().removeCallbacks(updateTimeRunnable);
        }

        // 取消倒计时
        cancelEmergencyCallCountdown();

        // 取消注册广播接收器
        LocalBroadcastManager lbm = LocalBroadcastManager.getInstance(requireContext());
        lbm.unregisterReceiver(mqttStatusReceiver);
        lbm.unregisterReceiver(healthDataReceiver);
    }

    @Override
    protected void initView() {
        // 初始化连接状态显示 - 使用布局中实际存在的ID
        // 由于布局中没有特定的"连接状态"视图，我们暂时移除这部分显示
        // 作为替代方案，我们可以在标题栏或通过Toast通知连接状态
        // 如果需要，可以在布局中添加状态指示器（例如在时间卡片中添加一个小型状态图标）
        Log.d(TAG, "initView: 由于布局中没有连接状态显示视图，已跳过tvConnectionStatus初始化");
    }

    @Override
    protected void initData() {
        if (binding == null) return;

        // 初始显示虚拟数据
        HealthData mockData = MockDataGenerator.generateHealthData();
        updateHealthCard(mockData);
    }

    @Override
    protected void initListeners() {
        if (binding == null) return;

        binding.btnRefresh.setOnClickListener(v -> {
            // 重新连接MQTT
            startMQTTService();
            showToast("正在重新连接设备...");
        });

        binding.btnEmergencyCall.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE)
                    == PackageManager.PERMISSION_GRANTED) {
                startEmergencyCallCountdown();
            } else {
                if (shouldShowRequestPermissionRationale(Manifest.permission.CALL_PHONE)) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("需要电话权限")
                            .setMessage("紧急呼叫功能需要电话权限才能拨打急救电话")
                            .setPositiveButton("授予", (dialog, which) ->
                                    requestPermissionLauncher.launch(Manifest.permission.CALL_PHONE))
                            .setNegativeButton("取消", null)
                            .show();
                } else {
                    requestPermissionLauncher.launch(Manifest.permission.CALL_PHONE);
                }
            }
        });
    }

    private void updateTime() {
        // 修复2：移除不必要的null检查（因为binding在onDestroyView前不会为null）
        if (!isActive) {
            return;
        }

        // 更新当前时间
        binding.tvCurrentTime.setText(dateFormat.format(new Date()));

        // 设置下一次更新
        if (isActive) {
            binding.getRoot().removeCallbacks(updateTimeRunnable);
            binding.getRoot().postDelayed(updateTimeRunnable, 1000);
        }
    }

    // 解析ESP32的数据格式
    private HealthData parseEsp32HealthData(JSONObject json) throws JSONException {
        HealthData data = new HealthData();

        // 心率 (HR)
        if (json.has("HR")) {
            data.setHeartRate(json.getInt("HR"));
        } else {
            data.setHeartRate(MockDataGenerator.generateRandomHeartRate());
        }

        // 体温 (temp)
        if (json.has("temp")) {
            double tempValue = json.optDouble("temp", 0);
            data.setTemperature((float) tempValue);
        } else {
            data.setTemperature(MockDataGenerator.generateRandomTemperature());
        }

        // 血氧 (spo2) - 注意：ESP32示例中是字符串，这里尝试解析
        if (json.has("spo2")) {
            try {
                String spo2String = json.getString("spo2");
                // 尝试从字符串中提取数值
                if (spo2String.contains("-")) {
                    String[] parts = spo2String.split("-");
                    if (parts.length > 1) {
                        data.setBloodOxygen(Float.parseFloat(parts[1]));
                    }
                } else {
                    data.setBloodOxygen(Float.parseFloat(spo2String));
                }
            } catch (Exception e) {
                Log.w(TAG, "无法解析血氧值: " + json.optString("spo2"));
                data.setBloodOxygen(MockDataGenerator.generateRandomBloodOxygen());
            }
        } else {
            data.setBloodOxygen(MockDataGenerator.generateRandomBloodOxygen());
        }

        // 设置当前时间戳
        data.setTimestamp(System.currentTimeMillis());

        return data;
    }

    // 补充缺失的数据（血压）
    private void completeMissingData(HealthData data) {
        // 生成随机的血压数据（高压/低压）
        int[] bloodPressure = MockDataGenerator.generateRandomBloodPressure();
        data.setSystolicPressure(bloodPressure[0]);
        data.setDiastolicPressure(bloodPressure[1]);
    }

    private void updateHealthCard(HealthData data) {
        if (binding == null) return;

        // 心率显示
        binding.tvHeartRate.setText(data.getHeartRateWithUnit());
        binding.tvHeartRate.setTextColor(data.isHeartRateNormal() ? Color.BLACK : Color.RED);

        // 血压显示
        binding.tvBloodPressure.setText(data.getBloodPressureWithUnit());
        binding.tvBloodPressure.setTextColor(data.isBloodPressureNormal() ? Color.BLACK : Color.RED);

        // 血氧显示
        binding.tvBloodOxygen.setText(data.getBloodOxygenWithUnit());
        binding.tvBloodOxygen.setTextColor(data.isBloodOxygenNormal() ? Color.BLACK : Color.RED);

        // 体温显示
        binding.tvTemperature.setText(data.getTemperatureWithUnit());
        binding.tvTemperature.setTextColor(data.isTemperatureNormal() ? Color.BLACK : Color.RED);

        // 更新时间显示
        String updateTimeStr = String.format(Locale.getDefault(), "更新时间: %s",
                dateFormat.format(new Date(data.getTimestamp())));
        binding.tvLastUpdate.setText(updateTimeStr);
    }

    // 更新连接状态UI - 由于布局中没有专门的视图，我们使用Toast通知状态变化
    private void updateConnectionStatus(boolean connected) {
        if (connected) {
            showToast("设备已连接");
            Log.i(TAG, "MQTT连接已建立");
        } else {
            showToast("设备连接断开，正在尝试重连...");
            Log.w(TAG, "MQTT连接已断开");
        }
    }

    // 启动MQTT服务
    private void startMQTTService() {
        Intent serviceIntent = new Intent(requireContext(), MQTTService.class);
        ContextCompat.startForegroundService(requireContext(), serviceIntent);
    }

    // 开始紧急呼叫倒计时
    private void startEmergencyCallCountdown() {
        // 取消之前的倒计时（如果有）
        cancelEmergencyCallCountdown();

        // 显示倒计时对话框
        showCountdownDialog();

        // 创建5秒倒计时器
        emergencyCallTimer = new CountDownTimer(5000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                // 更新倒计时对话框
                if (countdownDialog != null && countdownDialog.isShowing()) {
                    int secondsRemaining = (int) (millisUntilFinished / 1000);
                    countdownDialog.setMessage("正在呼叫紧急联系人...\n" + secondsRemaining + "秒后自动拨打");
                }
            }

            @Override
            public void onFinish() {
                // 倒计时结束，关闭对话框并拨打电话
                if (countdownDialog != null && countdownDialog.isShowing()) {
                    countdownDialog.dismiss();
                }
                makeEmergencyCall();
            }
        }.start();
    }

    // 取消紧急呼叫倒计时
    private void cancelEmergencyCallCountdown() {
        if (emergencyCallTimer != null) {
            emergencyCallTimer.cancel();
            emergencyCallTimer = null;
        }
        if (countdownDialog != null && countdownDialog.isShowing()) {
            countdownDialog.dismiss();
        }
    }

    // 显示倒计时对话框
    private void showCountdownDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("紧急呼叫");
        builder.setMessage("正在呼叫紧急联系人...\n5秒后自动拨打");
        builder.setNegativeButton("取消", (dialog, which) -> {
            cancelEmergencyCallCountdown();
            showToast("已取消紧急呼叫");
        });
        builder.setCancelable(false); // 防止点击外部取消

        countdownDialog = builder.create();
        countdownDialog.show();
    }

    private void makeEmergencyCall() {
        try {
            // 创建拨号意图
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + EMERGENCY_PHONE_NUMBER));

            // 添加自动拨号标志（需要系统权限）
            callIntent.putExtra("com.android.phone.extra.slot", 0);
            callIntent.putExtra("com.android.phone.force.slot", true);
            callIntent.putExtra("com.android.phone.extra.auto_dial", true);

            // 检查是否有拨号应用
            if (callIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
                startActivity(callIntent);
            } else {
                showToast("未找到拨号应用");
            }
        } catch (SecurityException e) {
            showToast("权限被拒绝: " + e.getMessage());
        } catch (Exception e) {
            showToast("呼叫失败: " + e.getMessage());
        }
    }

    private void showPermissionSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            showToast("无法打开设置");
        }
    }
}