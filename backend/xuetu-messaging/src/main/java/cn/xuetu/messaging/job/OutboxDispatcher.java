package cn.xuetu.messaging.job;

import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.service.EventOutbox;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private final EventOutbox outbox;
    private final RabbitTemplate rabbit;

    public OutboxDispatcher(EventOutbox outbox, RabbitTemplate rabbit) {
        this.outbox = outbox;
        this.rabbit = rabbit;
    }

    @Scheduled(initialDelay = 1000, fixedDelayString = "${app.outbox-scan-ms:500}")
    public void dispatch() {
        outbox.recoverStale();
        for (var pending : outbox.due()) {
            var event = outbox.claim(pending.id);
            if (event == null) {
                continue;
            }
            try {
                var correlation = new CorrelationData(Long.toString(event.id));
                rabbit.convertAndSend(
                        EventRoutes.EXCHANGE,
                        event.route,
                        new EventMessage(event.id, event.aggregateId).encode(),
                        message -> {
                            message.getMessageProperties()
                                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                            message.getMessageProperties().setMessageId(Long.toString(event.id));
                            return message;
                        },
                        correlation);
                var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
                if (!confirm.isAck() || correlation.getReturned() != null) {
                    throw new IllegalStateException("RabbitMQ did not confirm delivery");
                }
                outbox.sent(event.id, event.attempts);
            } catch (Exception exception) {
                log.warn(
                        "Event {} delivery deferred: {}",
                        event.id,
                        exception.getClass().getSimpleName());
                outbox.failedSend(event.id, event.attempts, exception.getClass().getSimpleName());
                break;
            }
        }
    }
}
