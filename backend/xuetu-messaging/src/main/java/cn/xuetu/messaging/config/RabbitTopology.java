package cn.xuetu.messaging.config;

import cn.xuetu.messaging.contract.EventRoutes;
import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitTopology {
    @Bean
    Declarables xuetuQueues() {
        var events = new DirectExchange(EventRoutes.EXCHANGE, true, false);
        var dead = new DirectExchange(EventRoutes.DEAD_EXCHANGE, true, false);
        List<Declarable> declarations = new ArrayList<>(List.of(events, dead));
        bind(declarations, events, dead, EventRoutes.KNOWLEDGE_QUEUE, EventRoutes.KNOWLEDGE_IMPORT);
        bind(declarations, events, dead, EventRoutes.COURSE_QUEUE, EventRoutes.COURSE_INDEX);
        bind(
                declarations,
                events,
                dead,
                EventRoutes.KNOWLEDGE_INDEX_QUEUE,
                EventRoutes.KNOWLEDGE_INDEX);
        bind(declarations, events, dead, EventRoutes.ORDER_QUEUE, EventRoutes.ORDER_INDEX);
        bind(declarations, events, dead, EventRoutes.NOTIFICATION_QUEUE, EventRoutes.NOTIFICATION);
        return new Declarables(declarations);
    }

    private void bind(
            List<Declarable> declarations,
            DirectExchange events,
            DirectExchange dead,
            String queueName,
            String route) {
        var queue =
                QueueBuilder.durable(queueName)
                        .deadLetterExchange(EventRoutes.DEAD_EXCHANGE)
                        .deadLetterRoutingKey(route)
                        .build();
        var deadQueue = QueueBuilder.durable(queueName + ".dead").build();
        declarations.add(queue);
        declarations.add(deadQueue);
        declarations.add(BindingBuilder.bind(queue).to(events).with(route));
        declarations.add(BindingBuilder.bind(deadQueue).to(dead).with(route));
    }
}
