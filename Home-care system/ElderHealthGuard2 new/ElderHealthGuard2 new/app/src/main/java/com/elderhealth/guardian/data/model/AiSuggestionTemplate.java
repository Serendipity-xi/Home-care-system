package com.elderhealth.guardian.data.model;

public class AiSuggestionTemplate {
    private final String title;
    private final String content;
    private final AiSuggestion.Type type;
    private final AiSuggestion.Priority priority;

    public AiSuggestionTemplate(String title, String content, AiSuggestion.Type type, AiSuggestion.Priority priority) {
        this.title = title;
        this.content = content;
        this.type = type;
        this.priority = priority;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public AiSuggestion.Type getType() {
        return type;
    }

    public AiSuggestion.Priority getPriority() {
        return priority;
    }
}