package cn.xuetu.warning.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.warning.entity.LearningWarning;
import java.util.Map;

public interface LearningWarningService {
    PageResult<LearningWarning> list(long account, String status, PageQuery page);

    LearningWarning followUp(long account, long id, String note);

    Map<String, Integer> scanAsAdmin(long account);
}
