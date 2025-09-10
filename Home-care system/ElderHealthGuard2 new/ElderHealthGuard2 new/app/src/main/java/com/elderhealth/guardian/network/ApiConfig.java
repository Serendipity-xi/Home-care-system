package com.elderhealth.guardian.network;

public class ApiConfig {
    // 基础URL配置
    public static final String BASE_URL = "http://192.168.1.100:8080/api/";  // 替换为实际服务器地址
    public static final String MQTT_SERVER = "tcp://192.168.1.100:1883";    // MQTT服务器地址
    public static final String WS_URL = "ws://192.168.1.100:8081/ws";       // WebSocket地址

    // API端点
    public static final String LOGIN = "user/login";
    public static final String REGISTER = "user/register";
    public static final String USER_INFO = "user/info";
    public static final String UPDATE_USER = "user/update";

    // 健康数据端点
    public static final String HEALTH_REALTIME = "health/realtime";
    public static final String HEALTH_HISTORY = "health/history";
    public static final String HEALTH_STATISTICS = "health/stats";

    // 告警端点
    public static final String ALERT_LIST = "alert/list";
    public static final String ALERT_HANDLE = "alert/handle";

    // MQTT主题
    public static final String TOPIC_HEALTH_DATA = "elder/health/+/data";
    public static final String TOPIC_ALERT = "elder/alert/+";
    public static final String TOPIC_VIDEO_CONTROL = "elder/video/control";

    // WebSocket事件
    public static final String WS_EVENT_VIDEO_STREAM = "video_stream";
    public static final String WS_EVENT_EMERGENCY = "emergency";
    public static final String WS_EVENT_ALERT = "alert";
}