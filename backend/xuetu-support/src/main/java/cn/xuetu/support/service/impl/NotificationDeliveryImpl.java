package cn.xuetu.support.service.impl;

import cn.xuetu.messaging.service.EventOutbox;
import cn.xuetu.support.entity.Notification;
import cn.xuetu.support.mapper.NotificationDispatchMapper;
import cn.xuetu.support.mapper.NotificationMapper;
import cn.xuetu.support.service.NotificationDelivery;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDeliveryImpl implements NotificationDelivery {
    private final NotificationDispatchMapper dispatches;
    private final NotificationMapper notifications;
    private final EventOutbox outbox;

    public NotificationDeliveryImpl(
            NotificationDispatchMapper dispatches,
            NotificationMapper notifications,
            EventOutbox outbox) {
        this.dispatches = dispatches;
        this.notifications = notifications;
        this.outbox = outbox;
    }

    @Override
    @Transactional
    public void deliver(long dispatchId, long eventId) {
        var dispatch = dispatches.lock(dispatchId);
        if (dispatch != null && dispatch.deliveredAt == null) {
            var notification = new Notification();
            notification.studentId = dispatch.studentId;
            notification.type = dispatch.type;
            notification.title = dispatch.title;
            notification.content = dispatch.content;
            notification.link = dispatch.link;
            notification.createdAt = dispatch.createdAt;
            notifications.insert(notification);
            dispatch.deliveredAt = LocalDateTime.now();
            dispatches.updateById(dispatch);
        }
        outbox.consumed(eventId);
    }
}
