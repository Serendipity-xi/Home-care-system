package com.elderhealth.guardian.data.model;

public class Alert {
    public enum AlertType {
        FALL_DETECTION("跌倒检测"),
        ABNORMAL_HEARTRATE("心率异常"),
        ABNORMAL_BLOOD_PRESSURE("血压异常"),
        LOW_BLOOD_OXYGEN("血氧过低"),
        LONG_TIME_INACTIVE("长时间未活动"),
        EMERGENCY_BUTTON("紧急按钮"),
        ABNORMAL_BEHAVIOR("异常行为");

        private final  String description;

        AlertType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum AlertLevel {
        INFO("信息", "#2196F3"),
        WARNING("警告", "#FFC107"),
        CRITICAL("危急", "#F44336");

        private final  String name;
        private  final String color;

        AlertLevel(String name, String color) {
            this.name = name;
            this.color = color;
        }

        public String getName() { return name; }
        public String getColor() { return color; }
    }

    private long id;
    private AlertType type;
    private AlertLevel level;
    private String title;
    private String message;
    private long timestamp;
    private boolean isRead;
    private boolean isHandled;
    private String imageUrl;
    private String videoUrl;

    // Constructors
    public Alert() {
        this.timestamp = System.currentTimeMillis();
        this.isRead = false;
        this.isHandled = false;
    }

    public Alert(AlertType type, AlertLevel level, String title, String message) {
        this();
        this.type = type;
        this.level = level;
        this.title = title;
        this.message = message;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public AlertType getType() { return type; }
    public void setType(AlertType type) { this.type = type; }

    public AlertLevel getLevel() { return level; }
    public void setLevel(AlertLevel level) { this.level = level; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public boolean isHandled() { return isHandled; }
    public void setHandled(boolean handled) { isHandled = handled; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
}