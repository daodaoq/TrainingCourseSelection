package cn.xuetu.assistant.dto;

public record ToolStat(String name, long calls, long success, long averageMs) {}
