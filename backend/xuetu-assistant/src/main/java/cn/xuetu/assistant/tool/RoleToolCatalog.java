package cn.xuetu.assistant.tool;

import cn.xuetu.assistant.dto.AssistantToolView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.ai.tool.annotation.Tool;

/**
 * The displayed catalog is derived from the annotated methods of the registered role tool classes.
 */
public final class RoleToolCatalog {
    private RoleToolCatalog() {}

    public static List<AssistantToolView> tools(String role) {
        List<AssistantToolView> result = new ArrayList<>();
        switch (role) {
            case "ADMIN" -> {
                append(result, "教务业务", AdminStaffTools.class);
                append(result, "审批与运营", AdminOperationsTools.class);
            }
            case "TEACHER" -> {
                append(result, "教学业务", TeacherStaffTools.class);
                append(result, "学习预警", TeacherWarningTools.class);
            }
            default -> {
                append(result, "课程与报名", BusinessTools.class);
                append(result, "教学与服务", ExtendedTools.class);
                append(result, "考核与运营", OperationsTools.class);
                append(result, "课程评价", EvaluationTools.class);
                append(result, "课程资源", StudentResourceTools.class);
                append(result, "学习成长", LearningGrowthTools.class);
            }
        }
        return List.copyOf(result);
    }

    private static void append(List<AssistantToolView> views, String group, Class<?> type) {
        Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(Tool.class))
                .sorted(Comparator.comparing(java.lang.reflect.Method::getName))
                .forEach(
                        method -> {
                            Tool annotation = method.getAnnotation(Tool.class);
                            views.add(
                                    new AssistantToolView(
                                            annotation.name().isBlank()
                                                    ? method.getName()
                                                    : annotation.name(),
                                            group,
                                            annotation.description()));
                        });
    }
}
