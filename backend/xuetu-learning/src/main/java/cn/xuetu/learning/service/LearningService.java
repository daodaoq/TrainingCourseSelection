package cn.xuetu.learning.service;

import cn.xuetu.learning.dto.LearningView;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Business service contract. */
public interface LearningService {
    List<LearningView> list(long studentId);

    /** Internal read model assembly; caller must select authorized learning record IDs. */
    Map<Long, LearningView> viewsByIds(Collection<Long> ids);

    void createFor(long orderId, long studentId, long classId);

    void transfer(long orderId, long targetClass);

    void close(long orderId);

    LearningView updateProgress(long studentId, long id, int progress);
}
