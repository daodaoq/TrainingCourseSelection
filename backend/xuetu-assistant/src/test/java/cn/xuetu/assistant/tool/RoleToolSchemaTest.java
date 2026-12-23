package cn.xuetu.assistant.tool;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.assistant.service.impl.StaffAssistantService;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;

class RoleToolSchemaTest {
    @Test
    void eachStaffRoleHasItsOwnDiscoverableToolSet() {
        var admin = new AdminStaffTools(1, null, null, null, null, null, null, null, null);
        var teacher = new TeacherStaffTools(2, null, null, null, null, null, null);
        var adminCallbacks = ToolCallbacks.from(admin);
        var teacherCallbacks = ToolCallbacks.from(teacher);
        Set<String> adminNames =
                Arrays.stream(adminCallbacks)
                        .map(c -> c.getToolDefinition().name())
                        .collect(Collectors.toSet());
        Set<String> teacherNames =
                Arrays.stream(teacherCallbacks)
                        .map(c -> c.getToolDefinition().name())
                        .collect(Collectors.toSet());
        assertEquals(StaffAssistantService.ADMIN_TOOLS, adminNames.size());
        assertEquals(StaffAssistantService.TEACHER_TOOLS, teacherNames.size());
        assertTrue(java.util.Collections.disjoint(adminNames, teacherNames));
        assertTrue(adminNames.contains("prepareAdminPublishExam"));
        assertTrue(teacherNames.contains("prepareTeacherAssignment"));
        assertFalse(teacherNames.contains("prepareAdminAssignInstructor"));
        for (var callback : teacherCallbacks) {
            assertFalse(callback.getToolDefinition().inputSchema().contains("\"account\""));
            assertFalse(callback.getToolDefinition().inputSchema().contains("\"role\""));
        }
        assertEquals(1, ToolCallbacks.from(new StudentResourceTools(1, null, null)).length);
    }

    @Test
    void displayedCatalogEqualsActualSpringAiDefinitions() {
        var parent = new BusinessTools(1, null, null, null, null, null);
        Object[] student = {
            parent,
            new ExtendedTools(1, parent, null, null, null, null, null, null),
            new OperationsTools(1, parent, null, null, null, null, null, null, null),
            new EvaluationTools(1, parent, null, null, null),
            new StudentResourceTools(1, parent, null),
            new LearningGrowthTools(1, parent, null, null, null)
        };
        assertCatalog("STUDENT", student);
        assertCatalog(
                "ADMIN",
                new AdminStaffTools(1, null, null, null, null, null, null, null, null),
                new AdminOperationsTools(1, null, null, null, null));
        assertCatalog(
                "TEACHER",
                new TeacherStaffTools(2, null, null, null, null, null, null),
                new TeacherWarningTools(2, null, null));
    }

    private void assertCatalog(String role, Object... tools) {
        var actual =
                Arrays.stream(ToolCallbacks.from(tools))
                        .map(callback -> callback.getToolDefinition().name())
                        .collect(Collectors.toSet());
        var listed =
                RoleToolCatalog.tools(role).stream()
                        .map(view -> view.name())
                        .collect(Collectors.toSet());
        assertEquals(actual, listed);
    }
}
