package cn.xuetu.common.contract;

/** Business modules publish user-facing events without depending on the inbox implementation. */
public interface NotificationPublisher {
    void publish(long studentId, String type, String title, String content, String link);
}
