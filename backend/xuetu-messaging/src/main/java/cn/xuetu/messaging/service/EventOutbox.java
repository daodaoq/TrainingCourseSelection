package cn.xuetu.messaging.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.entity.OutboxEvent;
import java.util.List;
import java.util.Map;

public interface EventOutbox {
    long publish(String route, long aggregateId);

    void ensurePending(String route, long aggregateId);

    boolean hasOutstanding(String route);

    List<OutboxEvent> due();

    OutboxEvent claim(long id);

    void sent(long id, int attempt);

    boolean accepts(String route, EventMessage message);

    void consumed(long id);

    void defer(long id, String reason);

    void failedSend(long id, int attempt, String reason);

    void recoverStale();

    PageResult<OutboxEvent> events(String status, String route, PageQuery page);

    Map<String, Object> status();

    void retryDead(long id);
}
