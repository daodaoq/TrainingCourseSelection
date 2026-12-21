package cn.xuetu.support.service;

public interface NotificationDelivery {
    void deliver(long dispatchId, long eventId);
}
