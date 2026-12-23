package cn.xuetu.planning.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.planning.entity.StudyPlan;
import cn.xuetu.planning.entity.StudyPlanItem;
import cn.xuetu.planning.mapper.StudyPlanItemMapper;
import cn.xuetu.planning.mapper.StudyPlanMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class StudyPlanPersistence {
    private final StudentMapper students;
    private final StudyPlanMapper plans;
    private final StudyPlanItemMapper items;

    public StudyPlanPersistence(
            StudentMapper students, StudyPlanMapper plans, StudyPlanItemMapper items) {
        this.students = students;
        this.plans = plans;
        this.items = items;
    }

    @Transactional
    public void save(StudyPlan plan, List<StudyPlanItem> stages) {
        students.lock(plan.studentId);
        plans.insert(plan);
        for (StudyPlanItem stage : stages) {
            stage.planId = plan.id;
            items.insert(stage);
        }
    }
}
