package cn.xuetu.support.service;

import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.support.entity.Notification;
import java.util.List;

/** Business service contract. */
public interface NotificationService extends NotificationPublisher {
    void publish(long student, String type, String title, String content, String link);

    List<Notification> list(long student, boolean unread);

    long unread(long student);

    void read(long student, long id);

    void readAll(long student);
}
