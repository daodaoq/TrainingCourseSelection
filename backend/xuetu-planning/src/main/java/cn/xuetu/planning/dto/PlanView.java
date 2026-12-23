package cn.xuetu.planning.dto;

import cn.xuetu.planning.entity.StudyPlan;
import cn.xuetu.planning.entity.StudyPlanItem;
import java.util.List;

public record PlanView(StudyPlan plan, List<Item> items, int totalWeeks) {
    public record Item(
            StudyPlanItem stage,
            Integer actualProgress,
            String enrollmentStatus,
            boolean courseAvailable) {}
}
