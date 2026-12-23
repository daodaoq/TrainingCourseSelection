package cn.xuetu.assistant.tool;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.warning.service.LearningWarningService;
import org.springframework.ai.tool.annotation.Tool;

public final class TeacherWarningTools {
    private final long account;
    private final StaffToolContext context;
    private final LearningWarningService warnings;

    public TeacherWarningTools(
            long account, StaffToolContext context, LearningWarningService warnings) {
        this.account = account;
        this.context = context;
        this.warnings = warnings;
    }

    @Tool(description = "查看本人授课班级的学习预警，含风险等级、预警原因、跟进状态")
    public Object teacherLearningWarnings() {
        return context.run("本班学习预警", () -> warnings.list(account, null, new PageQuery(1, 30)));
    }
}
