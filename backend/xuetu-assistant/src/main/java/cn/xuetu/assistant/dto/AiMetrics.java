package cn.xuetu.assistant.dto;

import cn.xuetu.knowledge.dto.KnowledgeSearchMetrics;
import java.util.List;

public record AiMetrics(
        long requests,
        long deepseek,
        long local,
        long toolCalls,
        long successfulTools,
        long averageMs,
        long sources,
        List<ToolStat> tools,
        KnowledgeSearchMetrics retrieval) {}
