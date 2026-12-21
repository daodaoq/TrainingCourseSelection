package cn.xuetu.support.job;

import cn.xuetu.messaging.contract.EventRoutes;
import cn.xuetu.messaging.dto.EventMessage;
import cn.xuetu.messaging.service.EventOutbox;
import cn.xuetu.support.service.NotificationDelivery;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {
    private final NotificationDelivery delivery;
    private final EventOutbox outbox;

    public NotificationConsumer(NotificationDelivery delivery, EventOutbox outbox) {
        this.delivery = delivery;
        this.outbox = outbox;
    }

    @RabbitListener(queues = EventRoutes.NOTIFICATION_QUEUE)
    public void receive(String payload) {
        var event = EventMessage.decode(payload);
        if (!outbox.accepts(EventRoutes.NOTIFICATION, event)) {
            return;
        }
        try {
            delivery.deliver(event.aggregateId(), event.eventId());
        } catch (RuntimeException exception) {
            outbox.defer(event.eventId(), exception.getClass().getSimpleName());
        }
    }
}
