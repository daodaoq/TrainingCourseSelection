package cn.xuetu.messaging.contract;

import java.util.List;

public final class EventRoutes {
    public static final String EXCHANGE = "xuetu.events";
    public static final String DEAD_EXCHANGE = "xuetu.dead";
    public static final String KNOWLEDGE_IMPORT = "knowledge.import";
    public static final String COURSE_INDEX = "catalog.course.changed";
    public static final String KNOWLEDGE_INDEX = "knowledge.document.changed";
    public static final String ORDER_INDEX = "order.activity.created";
    public static final String NOTIFICATION = "notification.delivery";
    public static final String KNOWLEDGE_QUEUE = "xuetu.knowledge.import";
    public static final String COURSE_QUEUE = "xuetu.catalog.index";
    public static final String KNOWLEDGE_INDEX_QUEUE = "xuetu.knowledge.lexical";
    public static final String ORDER_QUEUE = "xuetu.order.activity";
    public static final String NOTIFICATION_QUEUE = "xuetu.notification.delivery";

    private EventRoutes() {}

    public static boolean supported(String route) {
        return List.of(KNOWLEDGE_IMPORT, COURSE_INDEX, KNOWLEDGE_INDEX, ORDER_INDEX, NOTIFICATION)
                .contains(route);
    }
}
