package cn.xuetu.evaluation.domain;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.common.exception.ApiException;
import cn.xuetu.evaluation.dto.ReviewRequest;
import org.junit.jupiter.api.Test;

class ReviewRulesTest {
    @Test
    void moderationRejectsInvalidTransitionsAndRequiresReasons() {
        assertEquals("PUBLISHED", ReviewRules.nextStatus("PENDING", "APPROVE", ""));
        assertEquals("HIDDEN", ReviewRules.nextStatus("PUBLISHED", "HIDE", "内容待核实"));
        assertEquals("PUBLISHED", ReviewRules.nextStatus("HIDDEN", "RESTORE", ""));
        assertThrows(ApiException.class, () -> ReviewRules.nextStatus("PENDING", "REJECT", ""));
        assertThrows(ApiException.class, () -> ReviewRules.nextStatus("REJECTED", "APPROVE", ""));
        assertThrows(ApiException.class, () -> ReviewRules.nextStatus("PENDING", "HIDE", "不合规"));
    }

    @Test
    void submissionRequiresAllScoresAndARealComment() {
        assertDoesNotThrow(
                () -> ReviewRules.validate(new ReviewRequest(1, 5, 4, 5, 4, "课程内容很有帮助", true)));
        assertThrows(
                ApiException.class,
                () -> ReviewRules.validate(new ReviewRequest(1, 0, 4, 5, 4, "课程内容很有帮助", true)));
        assertThrows(
                ApiException.class,
                () -> ReviewRules.validate(new ReviewRequest(1, 5, 4, 5, 4, " 好 ", true)));
    }
}
