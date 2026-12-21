package cn.xuetu.assessment.service.impl;

import cn.xuetu.assessment.domain.ExamGrader;
import cn.xuetu.assessment.dto.AdminExamResult;
import cn.xuetu.assessment.dto.AnswerInput;
import cn.xuetu.assessment.dto.AnswerResult;
import cn.xuetu.assessment.dto.AttemptView;
import cn.xuetu.assessment.dto.ExamAttemptSummary;
import cn.xuetu.assessment.dto.ExamItemView;
import cn.xuetu.assessment.dto.PaperItemRequest;
import cn.xuetu.assessment.dto.PaperRequest;
import cn.xuetu.assessment.dto.PaperView;
import cn.xuetu.assessment.dto.QuestionOption;
import cn.xuetu.assessment.dto.StudentExamView;
import cn.xuetu.assessment.entity.ExamAnswer;
import cn.xuetu.assessment.entity.ExamAttempt;
import cn.xuetu.assessment.entity.ExamPaper;
import cn.xuetu.assessment.entity.ExamPaperItem;
import cn.xuetu.assessment.mapper.ExamAnswerMapper;
import cn.xuetu.assessment.mapper.ExamAttemptMapper;
import cn.xuetu.assessment.mapper.ExamPaperItemMapper;
import cn.xuetu.assessment.mapper.ExamPaperMapper;
import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.assessment.service.QuestionBankService;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.learning.service.LearningService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class ExamServiceImpl implements ExamService {
    private final ExamPaperMapper papers;
    private final ExamPaperItemMapper items;
    private final ExamAttemptMapper attempts;
    private final ExamAnswerMapper answers;
    private final QuestionBankService bank;
    private final CatalogService catalog;
    private final LearningService learning;
    private final StudentMapper students;
    private final NotificationPublisher notifications;
    private final ObjectMapper json;

    public ExamServiceImpl(
            ExamPaperMapper papers,
            ExamPaperItemMapper items,
            ExamAttemptMapper attempts,
            ExamAnswerMapper answers,
            QuestionBankService bank,
            CatalogService catalog,
            LearningService learning,
            StudentMapper students,
            NotificationPublisher notifications,
            ObjectMapper json) {
        this.papers = papers;
        this.items = items;
        this.attempts = attempts;
        this.answers = answers;
        this.bank = bank;
        this.catalog = catalog;
        this.learning = learning;
        this.students = students;
        this.notifications = notifications;
        this.json = json;
    }

    @Override
    public List<PaperView> papers(Long classId) {
        var q = new QueryWrapper<ExamPaper>();
        if (classId != null) {
            q.eq("class_id", classId);
        }
        return papers.selectList(q.orderByDesc("created_at", "id")).stream()
                .map(this::paperView)
                .toList();
    }

    @Override
    @Transactional
    public PaperView savePaper(Long id, PaperRequest request) {
        var trainingClass = catalog.classView(request.classId());
        if (!request.endAt().isAfter(request.startAt())
                || request.startAt().toLocalDate().isBefore(trainingClass.startDate())
                || request.endAt().toLocalDate().isAfter(trainingClass.endDate())) {
            throw ApiException.bad("考试时间须在班级教学日期内");
        }
        Set<Long> unique = new HashSet<>();
        List<ExamPaperItem> snapshots = new ArrayList<>();
        int total = 0;
        for (var input : request.items()) {
            if (!unique.add(input.questionId())) {
                throw ApiException.bad("同一试卷不能重复使用题目");
            }
            var question = bank.detail(input.questionId());
            if (!question.courseId().equals(trainingClass.courseId())) {
                throw ApiException.bad("题目须属于班级对应的课程");
            }
            ExamPaperItem item = new ExamPaperItem();
            item.questionId = question.id();
            item.points = input.points();
            item.sortOrder = snapshots.size() + 1;
            item.questionType = question.questionType();
            item.prompt = question.prompt();
            item.optionsJson = json.writeValueAsString(question.options());
            item.answerJson = json.writeValueAsString(question.correct());
            item.explanation = question.explanation();
            total += item.points;
            snapshots.add(item);
        }
        if (snapshots.isEmpty() || request.passScore() > total) {
            throw ApiException.bad("试卷须有题目且及格分不能大于总分");
        }
        ExamPaper paper = id == null ? new ExamPaper() : papers.lock(id);
        if (paper == null) {
            throw ApiException.missing("试卷不存在");
        }
        if (id != null && !"DRAFT".equals(paper.status)) {
            throw ApiException.conflict("仅草稿试卷可以编辑");
        }
        paper.classId = request.classId();
        paper.title = request.title();
        paper.instructions = request.instructions();
        paper.durationMinutes = request.durationMinutes();
        paper.passScore = request.passScore();
        paper.totalScore = total;
        paper.maxAttempts = request.maxAttempts();
        paper.required = request.required();
        paper.startAt = request.startAt();
        paper.endAt = request.endAt();
        paper.updatedAt = LocalDateTime.now();
        if (id == null) {
            paper.status = "DRAFT";
            paper.createdAt = paper.updatedAt;
            papers.insert(paper);
        } else {
            papers.updateById(paper);
            items.delete(new QueryWrapper<ExamPaperItem>().eq("paper_id", id));
        }
        for (var item : snapshots) {
            item.paperId = paper.id;
            items.insert(item);
        }
        return paperView(paper);
    }

    @Override
    @Transactional
    public PaperView publish(long paperId) {
        ExamPaper paper = lockedPaper(paperId);
        if (!"DRAFT".equals(paper.status) || !paper.endAt.isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("当前试卷不可发布");
        }
        paper.status = "PUBLISHED";
        paper.updatedAt = LocalDateTime.now();
        papers.updateById(paper);
        return paperView(paper);
    }

    @Override
    @Transactional
    public PaperView close(long paperId) {
        ExamPaper paper = lockedPaper(paperId);
        if (!"PUBLISHED".equals(paper.status)) {
            throw ApiException.conflict("仅已发布试卷可以关闭");
        }
        paper.status = "CLOSED";
        paper.updatedAt = LocalDateTime.now();
        papers.updateById(paper);
        return paperView(paper);
    }

    @Override
    @Transactional
    public void deleteDraft(long paperId) {
        ExamPaper paper = lockedPaper(paperId);
        if (!"DRAFT".equals(paper.status)) {
            throw ApiException.conflict("仅草稿试卷可以删除");
        }
        items.delete(new QueryWrapper<ExamPaperItem>().eq("paper_id", paperId));
        papers.deleteById(paperId);
    }

    @Override
    public List<AdminExamResult> results(long paperId) {
        requirePaper(paperId);
        return attempts
                .selectList(
                        new QueryWrapper<ExamAttempt>()
                                .eq("paper_id", paperId)
                                .orderByDesc("started_at", "id"))
                .stream()
                .map(
                        a ->
                                new AdminExamResult(
                                        students.selectById(a.studentId).displayName, summary(a)))
                .toList();
    }

    @Override
    public List<StudentExamView> myExams(long studentId) {
        List<StudentExamView> views = new ArrayList<>();
        for (var record : learning.list(studentId)) {
            if ("CLOSED".equals(record.status())) {
                continue;
            }
            for (var paper :
                    papers.selectList(
                            new QueryWrapper<ExamPaper>()
                                    .eq("class_id", record.classId())
                                    .in("status", "PUBLISHED", "CLOSED"))) {
                var previous = myAttempts(studentId, paper.id);
                String availability = availability(paper);
                boolean running =
                        previous.stream()
                                .anyMatch(
                                        a ->
                                                "IN_PROGRESS".equals(a.status)
                                                        && a.deadlineAt.isAfter(
                                                                LocalDateTime.now()));
                boolean canStart =
                        "OPEN".equals(availability)
                                && (running || previous.size() < paper.maxAttempts);
                views.add(
                        new StudentExamView(
                                paper.id,
                                paper.classId,
                                record.className(),
                                record.courseTitle(),
                                paper.title,
                                paper.instructions,
                                paper.durationMinutes,
                                paper.passScore,
                                paper.totalScore,
                                paper.maxAttempts,
                                paper.required,
                                paper.startAt,
                                paper.endAt,
                                availability,
                                canStart,
                                previous.stream().map(this::summary).toList()));
            }
        }
        return views.stream().sorted(Comparator.comparing(StudentExamView::endAt)).toList();
    }

    @Override
    @Transactional
    public AttemptView start(long studentId, long paperId) {
        students.lock(studentId);
        ExamPaper paper = lockedPaper(paperId);
        LearningView record = requireRecord(studentId, paper.classId);
        if (!"OPEN".equals(availability(paper))) {
            throw ApiException.conflict("考试当前不在开放时间内");
        }
        var previous = myAttempts(studentId, paperId);
        for (var a : previous) {
            if (!"IN_PROGRESS".equals(a.status)) {
                continue;
            }
            ExamAttempt current = attempts.lock(a.id);
            if (current.deadlineAt.isAfter(LocalDateTime.now())) {
                return attemptView(current, paper);
            }
            markExpired(current);
        }
        if (previous.size() >= paper.maxAttempts) {
            throw ApiException.conflict("已达到允许的考试次数");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.plusMinutes(paper.durationMinutes);
        ExamAttempt a = new ExamAttempt();
        a.paperId = paper.id;
        a.studentId = studentId;
        a.recordId = record.id();
        a.attemptNo = previous.size() + 1;
        a.status = "IN_PROGRESS";
        a.startedAt = now;
        a.deadlineAt = deadline.isBefore(paper.endAt) ? deadline : paper.endAt;
        attempts.insert(a);
        return attemptView(a, paper);
    }

    @Override
    @Transactional
    public AttemptView attempt(long studentId, long attemptId) {
        students.lock(studentId);
        ExamAttempt a = ownedLocked(studentId, attemptId);
        if ("IN_PROGRESS".equals(a.status) && !a.deadlineAt.isAfter(LocalDateTime.now())) {
            markExpired(a);
        }
        return attemptView(a, requirePaper(a.paperId));
    }

    @Override
    @Transactional
    public AttemptView submit(long studentId, long attemptId, List<AnswerInput> input) {
        students.lock(studentId);
        ExamAttempt attempt = ownedLocked(studentId, attemptId);
        ExamPaper paper = requirePaper(attempt.paperId);
        if (!"IN_PROGRESS".equals(attempt.status)) {
            return attemptView(attempt, paper);
        }
        requireRecord(studentId, paper.classId);
        if (!attempt.deadlineAt.isAfter(LocalDateTime.now())) {
            markExpired(attempt);
            return attemptView(attempt, paper);
        }
        Map<Long, List<String>> submitted = new HashMap<>();
        for (var answer : input) {
            if (submitted.putIfAbsent(answer.itemId(), answer.selected()) != null) {
                throw ApiException.bad("答题项不可重复");
            }
        }
        var snapshot = paperItems(paper.id);
        if (!snapshot.stream()
                .map(i -> i.id)
                .collect(java.util.stream.Collectors.toSet())
                .containsAll(submitted.keySet())) {
            throw ApiException.bad("答题项不属于当前试卷");
        }
        int score = 0;
        for (ExamPaperItem item : snapshot) {
            List<String> selected = submitted.getOrDefault(item.id, List.of());
            Set<String> valid =
                    new HashSet<>(options(item).stream().map(QuestionOption::key).toList());
            if (!valid.containsAll(selected) || new HashSet<>(selected).size() != selected.size()) {
                throw ApiException.bad("答题选项无效");
            }
            int points = ExamGrader.score(correct(item), selected, item.points);
            ExamAnswer answer = new ExamAnswer();
            answer.attemptId = attempt.id;
            answer.itemId = item.id;
            answer.selectedJson = json.writeValueAsString(selected);
            answer.correct = points == item.points;
            answer.awardedPoints = points;
            answers.insert(answer);
            score += points;
        }
        attempt.score = score;
        attempt.passed = score >= paper.passScore;
        attempt.status = "SUBMITTED";
        attempt.submittedAt = LocalDateTime.now();
        attempts.updateById(attempt);
        notifications.publish(
                studentId,
                "EXAM",
                "考试成绩已生成",
                paper.title + " · " + score + "/" + paper.totalScore + " 分",
                "/assessment");
        return attemptView(attempt, paper);
    }

    @Override
    public String certificateRestriction(long studentId, long classId) {
        var required =
                papers.selectList(
                        new QueryWrapper<ExamPaper>()
                                .eq("class_id", classId)
                                .eq("is_required", true)
                                .in("status", "PUBLISHED", "CLOSED"));
        for (var p : required) {
            if (attempts.selectCount(
                            new QueryWrapper<ExamAttempt>()
                                    .eq("paper_id", p.id)
                                    .eq("student_id", studentId)
                                    .eq("passed", true))
                    == 0) {
                return "请通过必考测验：" + p.title;
            }
        }
        return null;
    }

    @Override
    public List<Long> expiredAttemptIds() {
        return attempts
                .selectList(
                        new QueryWrapper<ExamAttempt>()
                                .eq("status", "IN_PROGRESS")
                                .le("deadline_at", LocalDateTime.now())
                                .last("LIMIT 100"))
                .stream()
                .map(a -> a.id)
                .toList();
    }

    @Override
    @Transactional
    public void expire(long attemptId) {
        var snapshot = attempts.selectById(attemptId);
        if (snapshot == null) {
            return;
        }
        students.lock(snapshot.studentId);
        var a = attempts.lock(attemptId);
        if (a != null
                && "IN_PROGRESS".equals(a.status)
                && !a.deadlineAt.isAfter(LocalDateTime.now())) {
            markExpired(a);
        }
    }

    private void markExpired(ExamAttempt a) {
        a.status = "EXPIRED";
        a.score = 0;
        a.passed = false;
        a.submittedAt = LocalDateTime.now();
        attempts.updateById(a);
    }

    private ExamPaper requirePaper(long id) {
        var p = papers.selectById(id);
        if (p == null) {
            throw ApiException.missing("试卷不存在");
        }
        return p;
    }

    private ExamPaper lockedPaper(long id) {
        var p = papers.lock(id);
        if (p == null) {
            throw ApiException.missing("试卷不存在");
        }
        return p;
    }

    private LearningView requireRecord(long student, long classId) {
        return learning.list(student).stream()
                .filter(l -> l.classId() == classId && !"CLOSED".equals(l.status()))
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("请先完成该班级报名缴费"));
    }

    private ExamAttempt ownedLocked(long student, long attemptId) {
        var a = attempts.lock(attemptId);
        if (a == null || a.studentId != student) {
            throw ApiException.missing("考试记录不存在");
        }
        return a;
    }

    private String availability(ExamPaper paper) {
        LocalDateTime now = LocalDateTime.now();
        if (!"PUBLISHED".equals(paper.status) || !paper.endAt.isAfter(now)) {
            return "CLOSED";
        }
        if (paper.startAt.isAfter(now)) {
            return "UPCOMING";
        }
        return "OPEN";
    }

    private List<ExamAttempt> myAttempts(long student, long paper) {
        return attempts.selectList(
                new QueryWrapper<ExamAttempt>()
                        .eq("student_id", student)
                        .eq("paper_id", paper)
                        .orderByDesc("attempt_no"));
    }

    private List<ExamPaperItem> paperItems(long paperId) {
        return items.selectList(
                new QueryWrapper<ExamPaperItem>()
                        .eq("paper_id", paperId)
                        .orderByAsc("sort_order", "id"));
    }

    private PaperView paperView(ExamPaper paper) {
        var training = catalog.classView(paper.classId);
        var snapshot = paperItems(paper.id);
        return new PaperView(
                paper,
                training.name(),
                training.courseTitle(),
                snapshot.stream().map(i -> new PaperItemRequest(i.questionId, i.points)).toList(),
                attempts.selectCount(new QueryWrapper<ExamAttempt>().eq("paper_id", paper.id)),
                attempts.selectCount(
                        new QueryWrapper<ExamAttempt>()
                                .eq("paper_id", paper.id)
                                .eq("passed", true)));
    }

    private ExamAttemptSummary summary(ExamAttempt a) {
        return new ExamAttemptSummary(
                a.id,
                a.paperId,
                a.attemptNo,
                a.status,
                a.startedAt,
                a.deadlineAt,
                a.submittedAt,
                a.score,
                a.passed);
    }

    private List<QuestionOption> options(ExamPaperItem item) {
        return Arrays.asList(json.readValue(item.optionsJson, QuestionOption[].class));
    }

    private List<String> correct(ExamPaperItem item) {
        return Arrays.asList(json.readValue(item.answerJson, String[].class));
    }

    private AttemptView attemptView(ExamAttempt attempt, ExamPaper paper) {
        var snapshot = paperItems(paper.id);
        if ("IN_PROGRESS".equals(attempt.status)) {
            return new AttemptView(
                    summary(attempt),
                    paper.title,
                    paper.totalScore,
                    paper.passScore,
                    snapshot.stream()
                            .map(
                                    i ->
                                            new ExamItemView(
                                                    i.id,
                                                    i.questionType,
                                                    i.prompt,
                                                    options(i),
                                                    i.points))
                            .toList(),
                    List.of());
        }
        if (!"SUBMITTED".equals(attempt.status)) {
            return new AttemptView(
                    summary(attempt),
                    paper.title,
                    paper.totalScore,
                    paper.passScore,
                    List.of(),
                    List.of());
        }
        Map<Long, ExamAnswer> indexed = new HashMap<>();
        answers.selectList(new QueryWrapper<ExamAnswer>().eq("attempt_id", attempt.id))
                .forEach(a -> indexed.put(a.itemId, a));
        var results =
                snapshot.stream()
                        .map(
                                item -> {
                                    var a = indexed.get(item.id);
                                    List<String> selected =
                                            a == null
                                                    ? List.of()
                                                    : Arrays.asList(
                                                            json.readValue(
                                                                    a.selectedJson,
                                                                    String[].class));
                                    return new AnswerResult(
                                            item.id,
                                            item.prompt,
                                            options(item),
                                            selected,
                                            correct(item),
                                            a != null && a.correct,
                                            item.points,
                                            a == null ? 0 : a.awardedPoints,
                                            item.explanation);
                                })
                        .toList();
        return new AttemptView(
                summary(attempt),
                paper.title,
                paper.totalScore,
                paper.passScore,
                List.of(),
                results);
    }
}
