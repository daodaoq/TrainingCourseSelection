package cn.xuetu.assessment.service.impl;

import cn.xuetu.assessment.dto.QuestionOption;
import cn.xuetu.assessment.dto.QuestionRequest;
import cn.xuetu.assessment.dto.QuestionView;
import cn.xuetu.assessment.entity.ExamPaperItem;
import cn.xuetu.assessment.entity.ExamQuestion;
import cn.xuetu.assessment.mapper.ExamPaperItemMapper;
import cn.xuetu.assessment.mapper.ExamQuestionMapper;
import cn.xuetu.assessment.service.QuestionBankService;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.exception.ApiException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class QuestionBankServiceImpl implements QuestionBankService {
    private final ExamQuestionMapper questions;
    private final ExamPaperItemMapper items;
    private final CatalogService catalog;
    private final ObjectMapper json;

    public QuestionBankServiceImpl(
            ExamQuestionMapper questions,
            ExamPaperItemMapper items,
            CatalogService catalog,
            ObjectMapper json) {
        this.questions = questions;
        this.items = items;
        this.catalog = catalog;
        this.json = json;
    }

    @Override
    public List<QuestionView> list(Long courseId) {
        var query = new QueryWrapper<ExamQuestion>();
        if (courseId != null) {
            query.eq("course_id", courseId);
        }
        return questions.selectList(query.orderByDesc("updated_at", "id")).stream()
                .map(this::view)
                .toList();
    }

    @Override
    public QuestionView detail(long id) {
        var question = questions.selectById(id);
        if (question == null) {
            throw ApiException.missing("题目不存在");
        }
        return view(question);
    }

    @Override
    @Transactional
    public QuestionView save(Long id, QuestionRequest request) {
        catalog.course(request.courseId());
        validate(request);
        ExamQuestion question = id == null ? new ExamQuestion() : questions.selectById(id);
        if (question == null) {
            throw ApiException.missing("题目不存在");
        }
        if (id != null && !question.courseId.equals(request.courseId())) {
            throw ApiException.conflict("题目不可更换所属课程");
        }
        question.courseId = request.courseId();
        question.questionType = request.questionType();
        question.prompt = request.prompt();
        question.optionsJson = json.writeValueAsString(request.options());
        question.answerJson = json.writeValueAsString(request.correct());
        question.explanation = request.explanation();
        question.difficulty = request.difficulty();
        question.updatedAt = LocalDateTime.now();
        if (id == null) {
            question.createdAt = question.updatedAt;
            questions.insert(question);
        } else {
            questions.updateById(question);
        }
        return view(question);
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (id <= 6) {
            throw ApiException.conflict("内置示例题目不可删除");
        }
        if (items.selectCount(new QueryWrapper<ExamPaperItem>().eq("question_id", id)) > 0) {
            throw ApiException.conflict("题目已被试卷使用，无法删除");
        }
        questions.deleteById(id);
    }

    private void validate(QuestionRequest request) {
        if (!List.of("SINGLE", "MULTIPLE", "JUDGMENT").contains(request.questionType())
                || !List.of("EASY", "MEDIUM", "HARD").contains(request.difficulty())) {
            throw ApiException.bad("题型或难度无效");
        }
        Set<String> keys = new HashSet<>();
        request.options().forEach(option -> keys.add(option.key()));
        if (keys.size() != request.options().size()) {
            throw ApiException.bad("选项编号不能重复");
        }
        Set<String> answers = new HashSet<>(request.correct());
        if (answers.size() != request.correct().size() || !keys.containsAll(answers)) {
            throw ApiException.bad("正确答案必须对应现有选项");
        }
        if ("MULTIPLE".equals(request.questionType())) {
            if (answers.size() < 2) {
                throw ApiException.bad("多选题至少有两个正确选项");
            }
        } else if (answers.size() != 1) {
            throw ApiException.bad("单选题和判断题只能有一个正确答案");
        }
        if ("JUDGMENT".equals(request.questionType()) && keys.size() != 2) {
            throw ApiException.bad("判断题必须包含两个选项");
        }
    }

    private QuestionView view(ExamQuestion question) {
        return new QuestionView(
                question.id,
                question.courseId,
                question.questionType,
                question.prompt,
                Arrays.asList(json.readValue(question.optionsJson, QuestionOption[].class)),
                Arrays.asList(json.readValue(question.answerJson, String[].class)),
                question.explanation,
                question.difficulty);
    }
}
