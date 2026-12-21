package cn.xuetu.assistant.dto;

public record AssistantStatus(
        boolean modelEnabled, String model, boolean confirmationRequired, int toolCount) {}
