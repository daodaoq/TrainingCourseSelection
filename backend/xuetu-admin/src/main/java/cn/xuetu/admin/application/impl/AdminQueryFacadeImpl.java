package cn.xuetu.admin.application.impl;

import cn.xuetu.admin.application.AdminQueryFacade;
import cn.xuetu.admin.dto.AdminLearning;
import cn.xuetu.admin.dto.AdminOrder;
import cn.xuetu.admin.dto.StudentView;
import cn.xuetu.admin.service.AdminService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AdminQueryFacadeImpl implements AdminQueryFacade {
    private final AdminService admin;

    public AdminQueryFacadeImpl(AdminService admin) {
        this.admin = admin;
    }

    @Override
    public PageResult<StudentView> learners(String keyword, PageQuery page) {
        return PageResult.slice(
                admin.learners().stream()
                        .filter(
                                s ->
                                        matches(
                                                keyword,
                                                s.displayName(),
                                                s.username(),
                                                s.phone(),
                                                s.email()))
                        .toList(),
                page);
    }

    @Override
    public PageResult<AdminOrder> orders(String keyword, String status, PageQuery page) {
        return PageResult.slice(
                admin.orders().stream()
                        .filter(o -> emptyOrEquals(status, o.order().status()))
                        .filter(
                                o ->
                                        matches(
                                                keyword,
                                                o.studentName(),
                                                o.username(),
                                                o.order().courseTitle(),
                                                o.order().orderNo()))
                        .toList(),
                page);
    }

    @Override
    public PageResult<AdminLearning> learning(String keyword, String status, PageQuery page) {
        return PageResult.slice(
                admin.learning().stream()
                        .filter(l -> emptyOrEquals(status, l.record().status()))
                        .filter(
                                l ->
                                        matches(
                                                keyword,
                                                l.studentName(),
                                                l.username(),
                                                l.record().courseTitle(),
                                                l.record().className()))
                        .toList(),
                page);
    }

    private boolean emptyOrEquals(String expected, String actual) {
        return expected == null || expected.isBlank() || expected.equals(actual);
    }

    private boolean matches(String keyword, String... values) {
        if (keyword == null || keyword.isBlank()) return true;
        String q = keyword.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values)
                .filter(Objects::nonNull)
                .anyMatch(v -> v.toLowerCase(Locale.ROOT).contains(q));
    }
}
