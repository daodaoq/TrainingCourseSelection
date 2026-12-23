package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.dto.ActionCard;
import cn.xuetu.assistant.dto.AssistantReply;
import cn.xuetu.assistant.dto.ToolEvent;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.dto.KnowledgeHit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public final class StaffToolContext {
    private final List<ActionCard> actions = new ArrayList<>();
    private final List<ToolEvent> events = new ArrayList<>();
    private final Set<String> traces = new LinkedHashSet<>();
    private final Map<String, KnowledgeHit> sources = new LinkedHashMap<>();

    public Object run(String name, Supplier<Object> call) {
        long started = System.nanoTime();
        traces.add(name);
        boolean success = false;
        try {
            Object result = call.get();
            if (result instanceof ActionCard card) {
                actions.add(card);
            }
            success = true;
            return result;
        } catch (ApiException error) {
            return Map.of("error", error.getMessage());
        } finally {
            events.add(new ToolEvent(name, success, (System.nanoTime() - started) / 1_000_000));
        }
    }

    public List<KnowledgeHit> addSources(List<KnowledgeHit> hits) {
        hits.forEach(h -> sources.putIfAbsent(h.documentId() + ":" + h.chunk(), h));
        return hits;
    }

    public boolean hasActions() {
        return !actions.isEmpty();
    }

    public AssistantReply reply(String answer, String mode) {
        return new AssistantReply(
                answer,
                mode,
                List.copyOf(sources.values()),
                List.copyOf(actions),
                List.copyOf(traces),
                List.copyOf(events));
    }
}
