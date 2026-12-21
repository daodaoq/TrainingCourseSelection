package cn.xuetu.evaluation.domain;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.evaluation.dto.ReviewRequest;
import java.util.Set;

/** Rules shared by the HTTP interface and action confirmation entry point. */
public final class ReviewRules {
    public static final Set<String> STATUSES = Set.of("PENDING", "PUBLISHED", "REJECTED", "HIDDEN");

    private ReviewRules() {}

    public static void validate(ReviewRequest request) {
        if (request.recordId() <= 0 || request.anonymous() == null) {
            throw ApiException.bad("请选择有效学习档案及匿名设置");
        }
        if (!validRating(request.overall())
                || !validRating(request.contentRating())
                || !validRating(request.instructorRating())
                || !validRating(request.serviceRating())) {
            throw ApiException.bad("四项评分均须为 1 至 5 的整数");
        }
        if (request.comment() == null
                || request.comment().strip().length() < 5
                || request.comment().length() > 1500) {
            throw ApiException.bad("请填写 5 至 1500 字符的评价内容");
        }
    }

    public static String nextStatus(String current, String decision, String note) {
        return switch (decision) {
            case "APPROVE" -> transition(current, "PENDING", "PUBLISHED");
            case "REJECT" -> {
                requireNote(note, "请填写驳回原因");
                yield transition(current, "PENDING", "REJECTED");
            }
            case "HIDE" -> {
                requireNote(note, "请填写隐藏原因");
                yield transition(current, "PUBLISHED", "HIDDEN");
            }
            case "RESTORE" -> transition(current, "HIDDEN", "PUBLISHED");
            default -> throw ApiException.bad("评价审核操作无效");
        };
    }

    private static boolean validRating(int value) {
        return value >= 1 && value <= 5;
    }

    private static void requireNote(String note, String message) {
        if (note == null || note.isBlank()) {
            throw ApiException.bad(message);
        }
    }

    private static String transition(String current, String expected, String next) {
        if (!expected.equals(current)) {
            throw ApiException.conflict("当前评价状态不可执行该操作");
        }
        return next;
    }
}
