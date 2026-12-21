package cn.xuetu.assessment.service;

import cn.xuetu.assessment.dto.QuestionRequest;
import cn.xuetu.assessment.dto.QuestionView;
import java.util.List;

public interface QuestionBankService {
    List<QuestionView> list(Long courseId);

    QuestionView detail(long id);

    QuestionView save(Long id, QuestionRequest request);

    void delete(long id);
}
