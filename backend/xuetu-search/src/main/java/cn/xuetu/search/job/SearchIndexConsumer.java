package cn.xuetu.search.job;

import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.service.EventOutbox;
import cn.xuetu.search.service.SearchEngineService;
import java.util.function.LongConsumer;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class SearchIndexConsumer {
    private final SearchEngineService search;
    private final EventOutbox outbox;

    public SearchIndexConsumer(SearchEngineService search, EventOutbox outbox) {
        this.search = search;
        this.outbox = outbox;
    }

    @RabbitListener(queues = EventRoutes.COURSE_QUEUE)
    public void course(String payload) {
        consume(EventRoutes.COURSE_INDEX, payload, search::syncCourse);
    }

    @RabbitListener(queues = EventRoutes.KNOWLEDGE_INDEX_QUEUE)
    public void knowledge(String payload) {
        consume(EventRoutes.KNOWLEDGE_INDEX, payload, search::syncKnowledge);
    }

    @RabbitListener(queues = EventRoutes.ORDER_QUEUE)
    public void order(String payload) {
        consume(EventRoutes.ORDER_INDEX, payload, search::syncOrder);
    }

    private void consume(String route, String payload, LongConsumer action) {
        var event = EventMessage.decode(payload);
        if (!outbox.accepts(route, event)) {
            return;
        }
        try {
            action.accept(event.aggregateId());
            outbox.consumed(event.eventId());
        } catch (RuntimeException exception) {
            search.markUnavailable(route);
            outbox.defer(event.eventId(), exception.getClass().getSimpleName());
        }
    }
}
