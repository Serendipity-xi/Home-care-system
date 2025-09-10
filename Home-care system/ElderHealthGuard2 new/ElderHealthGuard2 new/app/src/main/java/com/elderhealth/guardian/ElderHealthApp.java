package com.elderhealth.guardian;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public class ElderHealthApp extends Application {

    private static ElderHealthApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        // 创建通知渠道
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);

            // 健康数据通知渠道
            NotificationChannel healthChannel = new NotificationChannel(
                    "health_data",
                    "健康数据提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            healthChannel.setDescription("显示健康数据相关的通知");
            manager.createNotificationChannel(healthChannel);

            // 紧急告警通知渠道
            NotificationChannel emergencyChannel = new NotificationChannel(
                    "emergency_alert",
                    "紧急告警",
                    NotificationManager.IMPORTANCE_HIGH
            );
            emergencyChannel.setDescription("显示紧急告警通知");
            emergencyChannel.enableVibration(true);
            manager.createNotificationChannel(emergencyChannel);

            // 视频监控通知渠道
            NotificationChannel monitorChannel = new NotificationChannel(
                    "video_monitor",
                    "视频监控",
                    NotificationManager.IMPORTANCE_LOW
            );
            monitorChannel.setDescription("显示视频监控状态");
            manager.createNotificationChannel(monitorChannel);
        }
    }

    public static ElderHealthApp getInstance() {
        return instance;
    }
}