package cn.xuetu.admin.application.impl;

import cn.xuetu.admin.application.AdminQueryFacade;
import cn.xuetu.admin.dto.AdminLearning;
import cn.xuetu.admin.dto.AdminOrder;
import cn.xuetu.admin.dto.RecordOwner;
import cn.xuetu.admin.dto.StudentView;
import cn.xuetu.admin.mapper.AdminRecordMapper;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.learning.service.LearningService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AdminQueryFacadeImpl implements AdminQueryFacade {
    private final AdminRecordMapper mapper;
    private final EnrollmentService orders;
    private final LearningService learning;

    public AdminQueryFacadeImpl(
            AdminRecordMapper mapper, EnrollmentService orders, LearningService learning) {
        this.mapper = mapper;
        this.orders = orders;
        this.learning = learning;
    }

    @Override
    public PageResult<StudentView> learners(String keyword, PageQuery page) {
        String pattern = keywordPattern(keyword);
        long total = mapper.studentCount(pattern);
        var rows =
                page.offset() >= total
                        ? List.<StudentView>of()
                        : mapper.students(pattern, page.offset(), page.size());
        return PageResult.of(rows, total, page);
    }

    @Override
    public PageResult<AdminOrder> orders(String keyword, String status, PageQuery page) {
        String pattern = keywordPattern(keyword);
        String filter = optional(status);
        long total = mapper.orderCount(pattern, filter);
        var rows =
                page.offset() >= total
                        ? List.<RecordOwner>of()
                        : mapper.orders(pattern, filter, page.offset(), page.size());
        return PageResult.of(orderViews(rows), total, page);
    }

    @Override
    public PageResult<AdminLearning> learning(String keyword, String status, PageQuery page) {
        String pattern = keywordPattern(keyword);
        String filter = optional(status);
        long total = mapper.learningCount(pattern, filter);
        var rows =
                page.offset() >= total
                        ? List.<RecordOwner>of()
                        : mapper.learning(pattern, filter, page.offset(), page.size());
        return PageResult.of(learningViews(rows), total, page);
    }

    private List<AdminOrder> orderViews(List<RecordOwner> owners) {
        List<AdminOrder> result = new ArrayList<>();
        for (int i = 0; i < owners.size(); i += 500) {
            var batch = owners.subList(i, Math.min(owners.size(), i + 500));
            var views = orders.viewsByIds(batch.stream().map(RecordOwner::id).toList());
            for (RecordOwner owner : batch) {
                var order = views.get(owner.id());
                if (order != null) {
                    result.add(new AdminOrder(owner.studentName(), owner.username(), order));
                }
            }
        }
        return result;
    }

    private List<AdminLearning> learningViews(List<RecordOwner> owners) {
        List<AdminLearning> result = new ArrayList<>();
        for (int i = 0; i < owners.size(); i += 500) {
            var batch = owners.subList(i, Math.min(owners.size(), i + 500));
            var views = learning.viewsByIds(batch.stream().map(RecordOwner::id).toList());
            for (RecordOwner owner : batch) {
                var record = views.get(owner.id());
                if (record != null) {
                    result.add(new AdminLearning(owner.studentName(), owner.username(), record));
                }
            }
        }
        return result;
    }

    private String optional(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String keywordPattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return "%" + keyword.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
