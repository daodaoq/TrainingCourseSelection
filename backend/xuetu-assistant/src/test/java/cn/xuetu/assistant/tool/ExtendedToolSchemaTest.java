package cn.xuetu.assistant.tool;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;

class ExtendedToolSchemaTest {
    @Test
    void extendedAndOperationsToolsAreDiscoverableBySpringAi() {
        var extended = new ExtendedTools(1L, null, null, null, null, null, null, null);
        var operations = new OperationsTools(1L, null, null, null, null, null, null, null, null);
        var evaluations = new EvaluationTools(1L, null, null, null, null);
        var callbacks = ToolCallbacks.from(extended, operations, evaluations);
        assertEquals(32, callbacks.length);
        var invoice =
                Arrays.stream(callbacks)
                        .filter(c -> c.getToolDefinition().name().equals("prepareInvoice"))
                        .findFirst()
                        .orElseThrow();
        assertTrue(invoice.getToolDefinition().inputSchema().contains("orderId"));
        assertTrue(invoice.getToolDefinition().inputSchema().contains("email"));
        var review =
                Arrays.stream(callbacks)
                        .filter(c -> c.getToolDefinition().name().equals("prepareCourseReview"))
                        .findFirst()
                        .orElseThrow();
        assertTrue(review.getToolDefinition().inputSchema().contains("contentRating"));
        assertTrue(review.getToolDefinition().inputSchema().contains("anonymous"));
        assertTrue(
                Arrays.stream(callbacks)
                        .anyMatch(
                                c ->
                                        c.getToolDefinition()
                                                .name()
                                                .equals("prepareDiscountEnrollment")));
    }
}
