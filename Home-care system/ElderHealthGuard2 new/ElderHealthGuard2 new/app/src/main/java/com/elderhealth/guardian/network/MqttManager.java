package com.elderhealth.guardian.network;

import android.content.Context;
import android.util.Log;

import org.eclipse.paho.android.service.MqttAndroidClient;
import org.eclipse.paho.client.mqttv3.*;

public class MqttManager {
    private static final String TAG = "MqttManager";
    private static MqttManager instance;
    private MqttAndroidClient mqttClient;
    private Context context;
    private MqttCallback mqttCallback;

    private MqttManager() {}

    public static MqttManager getInstance() {
        if (instance == null) {
            synchronized (MqttManager.class) {
                if (instance == null) {
                    instance = new MqttManager();
                }
            }
        }
        return instance;
    }

    public void init(Context context) {
        this.context = context.getApplicationContext();
    }

    public void connect(String clientId, MqttCallback callback) {
        this.mqttCallback = callback;

        try {
            mqttClient = new MqttAndroidClient(context, ApiConfig.MQTT_SERVER, clientId);
            mqttClient.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    Log.e(TAG, "Connection lost", cause);
                    if (mqttCallback != null) {
                        mqttCallback.connectionLost(cause);
                    }
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) throws Exception {
                    Log.d(TAG, "Message arrived - Topic: " + topic);
                    if (mqttCallback != null) {
                        mqttCallback.messageArrived(topic, message);
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    Log.d(TAG, "Delivery complete");
                    if (mqttCallback != null) {
                        mqttCallback.deliveryComplete(token);
                    }
                }
            });

            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);
            options.setConnectionTimeout(30);
            options.setKeepAliveInterval(60);

            mqttClient.connect(options, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    Log.d(TAG, "Connected to MQTT server");
                    subscribeToTopics();
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    Log.e(TAG, "Failed to connect to MQTT server", exception);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating MQTT client", e);
        }
    }

    private void subscribeToTopics() {
        try {
            // 订阅健康数据主题
            mqttClient.subscribe(ApiConfig.TOPIC_HEALTH_DATA, 1);
            // 订阅告警主题
            mqttClient.subscribe(ApiConfig.TOPIC_ALERT, 2);
            Log.d(TAG, "Subscribed to topics");
        } catch (MqttException e) {
            Log.e(TAG, "Failed to subscribe", e);
        }
    }

    public void publish(String topic, String message, int qos) {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                MqttMessage mqttMessage = new MqttMessage();
                mqttMessage.setPayload(message.getBytes());
                mqttMessage.setQos(qos);
                mqttClient.publish(topic, mqttMessage);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to publish message", e);
        }
    }

    public void disconnect() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
            }
        } catch (MqttException e) {
            Log.e(TAG, "Failed to disconnect", e);
        }
    }

    public boolean isConnected() {
        return mqttClient != null && mqttClient.isConnected();
    }
}