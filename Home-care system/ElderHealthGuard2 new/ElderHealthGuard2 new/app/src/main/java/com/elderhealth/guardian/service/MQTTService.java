package com.elderhealth.guardian.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.os.Handler;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.elderhealth.guardian.R;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.json.JSONObject;

public class MQTTService extends Service implements MqttCallback {

    private static final String TAG = "MQTTService";
    private static final String CHANNEL_ID = "MQTTServiceChannel";
    private static final int NOTIFICATION_ID = 1;

    // 使用ESP32的MQTT主题
    private static final String BROKER = "tcp://broker.hivemq.com";
    private static final String TOPIC = "sensors/data"; // ESP32发布的主题

    private MqttClient mqttClient;
    private boolean shouldReconnect = true;
    private static final long RECONNECT_DELAY = 5000;
    private final Handler reconnectHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());
        connectToMQTT();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "健康监测服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    private Notification buildNotification() {
        // 修复1：使用mipmap资源路径
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("老人健康监测")
                .setContentText("正在连接健康设备...")
                .setSmallIcon(R.mipmap.ic_launcher) // 使用mipmap目录中的图标
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void connectToMQTT() {
        new Thread(() -> {
            if (!shouldReconnect) return;

            try {
                String clientId = MqttClient.generateClientId();

                if (mqttClient == null || !mqttClient.isConnected()) {
                    mqttClient = new MqttClient(BROKER, clientId, new MemoryPersistence());
                }

                MqttConnectOptions options = new MqttConnectOptions();
                options.setCleanSession(true);
                options.setAutomaticReconnect(true);
                options.setConnectionTimeout(30);

                // 移除注释掉的代码
                // 认证信息已删除，需要时重新添加

                mqttClient.setCallback(this);
                mqttClient.connect(options);
                subscribeToTopic();

                Log.i(TAG, "成功连接到MQTT服务器");
                broadcastConnectionStatus(true);

                // 更新通知
                updateNotification("已连接健康设备");
            }
            catch (MqttException e) {
                Log.e(TAG, "MQTT连接错误: " + e.getMessage());
                broadcastConnectionStatus(false);
                updateNotification("连接失败，正在重试...");

                if (shouldReconnect) {
                    reconnectHandler.postDelayed(this::connectToMQTT, RECONNECT_DELAY);
                }
            }
        }).start();
    }

    private void updateNotification(String text) {
        // 修复2：使用mipmap资源路径
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("老人健康监测")
                .setContentText(text)
                .setSmallIcon(R.mipmap.ic_launcher) // 使用mipmap目录中的图标
                .build();

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, notification);
        }
    }

    private void subscribeToTopic() {
        if (mqttClient == null || !mqttClient.isConnected()) {
            Log.w(TAG, "无法订阅 - 未连接到MQTT");
            return;
        }

        try {
            mqttClient.subscribe(TOPIC, 1);
            Log.i(TAG, "已订阅主题: " + TOPIC);
        } catch (MqttException e) {
            Log.e(TAG, "订阅失败: " + e.getMessage());
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        String payload = new String(message.getPayload());
        Log.d(TAG, "收到消息: " + payload);

        try {
            // 验证数据格式
            JSONObject json = new JSONObject(payload);

            // 修复3：移除不必要的toString()调用
            Log.d(TAG, "原始数据: " + json); // 直接使用JSONObject，避免冗余toString()

            // 广播健康数据
            broadcastHealthData(json);
        } catch (Exception e) {
            Log.e(TAG, "JSON解析错误", e);
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        Log.w(TAG, "MQTT连接丢失: " + (cause != null ? cause.getMessage() : "未知原因"));
        broadcastConnectionStatus(false);
        updateNotification("连接丢失，正在重连...");

        if (shouldReconnect) {
            Log.i(TAG, "调度重连...");
            reconnectHandler.postDelayed(this::connectToMQTT, RECONNECT_DELAY);
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        try {
            Log.d(TAG, "消息投递完成: ID=" + token.getMessageId());
        } catch (Exception e) {
            Log.e(TAG, "投递完成错误", e);
        }
    }

    private void broadcastHealthData(JSONObject data) {
        Intent intent = new Intent("HEALTH_DATA_UPDATE");
        intent.putExtra("data", data.toString());
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }

    private void broadcastConnectionStatus(boolean connected) {
        Intent intent = new Intent("MQTT_CONNECTION_STATUS");
        intent.putExtra("connected", connected);
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }

    @Override
    public void onDestroy() {
        Log.i(TAG, "MQTTService停止");
        shouldReconnect = false;
        reconnectHandler.removeCallbacksAndMessages(null);

        try {
            if (mqttClient != null) {
                if (mqttClient.isConnected()) {
                    mqttClient.disconnect();
                }
                mqttClient.close();
            }
        } catch (MqttException e) {
            Log.e(TAG, "MQTT清理错误", e);
        }

        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}