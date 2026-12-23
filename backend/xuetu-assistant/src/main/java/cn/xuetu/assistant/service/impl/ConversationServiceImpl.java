package cn.xuetu.assistant.service.impl;

import cn.xuetu.assistant.dto.AiMetrics;
import cn.xuetu.assistant.dto.AssistantReply;
import cn.xuetu.assistant.dto.ChatReply;
import cn.xuetu.assistant.dto.ChatTurn;
import cn.xuetu.assistant.dto.ConversationDetail;
import cn.xuetu.assistant.dto.ConversationMessage;
import cn.xuetu.assistant.dto.ConversationSummary;
import cn.xuetu.assistant.dto.ToolStat;
import cn.xuetu.assistant.entity.AiRequestLog;
import cn.xuetu.assistant.entity.AiToolLog;
import cn.xuetu.assistant.entity.ChatMessage;
import cn.xuetu.assistant.entity.Conversation;
import cn.xuetu.assistant.mapper.AiRequestLogMapper;
import cn.xuetu.assistant.mapper.AiToolLogMapper;
import cn.xuetu.assistant.mapper.ChatMessageMapper;
import cn.xuetu.assistant.mapper.ConversationMapper;
import cn.xuetu.assistant.service.AssistantService;
import cn.xuetu.assistant.service.ConversationService;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.knowledge.service.SearchAudit;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class ConversationServiceImpl implements ConversationService {
    private final ConversationMapper conversations;
    private final ChatMessageMapper messages;
    private final AiRequestLogMapper requests;
    private final AiToolLogMapper toolLogs;
    private final AssistantService assistant;
    private final SearchAudit searchAudit;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final AuthService auth;

    public ConversationServiceImpl(
            ConversationMapper conversations,
            ChatMessageMapper messages,
            AiRequestLogMapper requests,
            AiToolLogMapper toolLogs,
            AssistantService assistant,
            SearchAudit searchAudit,
            StringRedisTemplate redis,
            ObjectMapper json,
            AuthService auth) {
        this.conversations = conversations;
        this.messages = messages;
        this.requests = requests;
        this.toolLogs = toolLogs;
        this.assistant = assistant;
        this.searchAudit = searchAudit;
        this.redis = redis;
        this.json = json;
        this.auth = auth;
    }

    private ConversationSummary summary(Conversation c) {
        return new ConversationSummary(c.id, c.title, c.createdAt, c.updatedAt);
    }

    private Conversation owned(long student, long id) {
        var c = conversations.selectById(id);
        if (c == null || c.studentId != student || !auth.role(student).equals(c.roleScope)) {
            throw ApiException.missing("会话不存在");
        }
        return c;
    }

    @Override
    public List<ConversationSummary> list(long student) {
        return conversations
                .selectList(
                        new QueryWrapper<Conversation>()
                                .eq("student_id", student)
                                .eq("role_scope", auth.role(student))
                                .orderByDesc("updated_at", "id")
                                .last("LIMIT 100"))
                .stream()
                .map(this::summary)
                .toList();
    }

    @Override
    public ConversationSummary create(long student, String title) {
        Conversation c = new Conversation();
        c.studentId = student;
        c.roleScope = auth.role(student);
        c.title =
                title == null || title.isBlank()
                        ? "新对话"
                        : title.strip().substring(0, Math.min(36, title.strip().length()));
        c.createdAt = LocalDateTime.now();
        c.updatedAt = c.createdAt;
        conversations.insert(c);
        return summary(c);
    }

    @Override
    public ConversationDetail detail(long student, long id) {
        var c = owned(student, id);
        return new ConversationDetail(
                summary(c),
                messages
                        .selectList(
                                new QueryWrapper<ChatMessage>()
                                        .eq("conversation_id", id)
                                        .orderByAsc("id"))
                        .stream()
                        .map(this::view)
                        .toList());
    }

    private ConversationMessage view(ChatMessage m) {
        AssistantReply reply = null;
        if (m.replyJson != null) {
            try {
                reply = json.readValue(m.replyJson, AssistantReply.class);
            } catch (Exception ignored) {
            }
        }
        return new ConversationMessage(m.id, m.role, m.content, reply, m.createdAt);
    }

    @Transactional
    @Override
    public void delete(long student, long id) {
        owned(student, id);
        if (Boolean.TRUE.equals(redis.hasKey(lockKey(id)))) {
            throw ApiException.conflict("会话正在处理中");
        }
        messages.delete(new QueryWrapper<ChatMessage>().eq("conversation_id", id));
        conversations.deleteById(id);
    }

    @Override
    public ConversationSummary rename(long student, long id, String title) {
        var c = owned(student, id);
        if (title == null || title.isBlank() || title.length() > 120) {
            throw ApiException.bad("会话标题无效");
        }
        c.title = title.strip();
        conversations.updateById(c);
        return summary(c);
    }

    @Override
    public ChatReply chat(
            long student, Long conversationId, String question, List<ChatTurn> legacyHistory) {
        if (conversationId == null) {
            conversationId = create(student, question).id();
        }
        var c = owned(student, conversationId);
        String token = UUID.randomUUID().toString(), key = lockKey(c.id);
        if (!Boolean.TRUE.equals(
                redis.opsForValue().setIfAbsent(key, token, Duration.ofMinutes(5)))) {
            throw ApiException.conflict("该会话正在生成回复，请稍后再试");
        }
        long start = System.nanoTime();
        try {
            var recent =
                    messages.selectList(
                            new QueryWrapper<ChatMessage>()
                                    .eq("conversation_id", c.id)
                                    .orderByDesc("id")
                                    .last("LIMIT 10"));
            Collections.reverse(recent);
            var history = recent.stream().map(m -> new ChatTurn(m.role, m.content)).toList();
            append(c.id, "user", question, null);
            AssistantReply reply = assistant.ask(student, question, history);
            append(c.id, "assistant", reply.answer(), json.writeValueAsString(reply));
            c.updatedAt = LocalDateTime.now();
            if (c.title.equals("新对话")) {
                c.title = question.substring(0, Math.min(36, question.length()));
            }
            conversations.updateById(c);
            audit(c, reply, (System.nanoTime() - start) / 1_000_000);
            return new ChatReply(
                    c.id,
                    reply.answer(),
                    reply.mode(),
                    reply.sources(),
                    reply.actions(),
                    reply.tools(),
                    reply.toolEvents());
        } finally {
            redis.execute(
                    new DefaultRedisScript<Long>(
                            "if redis.call('GET',KEYS[1]) == ARGV[1] then return redis.call('DEL',KEYS[1]) else return 0 end",
                            Long.class),
                    List.of(key),
                    token);
        }
    }

    @Override
    public void recordConfirmation(long student, Long id, String content) {
        if (id != null) {
            owned(student, id);
            append(id, "assistant", content, null);
        }
    }

    private void append(long id, String role, String content, String reply) {
        ChatMessage m = new ChatMessage();
        m.conversationId = id;
        m.role = role;
        m.content = content;
        m.replyJson = reply;
        m.createdAt = LocalDateTime.now();
        messages.insert(m);
    }

    private void audit(Conversation c, AssistantReply reply, long ms) {
        AiRequestLog r = new AiRequestLog();
        r.conversationId = c.id;
        r.studentId = c.studentId;
        r.mode = reply.mode();
        r.durationMs = ms;
        r.toolCount = reply.toolEvents().size();
        r.sourceCount = reply.sources().size();
        r.createdAt = LocalDateTime.now();
        requests.insert(r);
        for (var event : reply.toolEvents()) {
            AiToolLog l = new AiToolLog();
            l.requestId = r.id;
            l.toolName = event.name();
            l.success = event.success();
            l.durationMs = event.durationMs();
            l.createdAt = LocalDateTime.now();
            toolLogs.insert(l);
        }
    }

    private String lockKey(long id) {
        return "xuetu:conversation:lock:" + id;
    }

    @Override
    public AiMetrics metrics() {
        LocalDateTime since = LocalDateTime.now().minusDays(7);
        var list = requests.selectList(new QueryWrapper<AiRequestLog>().ge("created_at", since));
        var logs = toolLogs.selectList(new QueryWrapper<AiToolLog>().ge("created_at", since));
        Map<String, List<AiToolLog>> grouped = new HashMap<>();
        for (var l : logs) {
            grouped.computeIfAbsent(l.toolName, k -> new ArrayList<>()).add(l);
        }
        var stats =
                grouped.entrySet().stream()
                        .map(
                                e ->
                                        new ToolStat(
                                                e.getKey(),
                                                e.getValue().size(),
                                                e.getValue().stream()
                                                        .filter(x -> Boolean.TRUE.equals(x.success))
                                                        .count(),
                                                (long)
                                                        e.getValue().stream()
                                                                .mapToLong(x -> x.durationMs)
                                                                .average()
                                                                .orElse(0)))
                        .sorted(Comparator.comparingLong(ToolStat::calls).reversed())
                        .toList();
        return new AiMetrics(
                list.size(),
                list.stream().filter(l -> l.mode.equals("deepseek")).count(),
                list.stream().filter(l -> l.mode.equals("local")).count(),
                logs.size(),
                logs.stream().filter(l -> Boolean.TRUE.equals(l.success)).count(),
                (long) list.stream().mapToLong(l -> l.durationMs).average().orElse(0),
                list.stream().mapToLong(l -> l.sourceCount).sum(),
                stats,
                searchAudit.summary());
    }
}
