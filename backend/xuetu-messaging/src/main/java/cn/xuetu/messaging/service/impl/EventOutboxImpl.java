package cn.xuetu.messaging.service.impl;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.entity.OutboxEvent;
import cn.xuetu.messaging.mapper.OutboxEventMapper;
import cn.xuetu.messaging.service.EventOutbox;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class EventOutboxImpl implements EventOutbox {
    private static final int MAX_ATTEMPTS = 12;
    private static final List<String> ACTIVE = List.of("PENDING", "SENDING", "SENT");
    private final OutboxEventMapper mapper;
    private final RabbitTemplate rabbit;

    public EventOutboxImpl(OutboxEventMapper mapper, RabbitTemplate rabbit) {
        this.mapper = mapper;
        this.rabbit = rabbit;
    }

    @Override
    public long publish(String route, long aggregateId) {
        if (!EventRoutes.supported(route) || aggregateId <= 0) {
            throw new IllegalArgumentException("Unsupported business event");
        }
        var row = new OutboxEvent();
        row.route = route;
        row.aggregateId = aggregateId;
        row.status = "PENDING";
        row.attempts = 0;
        row.createdAt = LocalDateTime.now();
        row.updatedAt = row.createdAt;
        row.nextAttemptAt = row.createdAt;
        mapper.insert(row);
        return row.id;
    }

    @Override
    public void ensurePending(String route, long aggregateId) {
        long existing =
                mapper.selectCount(
                        new QueryWrapper<OutboxEvent>()
                                .eq("route", route)
                                .eq("aggregate_id", aggregateId)
                                .ne("status", "CONSUMED"));
        if (existing == 0) {
            publish(route, aggregateId);
        }
    }

    @Override
    public boolean hasOutstanding(String route) {
        return mapper.selectCount(
                        new QueryWrapper<OutboxEvent>().eq("route", route).ne("status", "CONSUMED"))
                > 0;
    }

    @Override
    public List<OutboxEvent> due() {
        return mapper.selectList(
                new QueryWrapper<OutboxEvent>()
                        .eq("status", "PENDING")
                        .le("next_attempt_at", LocalDateTime.now())
                        .orderByAsc("next_attempt_at", "id")
                        .last("LIMIT 100"));
    }

    @Override
    public OutboxEvent claim(long id) {
        int changed =
                mapper.update(
                        null,
                        new UpdateWrapper<OutboxEvent>()
                                .eq("id", id)
                                .eq("status", "PENDING")
                                .le("next_attempt_at", LocalDateTime.now())
                                .lt("attempts", MAX_ATTEMPTS)
                                .set("status", "SENDING")
                                .setSql("attempts = attempts + 1")
                                .set("updated_at", LocalDateTime.now()));
        return changed == 1 ? mapper.selectById(id) : null;
    }

    @Override
    public void sent(long id, int attempt) {
        mapper.update(
                null,
                new UpdateWrapper<OutboxEvent>()
                        .eq("id", id)
                        .eq("attempts", attempt)
                        .eq("status", "SENDING")
                        .set("status", "SENT")
                        .set("updated_at", LocalDateTime.now())
                        .set("last_error", ""));
    }

    @Override
    public boolean accepts(String route, EventMessage message) {
        var row = mapper.selectById(message.eventId());
        return row != null
                && route.equals(row.route)
                && row.aggregateId == message.aggregateId()
                && ACTIVE.contains(row.status);
    }

    @Override
    public void consumed(long id) {
        mapper.update(
                null,
                new UpdateWrapper<OutboxEvent>()
                        .eq("id", id)
                        .in("status", ACTIVE)
                        .set("status", "CONSUMED")
                        .set("updated_at", LocalDateTime.now())
                        .set("last_error", ""));
    }

    @Override
    public void defer(long id, String reason) {
        var row = mapper.selectById(id);
        if (row != null && ACTIVE.contains(row.status)) {
            reschedule(row, reason);
        }
    }

    @Override
    public void failedSend(long id, int attempt, String reason) {
        var row = mapper.selectById(id);
        if (row != null && row.attempts == attempt && "SENDING".equals(row.status)) {
            reschedule(row, reason);
        }
    }

    private void reschedule(OutboxEvent row, String reason) {
        String message = reason == null ? "消息处理失败" : reason;
        long delay = Math.min(60, 1L << Math.min(row.attempts, 6));
        mapper.update(
                null,
                new UpdateWrapper<OutboxEvent>()
                        .eq("id", row.id)
                        .eq("attempts", row.attempts)
                        .in("status", "SENDING", "SENT")
                        .set("status", row.attempts >= MAX_ATTEMPTS ? "DEAD" : "PENDING")
                        .set("next_attempt_at", LocalDateTime.now().plusSeconds(delay))
                        .set("last_error", message.substring(0, Math.min(message.length(), 500)))
                        .set("updated_at", LocalDateTime.now()));
    }

    @Override
    public void recoverStale() {
        var stale =
                mapper.selectList(
                        new QueryWrapper<OutboxEvent>()
                                .in("status", "SENDING", "SENT")
                                .lt("updated_at", LocalDateTime.now().minusMinutes(10))
                                .orderByAsc("updated_at")
                                .last("LIMIT 100"));
        for (var row : stale) {
            reschedule(row, "消息未在预期时间内确认消费");
        }
    }

    @Override
    public PageResult<OutboxEvent> events(String status, String route, PageQuery page) {
        var filter = new QueryWrapper<OutboxEvent>();
        if (status != null && !status.isBlank()) {
            filter.eq("status", status);
        }
        if (route != null && !route.isBlank()) {
            filter.eq("route", route);
        }
        long total = mapper.selectCount(filter);
        if (page.offset() >= total) {
            return PageResult.of(List.of(), total, page);
        }
        var rows =
                mapper.selectList(
                        filter.orderByDesc("id")
                                .last("LIMIT " + page.size() + " OFFSET " + page.offset()));
        return PageResult.of(rows, total, page);
    }

    @Override
    public Map<String, Object> status() {
        boolean ready;
        List<Map<String, Object>> queues;
        try {
            queues =
                    rabbit.execute(
                            channel -> {
                                List<Map<String, Object>> result = new ArrayList<>();
                                for (String name :
                                        List.of(
                                                EventRoutes.KNOWLEDGE_QUEUE,
                                                EventRoutes.COURSE_QUEUE,
                                                EventRoutes.KNOWLEDGE_INDEX_QUEUE,
                                                EventRoutes.ORDER_QUEUE,
                                                EventRoutes.NOTIFICATION_QUEUE)) {
                                    var info = channel.queueDeclarePassive(name);
                                    result.add(
                                            Map.of(
                                                    "name",
                                                    name,
                                                    "messages",
                                                    info.getMessageCount(),
                                                    "consumers",
                                                    info.getConsumerCount()));
                                }
                                return result;
                            });
            ready = queues != null;
            if (queues == null) {
                queues = List.of();
            }
        } catch (RuntimeException exception) {
            ready = false;
            queues = List.of();
        }
        return Map.of(
                "ready",
                ready,
                "pending",
                count("PENDING"),
                "sending",
                count("SENDING"),
                "sent",
                count("SENT"),
                "consumed",
                count("CONSUMED"),
                "dead",
                count("DEAD"),
                "queues",
                queues);
    }

    private long count(String status) {
        return mapper.selectCount(new QueryWrapper<OutboxEvent>().eq("status", status));
    }

    @Override
    public void retryDead(long id) {
        int changed =
                mapper.update(
                        null,
                        new UpdateWrapper<OutboxEvent>()
                                .eq("id", id)
                                .eq("status", "DEAD")
                                .set("status", "PENDING")
                                .set("attempts", 0)
                                .set("next_attempt_at", LocalDateTime.now())
                                .set("last_error", "")
                                .set("updated_at", LocalDateTime.now()));
        if (changed != 1) {
            throw ApiException.conflict("仅失败消息可以重新投递");
        }
    }
}
