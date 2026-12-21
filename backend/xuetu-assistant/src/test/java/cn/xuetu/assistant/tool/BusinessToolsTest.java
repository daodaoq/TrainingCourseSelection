package cn.xuetu.assistant.tool;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.xuetu.catalog.entity.Course;
import cn.xuetu.catalog.service.CatalogService;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;

class BusinessToolsTest {
    @Test
    void springAiRegistersAndInvokesAllToolsThroughJsonSchema() {
        CatalogService catalog = mock(CatalogService.class);
        Course course = new Course();
        course.id = 7L;
        course.title = "云计算与容器运维";
        when(catalog.course(7L)).thenReturn(course);
        BusinessTools tools = new BusinessTools(1L, catalog, null, null, null, null);
        var callbacks = ToolCallbacks.from(tools);
        assertEquals(18, callbacks.length);
        var transfer =
                Arrays.stream(callbacks)
                        .filter(c -> c.getToolDefinition().name().equals("prepareTransfer"))
                        .findFirst()
                        .orElseThrow();
        assertTrue(transfer.getToolDefinition().inputSchema().contains("orderId"));
        assertTrue(transfer.getToolDefinition().inputSchema().contains("targetClassId"));
        var details =
                Arrays.stream(callbacks)
                        .filter(c -> c.getToolDefinition().name().equals("courseDetails"))
                        .findFirst()
                        .orElseThrow();
        String result = details.call("{\"courseId\":7}");
        assertTrue(result.contains("云计算与容器运维"));
        verify(catalog).course(7L);
    }
}
