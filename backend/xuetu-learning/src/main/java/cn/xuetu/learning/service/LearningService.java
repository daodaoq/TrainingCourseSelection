package cn.xuetu.learning.service;

import cn.xuetu.learning.dto.LearningView;
import java.util.List;

/** Business service contract. */
public interface LearningService {
    List<LearningView> list(long studentId);

    void createFor(long orderId, long studentId, long classId);

    void transfer(long orderId, long targetClass);

    void close(long orderId);

    LearningView updateProgress(long studentId, long id, int progress);
}
