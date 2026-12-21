package cn.xuetu.assistant.service;

import cn.xuetu.assistant.dto.ActionCard;

/** Business service contract. */
public interface ActionRegistry {
    ActionCard prepare(long student, String type, long id, long target);

    Object confirm(long student, String token);

    ActionCard prepareTicket(long student, String title, String category, String content);

    ActionCard prepareAssignment(long student, long id, String content);

    ActionCard prepareReview(
            long student,
            long courseId,
            int overall,
            int contentRating,
            int instructorRating,
            int serviceRating,
            String comment,
            boolean anonymous);

    ActionCard prepareInvoice(
            long student, long orderId, String title, String titleType, String taxNo, String email);
}
