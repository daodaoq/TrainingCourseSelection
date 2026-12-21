package cn.xuetu.evaluation.service.impl;

import cn.xuetu.auth.entity.Student;
import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.evaluation.domain.ReviewRules;
import cn.xuetu.evaluation.dto.AdminReview;
import cn.xuetu.evaluation.dto.OwnReview;
import cn.xuetu.evaluation.dto.PublicReview;
import cn.xuetu.evaluation.dto.RatingAggregate;
import cn.xuetu.evaluation.dto.RatingSummary;
import cn.xuetu.evaluation.dto.ReviewEligibility;
import cn.xuetu.evaluation.dto.ReviewModerationRequest;
import cn.xuetu.evaluation.dto.ReviewRequest;
import cn.xuetu.evaluation.entity.CourseReview;
import cn.xuetu.evaluation.mapper.CourseReviewMapper;
import cn.xuetu.evaluation.service.ReviewService;
import cn.xuetu.instructor.service.InstructorService;
import cn.xuetu.learning.dto.LearningView;
import cn.xuetu.learning.service.LearningService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewServiceImpl implements ReviewService {
    private final CourseReviewMapper reviews;
    private final StudentMapper students;
    private final CatalogService catalog;
    private final LearningService learning;
    private final EnrollmentService orders;
    private final InstructorService instructors;
    private final NotificationPublisher notifications;

    public ReviewServiceImpl(
            CourseReviewMapper reviews,
            StudentMapper students,
            CatalogService catalog,
            LearningService learning,
            EnrollmentService orders,
            InstructorService instructors,
            NotificationPublisher notifications) {
        this.reviews = reviews;
        this.students = students;
        this.catalog = catalog;
        this.learning = learning;
        this.orders = orders;
        this.instructors = instructors;
        this.notifications = notifications;
    }

    @Override
    public RatingSummary summary(long courseId) {
        catalog.course(courseId);
        return summaryOf(reviews.aggregate(courseId, null));
    }

    @Override
    public RatingSummary classSummary(long classId) {
        catalog.classView(classId);
        return summaryOf(reviews.aggregate(null, classId));
    }

    private RatingSummary summaryOf(RatingAggregate row) {
        return new RatingSummary(
                row.reviewCount(),
                row.overall(),
                row.content(),
                row.instructor(),
                row.service(),
                Map.of(
                        1,
                        row.stars1(),
                        2,
                        row.stars2(),
                        3,
                        row.stars3(),
                        4,
                        row.stars4(),
                        5,
                        row.stars5()));
    }

    @Override
    public PageResult<PublicReview> published(long courseId, PageQuery page) {
        return publicPage(new QueryWrapper<CourseReview>().eq("course_id", courseId), page);
    }

    @Override
    public PageResult<PublicReview> classReviews(long classId, PageQuery page) {
        return publicPage(new QueryWrapper<CourseReview>().eq("class_id", classId), page);
    }

    private PageResult<PublicReview> publicPage(QueryWrapper<CourseReview> query, PageQuery page) {
        query.eq("status", "PUBLISHED");
        long total = reviews.selectCount(query);
        if (page.offset() >= total) {
            return PageResult.of(List.of(), total, page);
        }
        var rows = reviews.selectList(query.orderByDesc("updated_at", "id").last(limit(page)));
        var names =
                authorNames(
                        rows.stream().filter(row -> !Boolean.TRUE.equals(row.anonymous)).toList());
        List<PublicReview> items =
                rows.stream().map(row -> publicView(row, names.get(row.studentId))).toList();
        return PageResult.of(items, total, page);
    }

    @Override
    public ReviewEligibility eligibility(long studentId, long courseId) {
        CourseReview existing = findOwn(studentId, courseId);
        LearningView record =
                learning.list(studentId).stream()
                        .filter(r -> r.courseId() == courseId)
                        .filter(r -> existing == null || r.id().equals(existing.recordId))
                        .filter(this::participated)
                        .findFirst()
                        .orElse(null);
        boolean allowed = record != null && isPaid(studentId, record.orderId());
        return new ReviewEligibility(
                allowed,
                allowed ? "你可以提交或修改课程评价" : "已缴费、已开课且学习进度达到 50% 后可以评价",
                allowed ? record.id() : null,
                existing == null ? null : ownView(existing));
    }

    @Override
    public List<OwnReview> mine(long studentId) {
        var rows =
                reviews.selectList(
                        new QueryWrapper<CourseReview>()
                                .eq("student_id", studentId)
                                .orderByDesc("updated_at", "id"));
        var classes = classViews(rows);
        return rows.stream().map(row -> ownView(row, classes.get(row.classId))).toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OwnReview submit(long studentId, long courseId, ReviewRequest request) {
        ReviewRules.validate(request);
        catalog.course(courseId);
        if (students.lock(studentId) == null) {
            throw ApiException.unauthorized();
        }
        LearningView record =
                learning.list(studentId).stream()
                        .filter(r -> r.id() == request.recordId() && r.courseId() == courseId)
                        .findFirst()
                        .orElseThrow(() -> ApiException.missing("学习档案不存在"));
        if (!participated(record) || !isPaid(studentId, record.orderId())) {
            throw ApiException.conflict("已缴费、已开课且学习进度达到 50% 后可以评价");
        }
        String comment = request.comment().strip();

        CourseReview existing = findOwn(studentId, courseId);
        CourseReview review = existing == null ? new CourseReview() : reviews.lock(existing.id);
        if (existing != null && !review.recordId.equals(record.id())) {
            throw ApiException.conflict("每门课程仅能评价一次，请修改已有评价");
        }
        LocalDateTime now = LocalDateTime.now();
        review.studentId = studentId;
        review.courseId = courseId;
        review.classId = record.classId();
        review.recordId = record.id();
        review.overall = request.overall();
        review.contentRating = request.contentRating();
        review.instructorRating = request.instructorRating();
        review.serviceRating = request.serviceRating();
        review.comment = comment;
        review.anonymous = request.anonymous();
        review.status = "PENDING";
        review.updatedAt = now;
        if (existing == null) {
            review.createdAt = now;
            reviews.insert(review);
        } else {
            // An edited review needs fresh moderation and instructor feedback.
            reviews.updateById(review);
            reviews.update(
                    null,
                    new UpdateWrapper<CourseReview>()
                            .eq("id", review.id)
                            .set("moderator_id", null)
                            .set("moderation_note", null)
                            .set("moderated_at", null)
                            .set("instructor_reply", null)
                            .set("reply_instructor_name", null)
                            .set("replied_at", null));
            review = reviews.selectById(review.id);
        }
        return ownView(review);
    }

    private boolean participated(LearningView record) {
        return !"CLOSED".equals(record.status())
                && !record.startDate().isAfter(LocalDate.now())
                && record.progress() >= 50;
    }

    private boolean isPaid(long studentId, long orderId) {
        return "PAID".equals(orders.detail(studentId, orderId).status());
    }

    @Override
    public PageResult<AdminReview> adminList(
            String status, Long courseId, String keyword, PageQuery page) {
        QueryWrapper<CourseReview> query = new QueryWrapper<>();
        if (status != null && !status.isBlank()) {
            if (!ReviewRules.STATUSES.contains(status)) {
                throw ApiException.bad("评价状态无效");
            }
            query.eq("status", status);
        }
        if (courseId != null) {
            query.eq("course_id", courseId);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.like("comment", keyword.strip());
        }
        long total = reviews.selectCount(query);
        if (page.offset() >= total) {
            return PageResult.of(List.of(), total, page);
        }
        var rows = reviews.selectList(query.orderByDesc("updated_at", "id").last(limit(page)));
        var names = authorNames(rows);
        var classes = classViews(rows);
        List<AdminReview> items =
                rows.stream()
                        .map(
                                row ->
                                        adminView(
                                                row,
                                                names.get(row.studentId),
                                                classes.get(row.classId)))
                        .toList();
        return PageResult.of(items, total, page);
    }

    @Override
    @Transactional
    public AdminReview moderate(long adminId, long reviewId, ReviewModerationRequest request) {
        CourseReview review = lockReview(reviewId);
        String note = request.note() == null ? "" : request.note().strip();
        String nextStatus = ReviewRules.nextStatus(review.status, request.decision(), note);
        review.status = nextStatus;
        review.moderationNote = note;
        review.moderatorId = adminId;
        review.moderatedAt = LocalDateTime.now();
        review.updatedAt = review.moderatedAt;
        reviews.updateById(review);
        String message =
                switch (nextStatus) {
                    case "PUBLISHED" -> "你的课程评价已公开";
                    case "REJECTED" -> "你的课程评价需要修改后重新提交";
                    default -> "你的课程评价已隐藏";
                };
        notifications.publish(
                review.studentId, "EVALUATION", message, note, "/courses/" + review.courseId);
        return adminView(review);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PublicReview reply(
            long instructorAccountId, long classId, long reviewId, String content) {
        instructors.requireClassForUpdate(instructorAccountId, classId);
        CourseReview review = lockReview(reviewId);
        if (review.classId != classId) {
            throw ApiException.missing("班级评价不存在");
        }
        requireStatus(review, "PUBLISHED");
        if (content == null || content.isBlank() || content.length() > 1000) {
            throw ApiException.bad("请填写有效讲师回复");
        }
        review.instructorReply = content.strip();
        review.replyInstructorName = instructors.profile(instructorAccountId).displayName();
        review.repliedAt = LocalDateTime.now();
        reviews.updateById(review);
        notifications.publish(
                review.studentId,
                "EVALUATION",
                "讲师已回复课程评价",
                review.replyInstructorName
                        + "："
                        + review.instructorReply.substring(
                                0, Math.min(80, review.instructorReply.length())),
                "/courses/" + review.courseId);
        return publicView(review);
    }

    private CourseReview findOwn(long studentId, long courseId) {
        return reviews.selectOne(
                new QueryWrapper<CourseReview>()
                        .eq("student_id", studentId)
                        .eq("course_id", courseId));
    }

    private CourseReview lockReview(long id) {
        CourseReview review = reviews.lock(id);
        if (review == null) {
            throw ApiException.missing("课程评价不存在");
        }
        return review;
    }

    private void requireStatus(CourseReview review, String status) {
        if (!status.equals(review.status)) {
            throw ApiException.conflict("当前评价状态不可执行该操作");
        }
    }

    private String limit(PageQuery page) {
        return "LIMIT " + page.offset() + "," + page.size();
    }

    private PublicReview publicView(CourseReview review) {
        var names =
                Boolean.TRUE.equals(review.anonymous)
                        ? Map.<Long, String>of()
                        : authorNames(List.of(review));
        return publicView(review, names.get(review.studentId));
    }

    private PublicReview publicView(CourseReview review, String name) {
        String author = Boolean.TRUE.equals(review.anonymous) ? "匿名学员" : displayName(name);
        return new PublicReview(
                review.id,
                author,
                review.overall,
                review.contentRating,
                review.instructorRating,
                review.serviceRating,
                review.comment,
                review.instructorReply,
                review.replyInstructorName,
                review.repliedAt,
                review.updatedAt);
    }

    private OwnReview ownView(CourseReview review) {
        return ownView(review, catalog.classView(review.classId));
    }

    private OwnReview ownView(CourseReview review, ClassView training) {
        return new OwnReview(
                review.id,
                review.courseId,
                review.recordId,
                review.classId,
                training.courseTitle(),
                training.name(),
                review.overall,
                review.contentRating,
                review.instructorRating,
                review.serviceRating,
                review.comment,
                Boolean.TRUE.equals(review.anonymous),
                review.status,
                review.moderationNote,
                review.instructorReply,
                review.updatedAt);
    }

    private AdminReview adminView(CourseReview review) {
        return adminView(
                review,
                authorNames(List.of(review)).get(review.studentId),
                catalog.classView(review.classId));
    }

    private AdminReview adminView(CourseReview review, String name, ClassView training) {
        return new AdminReview(ownView(review, training), displayName(name), review.studentId);
    }

    private Map<Long, String> authorNames(List<CourseReview> rows) {
        var ids = rows.stream().map(row -> row.studentId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return students
                .selectList(new QueryWrapper<Student>().select("id", "display_name").in("id", ids))
                .stream()
                .collect(Collectors.toMap(student -> student.id, student -> student.displayName));
    }

    private Map<Long, ClassView> classViews(List<CourseReview> rows) {
        return catalog.classViews(rows.stream().map(row -> row.classId).distinct().toList());
    }

    private String displayName(String name) {
        return name == null ? "学员" : name;
    }
}
