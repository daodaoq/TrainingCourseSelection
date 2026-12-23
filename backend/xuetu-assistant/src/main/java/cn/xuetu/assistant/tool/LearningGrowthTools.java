package cn.xuetu.assistant.tool;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.enrollment.service.OrderChangeService;
import cn.xuetu.planning.dto.PlanInput;
import cn.xuetu.planning.service.StudyPlanService;
import cn.xuetu.warning.service.LearningWarningService;
import org.springframework.ai.tool.annotation.Tool;

public final class LearningGrowthTools {
    private final long account;
    private final BusinessTools parent;
    private final StudyPlanService plans;
    private final LearningWarningService warnings;
    private final OrderChangeService changes;

    public LearningGrowthTools(
            long account,
            BusinessTools parent,
            StudyPlanService plans,
            LearningWarningService warnings,
            OrderChangeService changes) {
        this.account = account;
        this.parent = parent;
        this.plans = plans;
        this.warnings = warnings;
        this.changes = changes;
    }

    @Tool(description = "按照本人学习目标、基础水平（入门、进阶、不限）、每周1至40小时，从系统真实课程和学习记录预览个性化学习规划，不会自动报名或保存")
    public Object recommendStudyPlan(String goal, String level, int weeklyHours) {
        return parent.run(
                "个性化学习规划", () -> plans.preview(account, new PlanInput(goal, level, weeklyHours)));
    }

    @Tool(description = "查询本人已经保存的学习规划、课程阶段及真实学习进度")
    public Object myStudyPlan() {
        return parent.run("本人学习规划", () -> plans.latest(account));
    }

    @Tool(description = "查询本人学习预警与跟进意见，不包含其他学员信息")
    public Object myLearningWarnings() {
        return parent.run("本人学习预警", () -> warnings.list(account, null, new PageQuery(1, 30)));
    }

    @Tool(description = "查看本人的转班退费申请、待审批状态与教务意见")
    public Object myOrderChanges() {
        return parent.run("本人报名变更审批", () -> changes.mine(account));
    }
}
