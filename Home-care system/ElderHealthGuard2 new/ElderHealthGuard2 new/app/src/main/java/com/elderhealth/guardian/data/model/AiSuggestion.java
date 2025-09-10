package com.elderhealth.guardian.data.model;

import java.util.UUID;

public class AiSuggestion {
    public enum Type {
        HEALTH("健康状况", "#4CAF50"),
        EXERCISE("运动建议", "#2196F3"),
        DIET("饮食建议", "#FF9800"),
        SLEEP("睡眠改善", "#9C27B0"),
        MEDICATION("用药提醒", "#F44336");

        private final String name; // final 修饰
        private final String color; // final 修饰

        Type(String name, String color) {
            this.name = name;
            this.color = color;
        }

        public String getName() { return name; }
        public String getColor() { return color; }

        public static Type fromName(String name) {
            for (Type type : values()) {
                if (type.name.equals(name)) return type;
            }
            throw new IllegalArgumentException("无效类型: " + name);
        }
    }

    public enum Priority {
        HIGH("高", "#F44336"),
        MEDIUM("中", "#FF9800"),
        LOW("低", "#4CAF50");

        private final String name; // final 修饰
        private final String color; // final 修饰

        Priority(String name, String color) {
            this.name = name;
            this.color = color;
        }

        public String getName() { return name; }
        public String getColor() { return color; }
    }

    private final String id = UUID.randomUUID().toString(); // 自动生成
    private final Type type;
    private final String title;
    private final String content;
    private final Priority priority;
    private final long timestamp = System.currentTimeMillis(); // 自动生成
    private boolean isRead;

    public AiSuggestion(Type type, String title, String content, Priority priority) {
        this.type = type;
        this.title = title;
        this.content = content;
        this.priority = priority;
    }

    // 仅保留必要方法
    public String getId() { return id; }
    public Type getType() { return type; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public Priority getPriority() { return priority; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; } // 状态更新需保留
}