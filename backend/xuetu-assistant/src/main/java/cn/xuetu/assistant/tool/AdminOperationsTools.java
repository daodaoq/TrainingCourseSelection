package cn.xuetu.assistant.tool;

import cn.xuetu.analytics.service.OperationsAnalyticsService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.enrollment.service.OrderChangeService;
import cn.xuetu.warning.service.LearningWarningService;
import java.time.LocalDate;
import org.springframework.ai.tool.annotation.Tool;

public final class AdminOperationsTools {
    private final long account;
    private final StaffToolContext context;
    private final OperationsAnalyticsService analytics;
    private final LearningWarningService warnings;
    private final OrderChangeService changes;

    public AdminOperationsTools(
            long account,
            StaffToolContext context,
            OperationsAnalyticsService analytics,
            LearningWarningService warnings,
            OrderChangeService changes) {
        this.account = account;
        this.context = context;
        this.analytics = analytics;
        this.warnings = warnings;
        this.changes = changes;
    }

    @Tool(description = "查看近30天真实报名、缴费转化、模拟净收入、课程排名和当前运营风险统计")
    public Object adminOperationsReport() {
        return context.run(
                "运营数据分析",
                () -> analytics.report(account, LocalDate.now().minusDays(29), LocalDate.now()));
    }

    @Tool(description = "查询全校学习预警及教职跟进状态")
    public Object adminLearningWarnings() {
        return context.run("教务学习预警", () -> warnings.list(account, null, new PageQuery(1, 30)));
    }

    @Tool(description = "查询待教务审批的转班和退费申请；仅查询，审批须在审批管理页面完成")
    public Object adminPendingOrderChanges() {
        return context.run(
                "待审批报名变更", () -> changes.queue(account, "PENDING", new PageQuery(1, 30)));
    }
}
